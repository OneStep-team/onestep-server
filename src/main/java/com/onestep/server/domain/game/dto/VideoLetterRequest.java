package com.onestep.server.domain.game.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.onestep.server.domain.game.model.VideoLetterException;
import com.onestep.server.domain.topic.model.Emotion;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import java.util.Map;

public record VideoLetterRequest(
		Emotion detectedEmotion,
		@DecimalMin("0") @DecimalMax("1") Double confidence,
		@DecimalMin("0") @DecimalMax("1") Double peakConfidence,
		@DecimalMin("0") @DecimalMax("100") Double targetMatchRatio,
		@DecimalMin("0") @DecimalMax("100") Double eyeContactRatio,
		@JsonProperty("isExpressionOk") Boolean isExpressionOk,
		String expressionCue,
		VideoLetterException exceptionType,
		@Min(0) Integer speechStartLatencyMs,
		@Min(0) Integer speechDurationMs,
		@Min(0) Integer targetMatchedDurationMs,
		@DecimalMin("0") @DecimalMax("100") Double facePresenceRatio,
		Boolean lowVolumeDetected,
		Map<String, Double> emotionScores) {
}
