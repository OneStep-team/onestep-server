package com.onestep.server.domain.game.service;

import com.onestep.server.domain.game.dto.GameAnswerRequest;
import com.onestep.server.domain.game.dto.GameAnswerResponse;
import com.onestep.server.domain.game.dto.GameTurnResponse;
import com.onestep.server.domain.game.dto.TimingsResponse;
import com.onestep.server.domain.game.error.GameErrorCode;
import com.onestep.server.domain.game.mapper.GameMapper;
import com.onestep.server.domain.game.model.AnswerResult;
import com.onestep.server.domain.game.model.ChatAnswer;
import com.onestep.server.domain.game.model.ChatTurn;
import com.onestep.server.domain.game.model.DefaultContent;
import com.onestep.server.domain.game.model.SessionRow;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import com.onestep.server.infra.ai.AiCallException;
import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.infra.ai.dto.AiDialogue;
import com.onestep.server.infra.ai.dto.AiSafety;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class GameAnswerService {

	private static final String STATUS_CHAT = "CHAT";
	private static final String SOURCE_SHORT_CHAT = "SHORT_CHAT";
	private static final Set<String> ALERT_CATEGORIES = Set.of("SELF_HARM", "VIOLENCE", "ANXIETY");

	private final GameMapper gameMapper;
	private final GameSessionReader sessionReader;
	private final ChatTurnConverter chatTurnConverter;
	private final AiClient aiClient;
	private final DefaultContentProvider defaultContentProvider;
	private final TransactionTemplate transactionTemplate;
	private final AsyncTaskExecutor applicationTaskExecutor;

	public GameAnswerResponse answer(Long memberId, Long sessionId, GameAnswerRequest request) {
		SessionRow session = sessionReader.getOwnedSession(memberId, sessionId);
		if (!STATUS_CHAT.equals(session.getStatus())) {
			throw new BusinessException(GameErrorCode.INVALID_STATUS);
		}
		ChatTurn turn = gameMapper.findTurn(sessionId, request.turnNo());
		if (turn == null || gameMapper.findTurn(sessionId, request.turnNo() + 1) != null) {
			throw new BusinessException(GameErrorCode.INVALID_STATUS);
		}
		List<AiDialogue.Choice> choices = chatTurnConverter.readChoices(turn);
		AiDialogue.Choice choice = choices.stream()
				.filter(c -> c.index() == request.choiceIndex())
				.findFirst()
				.orElseThrow(() -> new BusinessException(CommonErrorCode.INVALID_INPUT));
		int attemptNo = gameMapper.countAnswers(turn.getTurnId()) + 1;

		if (request.freeText() != null && !request.freeText().isBlank()) {
			AiSafety.Response safety = aiClient.checkSafety(new AiSafety.Request(SOURCE_SHORT_CHAT, request.freeText()));
			if (safety.blocked()) {
				saveBlocked(sessionId, turn, attemptNo, request.freeText(), request.responseLatencyMs(),
						safety.shouldCreateAlert() ? safety.category() : null);
				return GameAnswerResponse.blocked(safety.stabilizingMessage());
			}
		}

		if (Boolean.TRUE.equals(choice.isCorrect())) {
			return answerCorrect(session, turn, choice, attemptNo, request);
		}
		return answerWrong(session, turn, choice, correctChoiceIndex(choices), attemptNo, request);
	}

	private GameAnswerResponse answerCorrect(SessionRow session, ChatTurn turn, AiDialogue.Choice choice,
			int attemptNo, GameAnswerRequest request) {
		AiDialogue.Turn nextTurn;
		String praise;
		int delay;
		if (session.getIsFallback()) {
			nextTurn = defaultContent(session).turn(turn.getTurnNo() + 1);
			praise = choice.npcReaction();
			delay = TimingsResponse.of(session.getCommLevel()).dialogueTransitionDelayMs();
		} else {
			AiDialogue.NextTurnResponse response = requestNextTurn(session, turn, choice, request);
			// AI 서버가 재시작해 이 세션을 잊으면 다른 이야기를 주므로, 저장해 둔 같은 주제의 대사를 먼저 쓴다.
			AiDialogue.Turn backup = response == null || response.isFallback()
					? chatTurnConverter.readTurn(session.getBackupTurns(), turn.getTurnNo() + 1) : null;
			if (response == null && backup == null) {
				throw new AiCallException();
			}
			nextTurn = backup != null ? backup : response.nextTurn();
			praise = backup != null ? choice.npcReaction() : response.praiseReaction();
			delay = response != null && response.recommendedTransitionDelayMs() != null
					? response.recommendedTransitionDelayMs()
					: TimingsResponse.of(session.getCommLevel()).dialogueTransitionDelayMs();
		}

		transactionTemplate.executeWithoutResult(status -> {
			gameMapper.lockSession(session.getSessionId());
			SessionRow latest = gameMapper.findSession(session.getSessionId());
			if (latest == null || !STATUS_CHAT.equals(latest.getStatus())
					|| gameMapper.findTurn(session.getSessionId(), turn.getTurnNo() + 1) != null) {
				throw new BusinessException(GameErrorCode.INVALID_STATUS);
			}
			int finalAttemptNo = gameMapper.countAnswers(turn.getTurnId()) + 1;
			gameMapper.insertAnswer(answer(turn, finalAttemptNo, choice.text(), true, false, false,
					request.responseLatencyMs()));
			gameMapper.insertTurn(chatTurnConverter.toChatTurn(session.getSessionId(), nextTurn));
		});
		return GameAnswerResponse.correct(praise, GameTurnResponse.from(nextTurn), delay);
	}

	/** AI 서버에 닿지 않으면 null */
	private AiDialogue.NextTurnResponse requestNextTurn(SessionRow session, ChatTurn turn, AiDialogue.Choice choice,
			GameAnswerRequest request) {
		try {
			AiDialogue.NextTurnResponse response = aiClient.nextTurn(session.getSessionId(),
					new AiDialogue.NextTurnRequest(turn.getTurnNo(), choice.index(), choice.text(),
							session.getPlaceCode(), request.responseLatencyMs()));
			return response == null || response.nextTurn() == null ? null : response;
		} catch (AiCallException e) {
			return null;
		}
	}

	private GameAnswerResponse answerWrong(SessionRow session, ChatTurn turn, AiDialogue.Choice choice,
			Integer correctChoiceIndex, int attemptNo, GameAnswerRequest request) {
		boolean unknown = choice.isUnknown();
		boolean highlight = attemptNo >= 2;
		boolean useTurnHint = (unknown || highlight) && turn.getHint() != null && !turn.getHint().isBlank();
		String reaction = useTurnHint ? turn.getHint() : choice.npcReaction();
		if (!session.getIsFallback()) {
			// AI 서버는 다음 대사를 다듬기만 하므로(위험 발화는 answer()에서 이미 확인) 기다리지 않는다.
			applicationTaskExecutor.execute(() -> requestRefine(session, turn, choice, attemptNo, request));
		}

		transactionTemplate.executeWithoutResult(status -> {
			gameMapper.lockSession(session.getSessionId());
			SessionRow latest = gameMapper.findSession(session.getSessionId());
			if (latest == null || !STATUS_CHAT.equals(latest.getStatus())
					|| gameMapper.findTurn(session.getSessionId(), turn.getTurnNo() + 1) != null) {
				throw new BusinessException(GameErrorCode.INVALID_STATUS);
			}
			int finalAttemptNo = gameMapper.countAnswers(turn.getTurnId()) + 1;
			gameMapper.insertAnswer(answer(turn, finalAttemptNo, choice.text(), unknown ? null : false, unknown, false,
					request.responseLatencyMs()));
		});
		return GameAnswerResponse.retry(unknown ? AnswerResult.UNKNOWN : AnswerResult.RETRY, reaction,
				highlight ? correctChoiceIndex : null);
	}

	private void requestRefine(SessionRow session, ChatTurn turn, AiDialogue.Choice choice,
			int attemptNo, GameAnswerRequest request) {
		try {
			aiClient.refine(session.getSessionId(),
					new AiDialogue.RefineRequest(turn.getTurnNo(), choice.index(), choice.text(), choice.isUnknown(),
							attemptNo, request.freeText(), session.getPlaceCode(), request.responseLatencyMs()));
		} catch (AiCallException e) {
			log.warn("다음 대사 다듬기 요청 실패: sessionId={}", session.getSessionId());
		}
	}

	private void saveBlocked(Long sessionId, ChatTurn turn, int attemptNo, String text, Integer responseLatencyMs,
			String alertCategory) {
		transactionTemplate.executeWithoutResult(status -> {
			gameMapper.lockSession(sessionId);
			int finalAttemptNo = gameMapper.countAnswers(turn.getTurnId()) + 1;
			gameMapper.insertAnswer(answer(turn, finalAttemptNo, text, null, false, true, responseLatencyMs));
			if (alertCategory != null && ALERT_CATEGORIES.contains(alertCategory)) {
				gameMapper.insertAlert(sessionId, SOURCE_SHORT_CHAT, alertCategory);
			}
		});
	}

	private static Integer correctChoiceIndex(List<AiDialogue.Choice> choices) {
		return choices.stream()
				.filter(choice -> Boolean.TRUE.equals(choice.isCorrect()))
				.map(AiDialogue.Choice::index)
				.findFirst()
				.orElse(null);
	}

	private DefaultContent defaultContent(SessionRow session) {
		return defaultContentProvider.get(session.getPlaceCode(), session.getDefaultContent(), session.getCommLevel());
	}

	private static ChatAnswer answer(ChatTurn turn, int attemptNo, String text, Boolean correct, boolean unknown,
			boolean blocked, Integer responseLatencyMs) {
		return ChatAnswer.builder()
				.turnId(turn.getTurnId())
				.attemptNo(attemptNo)
				.answerText(text)
				.isCorrect(correct)
				.isUnknown(unknown)
				.isBlocked(blocked)
				.responseLatencyMs(responseLatencyMs)
				.build();
	}
}
