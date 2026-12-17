package com.onestep.server.domain.game.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatTurn {

	private Long turnId;
	private Long sessionId;
	private Integer turnNo;
	private String turnRole;
	private String npcLine;
	private String choices;
	private String hint;
}
