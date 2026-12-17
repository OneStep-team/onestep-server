package com.onestep.server.domain.game.model;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class PlaceContext {

	private Long placeId;
	private String code;
	private String name;
	private String defaultContent;
	private String npcName;
	private String npcPersonality;
}
