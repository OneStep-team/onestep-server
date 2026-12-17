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
	private String status;
	private String summary;
	private String homeMission;
	private String detail;
	private String topicTitle;
	private LocalDateTime startedAt;
}
