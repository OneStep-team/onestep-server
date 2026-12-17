package com.onestep.server.infra.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public final class AiVideoLetter {

	private AiVideoLetter() {
	}

	public record PrepareRequest(
			String placeCode,
			String npcName,
			String childNickname,
			Integer commLevel,
			String targetEmotion,
			String topicTitle,
			String topicSituation,
			String targetSkill,
			String modelAnswerSpeech) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record PrepareResponse(
			Long sessionId,
			String greetingText,
			String greetingAudioBase64,
			String speechHintText,
			String successText,
			String audioMimeType,
			AiDialogue.Timings timings,
			boolean preparedFromDialogueCache) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record FeedbackAudio(String kind, String text, String audioBase64, String mimeType) {
	}

	public record EvaluateRequest(
			Long sessionId,
			int attemptNo,
			@JsonProperty("isGuided") boolean isGuided,
			String npcName,
			String placeCode,
			int commLevel,
			String targetEmotion,
			String topicTitle,
			String topicSituation,
			String targetSkill,
			String detectedEmotion,
			Double confidence,
			Double peakConfidence,
			Double targetMatchRatio,
			Double eyeContactRatio,
			@JsonProperty("isExpressionOk") Boolean isExpressionOk,
			String expressionCue,
			String exceptionType,
			String speechText,
			String audioFilename,
			String audioMimeType,
			Boolean includeTtsAudio,
			Integer speechStartLatencyMs,
			Integer speechDurationMs,
			Integer targetMatchedDurationMs,
			Double facePresenceRatio,
			Boolean lowVolumeDetected,
			Map<String, Double> emotionScores) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record EvaluateResponse(
			int attemptNo,
			@JsonProperty("isGuided") boolean isGuided,
			String targetEmotion,
			String detectedEmotion,
			Double confidence,
			Double peakConfidence,
			Double targetMatchRatio,
			Double eyeContactRatio,
			String speechText,
			@JsonProperty("isExpressionOk") Boolean isExpressionOk,
			@JsonProperty("isSpeechOk") Boolean isSpeechOk,
			@JsonProperty("isSuccess") boolean isSuccess,
			String failureReason,
			String exceptionType,
			@JsonProperty("isBlocked") boolean isBlocked,
			String alertCategory,
			String stabilizingMessage,
			String npcReaction,
			String expressionCoachingText,
			List<FeedbackAudio> feedbackAudios,
			boolean playEndingAnimation,
			boolean showModelAnswer,
			String modelAnswerExpressionGuide,
			String modelAnswerSpeech,
			String evalTier,
			@JsonProperty("isFallback") boolean isFallback) {
	}
}
