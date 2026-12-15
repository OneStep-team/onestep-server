package com.onestep.server.domain.place.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class PlaceOptionResponse {

	private Long placeId;
	private String code;
	private String name;
	private String npcName;
}
