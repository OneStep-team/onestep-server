package com.onestep.server.domain.report.model;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class PeriodAlertRow {

	private Long alertId;
	private Long sessionId;
	private String topicTitle;
	private String placeName;
	private String npcEmotion;
	private String source;
	private String category;
	private LocalDateTime createdAt;
}
