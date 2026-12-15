package com.onestep.server.domain.topic.model;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class TopicDetail {

	private Long topicId;
	private Long memberId;
	private String title;
	private Long placeId;
	private String placeName;
	private String npcEmotion;
	private String situation;
	private String targetSkill;
	private Integer difficulty;
	private Boolean isDefault;
	private String authorName;
	private LocalDateTime createdAt;
}
