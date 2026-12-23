package com.onestep.server.domain.report.service;

import com.onestep.server.domain.game.mapper.GameMapper;
import com.onestep.server.domain.game.model.AnswerRow;
import com.onestep.server.domain.game.model.ChatTurn;
import com.onestep.server.domain.game.model.SessionRow;
import com.onestep.server.domain.game.model.VideoLetterAttempt;
import com.onestep.server.domain.game.service.AiContextFactory;
import com.onestep.server.domain.game.service.ChatTurnConverter;
import com.onestep.server.infra.ai.dto.AiDialogue;
import com.onestep.server.infra.ai.dto.AiReport;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReportRequestFactory {

	private static final int HIGHLIGHT_FROM_ATTEMPT_NO = 3;

	private final GameMapper gameMapper;
	private final AiContextFactory aiContextFactory;
	private final ChatTurnConverter chatTurnConverter;
	private final Clock clock;

	public AiReport.Request create(SessionRow session) {
		List<AnswerRow> answers = gameMapper.findAnswers(session.getSessionId());
		List<AiReport.ChatTurn> chatTurns = gameMapper.findTurns(session.getSessionId()).stream()
				.map(turn -> toChatTurn(turn, answers))
				.toList();
		List<AiReport.VideoLetterAttempt> videoAttempts = gameMapper.findAttempts(session.getSessionId()).stream()
				.map(ReportRequestFactory::toVideoLetterAttempt)
				.toList();
		List<AiReport.SafetyAlert> alerts = gameMapper.findAlerts(session.getSessionId()).stream()
				.map(alert -> new AiReport.SafetyAlert(alert.getSource(), alert.getCategory(), null))
				.toList();
		LocalDateTime endedAt = session.getEndedAt() != null ? session.getEndedAt() : LocalDateTime.now(clock);

		return new AiReport.Request(
				session.getSessionId(),
				"DONE",
				session.getPlaceCode(),
				session.getNpcName(),
				session.getTopicId(),
				session.getTopicTitle(),
				session.getTopicSituation(),
				session.getNpcEmotion(),
				session.getTargetSkill(),
				session.getClosingChoice(),
				session.getIsFallback(),
				Duration.between(session.getStartedAt(), endedAt).toSeconds(),
				aiContextFactory.childProfile(session.getChildId(), session.getChildNickname(), session.getBirthDate(),
						session.getCommLevel(), session.getInterests()),
				chatTurns,
				videoAttempts,
				alerts,
				aiContextFactory.ragDocuments(session.getPlaceId()));
	}

	private static AiReport.VideoLetterAttempt toVideoLetterAttempt(VideoLetterAttempt attempt) {
		return new AiReport.VideoLetterAttempt(
				attempt.getAttemptNo(),
				Boolean.TRUE.equals(attempt.getIsGuided()),
				attempt.getTargetEmotion(),
				attempt.getDetectedEmotion(),
				attempt.getConfidence(),
				attempt.getEyeContactRatio(),
				attempt.getSpeechText(),
				attempt.getSpeechStartLatencyMs(),
				attempt.getIsLowVolume(),
				attempt.getIsExpressionOk(),
				attempt.getIsSpeechOk(),
				Boolean.TRUE.equals(attempt.getIsSuccess()),
				attempt.getExceptionType(),
				Boolean.TRUE.equals(attempt.getIsBlocked()));
	}

	private AiReport.ChatTurn toChatTurn(ChatTurn turn, List<AnswerRow> answers) {
		List<AiDialogue.Choice> choices = chatTurnConverter.readChoices(turn);
		List<AiReport.ChatAnswer> turnAnswers = answers.stream()
				.filter(answer -> answer.getTurnNo().equals(turn.getTurnNo()))
				.map(answer -> new AiReport.ChatAnswer(
						answer.getAttemptNo(),
						answer.getAnswerText(),
						answer.getIsCorrect(),
						answer.getIsUnknown(),
						answer.getIsBlocked(),
						null,
						choiceType(choices, answer.getAnswerText()),
						answer.getAttemptNo() >= HIGHLIGHT_FROM_ATTEMPT_NO,
						answer.getResponseLatencyMs()))
				.toList();
		return new AiReport.ChatTurn(turn.getTurnNo(), turn.getTurnRole(), turn.getNpcLine(), turn.getHint(),
				turnAnswers);
	}

	private static String choiceType(List<AiDialogue.Choice> choices, String answerText) {
		return choices.stream()
				.filter(choice -> choice.text().equals(answerText))
				.map(AiDialogue.Choice::choiceType)
				.findFirst()
				.orElse(null);
	}
}
