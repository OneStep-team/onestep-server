package com.onestep.server.domain.report.dto;

import com.onestep.server.domain.report.model.ReportRow;
import java.time.LocalDateTime;

public record ReportDetailResponse(
		Long reportId,
		String status,
		String summary,
		String homeMission,
		String topicTitle,
		LocalDateTime startedAt) {

	public static ReportDetailResponse from(ReportRow report) {
		return new ReportDetailResponse(
				report.getReportId(),
				report.getStatus(),
				report.getSummary(),
				report.getHomeMission(),
				report.getTopicTitle(),
				report.getStartedAt());
	}
}
