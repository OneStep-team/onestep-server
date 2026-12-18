package com.onestep.server.domain.game.model;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class LearningProfileRow {

	private Integer completedSessionCount;
	private String recentTopicIds;
	private String confusedEmotionPairs;
	private String weakTurnRole;
	private String recentClosingChoices;
	private String lastHomeMission;
	private String recentEpisodeSummaries;
	private String emotionStats;
}
