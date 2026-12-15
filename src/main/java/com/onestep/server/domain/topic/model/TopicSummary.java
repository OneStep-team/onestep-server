package com.onestep.server.domain.topic.model;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class TopicSummary {

	private Long topicId;
	private String title;
	private String placeName;
	private String npcEmotion;
	private String targetSkill;
	private Boolean isDefault;
	private String authorName;
}
