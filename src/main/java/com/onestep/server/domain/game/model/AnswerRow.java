package com.onestep.server.domain.game.model;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class AnswerRow {

	private Integer turnNo;
	private Integer attemptNo;
	private String answerText;
	private Boolean isCorrect;
	private Boolean isUnknown;
	private Boolean isBlocked;
	private Integer responseLatencyMs;
}
