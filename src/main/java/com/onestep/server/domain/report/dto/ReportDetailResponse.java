package com.onestep.server.domain.report.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import com.onestep.server.domain.report.model.ReportRow;
import java.time.LocalDateTime;

public record ReportDetailResponse(
		Long reportId,
		String status,
		String summary,
		String homeMission,
		@JsonRawValue String detail,
		@JsonRawValue String metrics,
		String topicTitle,
		LocalDateTime startedAt) {

	public static ReportDetailResponse from(ReportRow report) {
		return new ReportDetailResponse(
				report.getReportId(),
				report.getStatus(),
				report.getSummary(),
				report.getHomeMission(),
				report.getDetail(),
				report.getMetrics(),
				report.getTopicTitle(),
				report.getStartedAt());
	}
}
