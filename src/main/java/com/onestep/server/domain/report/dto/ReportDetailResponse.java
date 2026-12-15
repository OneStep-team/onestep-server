package com.onestep.server.domain.report.dto;

import com.onestep.server.domain.report.model.AttemptResult;
import com.onestep.server.domain.report.model.ReportRow;
import com.onestep.server.domain.report.model.TurnResult;
import java.time.LocalDateTime;
import java.util.List;

public record ReportDetailResponse(
		Long reportId,
		String status,
		String summary,
		String homeMission,
		Session session,
		List<TurnResult> turns,
		List<AttemptResult> attempts) {

	public static ReportDetailResponse of(ReportRow report, List<TurnResult> turns, List<AttemptResult> attempts) {
		return new ReportDetailResponse(
				report.getReportId(),
				report.getStatus(),
				report.getSummary(),
				report.getHomeMission(),
				new Session(report.getTopicTitle(), report.getNpcEmotion(), report.getClosingChoice(), report.getStartedAt()),
				turns,
				attempts);
	}

	public record Session(String topicTitle, String npcEmotion, String closingChoice, LocalDateTime startedAt) {
	}
}
