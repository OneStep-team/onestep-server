package com.onestep.server.domain.game.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.onestep.server.domain.game.model.VideoLetterProgress;
import com.onestep.server.infra.ai.dto.AiVideoLetter;
import java.util.List;

public record VideoLetterResponse(
		int attemptNo,
		@JsonProperty("isSuccess") boolean isSuccess,
		String failureReason,
		String npcReaction,
		String expressionCoachingText,
		List<FeedbackAudioResponse> feedbackAudios,
		boolean showModelAnswer,
		String modelAnswerExpressionGuide,
		String modelAnswerSpeech,
		boolean playEndingAnimation,
		@JsonProperty("isBlocked") boolean isBlocked,
		String stabilizingMessage,
		int remainingChances,
		boolean finished) {

	public static VideoLetterResponse of(int attemptNo, AiVideoLetter.EvaluateResponse result,
			VideoLetterProgress progress) {
		List<FeedbackAudioResponse> audios = result.feedbackAudios() == null ? List.of()
				: result.feedbackAudios().stream().map(FeedbackAudioResponse::from).toList();
		return new VideoLetterResponse(attemptNo, result.isSuccess(), result.failureReason(), result.npcReaction(),
				result.expressionCoachingText(), audios, result.showModelAnswer(), result.modelAnswerExpressionGuide(),
				result.modelAnswerSpeech(), result.playEndingAnimation(), result.isBlocked(),
				result.stabilizingMessage(), progress.remainingChances(), progress.isFinished());
	}
}
