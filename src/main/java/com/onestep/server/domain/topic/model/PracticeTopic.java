package com.onestep.server.domain.topic.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PracticeTopic {

	private Long topicId;
	private Long memberId;
	private Long placeId;
	private String title;
	private String npcEmotion;
	private String situation;
	private String targetSkill;
	private Integer difficulty;
}
