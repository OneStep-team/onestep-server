package com.onestep.server.domain.game.service;

import com.onestep.server.domain.game.dto.GameClosingRequest;
import com.onestep.server.domain.game.dto.GameClosingResponse;
import com.onestep.server.domain.game.error.GameErrorCode;
import com.onestep.server.domain.game.mapper.GameMapper;
import com.onestep.server.domain.game.model.ChatAnswer;
import com.onestep.server.domain.game.model.ChatTurn;
import com.onestep.server.domain.game.model.ClosingChoice;
import com.onestep.server.domain.game.model.SessionRow;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.infra.ai.AiCallException;
import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.infra.ai.dto.AiDialogue;
import com.onestep.server.infra.ai.dto.AiVideoLetter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class GameClosingService {

	private static final int CLOSING_TURN_NO = 4;

	private final GameMapper gameMapper;
	private final GameSessionReader sessionReader;
	private final ChatTurnConverter chatTurnConverter;
	private final AiClient aiClient;
	private final SessionCompleter sessionCompleter;
	private final TransactionTemplate transactionTemplate;

	public GameClosingResponse close(Long memberId, Long sessionId, GameClosingRequest request) {
		SessionRow session = sessionReader.getOwnedSession(memberId, sessionId);
		if ("READY".equals(session.getStatus()) && request.choice() == ClosingChoice.VIDEO_LETTER) {
			return GameClosingResponse.ready(prepareVideoLetter(session));
		}
		ChatTurn closingTurn = gameMapper.findTurn(sessionId, CLOSING_TURN_NO);
		if (!"CHAT".equals(session.getStatus()) || closingTurn == null) {
			throw new BusinessException(GameErrorCode.INVALID_STATUS);
		}
		String answerText = chatTurnConverter.readChoices(closingTurn).stream()
				.filter(choice -> request.choice().name().equals(choice.closingChoice()))
				.map(AiDialogue.Choice::text)
				.findFirst()
				.orElse(request.choice().name());

		if (request.choice() == ClosingChoice.QUIT) {
			transactionTemplate.executeWithoutResult(status -> {
				gameMapper.lockSession(sessionId);
				SessionRow latest = gameMapper.findSession(sessionId);
				if (latest == null || !"CHAT".equals(latest.getStatus())) {
					throw new BusinessException(GameErrorCode.INVALID_STATUS);
				}
				saveClosingAnswer(closingTurn, answerText);
				sessionCompleter.complete(sessionId, ClosingChoice.QUIT.name());
			});
			return GameClosingResponse.done();
		}

		AiVideoLetter.PrepareResponse prepare = prepareVideoLetter(session);
		transactionTemplate.executeWithoutResult(status -> {
			gameMapper.lockSession(sessionId);
			SessionRow latest = gameMapper.findSession(sessionId);
			if (latest == null || !"CHAT".equals(latest.getStatus())) {
				throw new BusinessException(GameErrorCode.INVALID_STATUS);
			}
			saveClosingAnswer(closingTurn, answerText);
			gameMapper.updateSessionStatus(sessionId, "READY", ClosingChoice.VIDEO_LETTER.name(), false);
		});
		return GameClosingResponse.ready(prepare);
	}

	public GameClosingResponse finish(Long memberId, Long sessionId) {
		sessionReader.getOwnedSession(memberId, sessionId);
		transactionTemplate.executeWithoutResult(status -> {
			gameMapper.lockSession(sessionId);
			SessionRow latest = gameMapper.findSession(sessionId);
			if (latest != null && "DONE".equals(latest.getStatus())) {
				return;
			}
			if (latest == null || (!"READY".equals(latest.getStatus()) && !"CALL".equals(latest.getStatus()))) {
				throw new BusinessException(GameErrorCode.INVALID_STATUS);
			}
			sessionCompleter.complete(sessionId, null);
		});
		return GameClosingResponse.done();
	}

	private AiVideoLetter.PrepareResponse prepareVideoLetter(SessionRow session) {
		AiVideoLetter.PrepareResponse prepare = aiClient.prepareVideoLetter(session.getSessionId(),
				new AiVideoLetter.PrepareRequest(session.getPlaceCode(), session.getNpcName(),
						session.getChildNickname(), session.getCommLevel(), session.getNpcEmotion(),
						session.getTopicTitle(), session.getTopicSituation(), session.getTargetSkill(), null));
		if (prepare == null) {
			throw new AiCallException();
		}
		return prepare;
	}

	private void saveClosingAnswer(ChatTurn closingTurn, String answerText) {
		gameMapper.insertAnswer(ChatAnswer.builder()
				.turnId(closingTurn.getTurnId())
				.attemptNo(gameMapper.countAnswers(closingTurn.getTurnId()) + 1)
				.answerText(answerText)
				.isCorrect(null)
				.isUnknown(false)
				.isBlocked(false)
				.build());
	}
}
