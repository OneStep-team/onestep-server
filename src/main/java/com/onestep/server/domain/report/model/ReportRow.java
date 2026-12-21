package com.onestep.server.domain.report.model;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ReportRow {

	private Long reportId;
	private Long sessionId;
	private Long ownerMemberId;
	private Long childId;
	private String status;
	private String summary;
	private String homeMission;
	private String detail;
	private String topicTitle;
	private String placeName;
	private String placeCode;
	private String npcName;
	private String npcEmotion;
	private String targetSkill;
	private Integer durationSeconds;
	private String reviewStatus;
	private String counselorReview;
	private String reviewerName;
	private LocalDateTime reviewedAt;
	private LocalDateTime startedAt;
}
