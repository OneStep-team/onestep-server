package com.onestep.server.domain.report.model;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class TurnResult {

	private String turnRole;
	private Boolean isCorrect;
	private Integer unknownCount;
}
