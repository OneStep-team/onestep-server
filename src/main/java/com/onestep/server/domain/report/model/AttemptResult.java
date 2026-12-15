package com.onestep.server.domain.report.model;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class AttemptResult {

	private Integer attemptNo;
	private String targetEmotion;
	private String detectedEmotion;
	private BigDecimal eyeContactRatio;
	private Boolean isSuccess;
}
