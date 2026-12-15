package com.onestep.server.domain.report.model;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ReportRow {

	private Long reportId;
	private Long ownerMemberId;
	private Long sessionId;
	private String status;
	private String summary;
	private String homeMission;
	private String topicTitle;
	private String npcEmotion;
	private String closingChoice;
	private LocalDateTime startedAt;
}
