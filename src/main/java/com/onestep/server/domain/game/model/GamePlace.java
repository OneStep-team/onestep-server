package com.onestep.server.domain.game.model;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class GamePlace {

	private Long placeId;
	private String code;
	private String name;
	private Long npcId;
	private String npcName;
	private String npcModelKey;
}
