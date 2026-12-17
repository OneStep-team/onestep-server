package com.onestep.server.domain.report.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LearningProfileUpsert {

	private Long childId;
	private Integer completedSessionCount;
	private String recentTopicIds;
	private String recentEpisodeSummaries;
	private String emotionStats;
	private String confusedEmotionPairs;
	private String weakTurnRole;
	private String recentClosingChoices;
	private String lastHomeMission;
}
