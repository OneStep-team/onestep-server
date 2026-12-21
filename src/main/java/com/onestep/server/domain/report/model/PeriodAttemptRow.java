package com.onestep.server.domain.report.model;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class PeriodAttemptRow {

	private Long sessionId;
	private String targetEmotion;
	private String detectedEmotion;
	private Double eyeContactRatio;
	private Boolean isSuccess;
	private String speechText;
}
