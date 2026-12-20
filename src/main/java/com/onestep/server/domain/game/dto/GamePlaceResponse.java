package com.onestep.server.domain.game.dto;

import com.onestep.server.domain.game.model.GamePlace;

public record GamePlaceResponse(Long placeId, String code, String name, Npc npc) {

	public record Npc(Long npcId, String name, String modelKey) {
	}

	public static GamePlaceResponse from(GamePlace place) {
		Npc npc = place.getNpcId() == null ? null
				: new Npc(place.getNpcId(), place.getNpcName(), place.getNpcModelKey());
		return new GamePlaceResponse(place.getPlaceId(), place.getCode(), place.getName(), npc);
	}
}
