package com.onestep.server.domain.game.model;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class GameTopic {

	private Long topicId;
	private Long placeId;
	private String title;
	private String npcEmotion;
	private Boolean isDefault;
}
