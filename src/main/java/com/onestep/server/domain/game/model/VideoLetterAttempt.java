package com.onestep.server.domain.game.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VideoLetterAttempt {

	private Long attemptId;
	private Long sessionId;
	private Integer attemptNo;
	private Boolean isGuided;
	private String targetEmotion;
	private String detectedEmotion;
	private Double confidence;
	private Double eyeContactRatio;
	private String speechText;
	private Integer speechStartLatencyMs;
	private Boolean isLowVolume;
	private Boolean isExpressionOk;
	private Boolean isSpeechOk;
	private Boolean isSuccess;
	private String exceptionType;
	private Boolean isBlocked;
}
