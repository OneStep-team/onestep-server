package com.onestep.server.domain.report.model;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class EmotionConfusion {

	private String target;
	private String detected;
	private Integer count;
}
