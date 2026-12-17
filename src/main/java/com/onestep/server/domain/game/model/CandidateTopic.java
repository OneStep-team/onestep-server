package com.onestep.server.domain.game.model;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CandidateTopic {

	private Long topicId;
	private String title;
	private String npcEmotion;
	private String situation;
	private String targetSkill;
	private Integer difficulty;
	private Boolean isDefault;
}
