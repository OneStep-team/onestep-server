package com.onestep.server.domain.game.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatAnswer {

	private Long answerId;
	private Long turnId;
	private Integer attemptNo;
	private String answerText;
	private Boolean isCorrect;
	private Boolean isUnknown;
	private Boolean isBlocked;
	private Integer responseLatencyMs;
}
