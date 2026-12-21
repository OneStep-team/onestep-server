package com.onestep.server.domain.report.model;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ReportSummary {

	private Long reportId;
	private Long sessionId;
	private String topicTitle;
	private String placeName;
	private String placeCode;
	private String npcEmotion;
	private String targetSkill;
	private String status;
	private String reviewStatus;
	private Boolean hasAlert;
	private Double firstTryAccuracy;
	private Double avgEyeContactRatio;
	private Integer durationSeconds;
	private LocalDateTime createdAt;
}
