package com.onestep.server.domain.game.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.onestep.server.domain.game.model.GamePlace;
import com.onestep.server.domain.game.model.GameTopic;
import java.util.List;

public record GamePlaceResponse(Long placeId, String code, String name, Npc npc, List<Topic> topics) {

	public record Npc(Long npcId, String name, String modelKey) {
	}

	public record Topic(Long topicId, String title, String npcEmotion, @JsonProperty("isDefault") boolean isDefault) {

		private static Topic from(GameTopic topic) {
			return new Topic(topic.getTopicId(), topic.getTitle(), topic.getNpcEmotion(), topic.getIsDefault());
		}
	}

	public static GamePlaceResponse of(GamePlace place, List<GameTopic> topics) {
		Npc npc = place.getNpcId() == null ? null
				: new Npc(place.getNpcId(), place.getNpcName(), place.getNpcModelKey());
		return new GamePlaceResponse(place.getPlaceId(), place.getCode(), place.getName(), npc,
				topics.stream().map(Topic::from).toList());
	}
}
