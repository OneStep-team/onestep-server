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
	private String status;
	private LocalDateTime createdAt;
}
