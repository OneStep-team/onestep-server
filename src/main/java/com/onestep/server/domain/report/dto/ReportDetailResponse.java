package com.onestep.server.domain.report.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import com.onestep.server.domain.report.model.ReportRow;
import java.time.LocalDateTime;
import java.util.List;

public record ReportDetailResponse(
		Long reportId,
		Long sessionId,
		String status,
		String summary,
		String homeMission,
		@JsonRawValue String detail,
		String topicTitle,
		String placeName,
		String placeCode,
		String npcName,
		String npcEmotion,
		String targetSkill,
		Integer durationSeconds,
		String reviewStatus,
		String reviewerName,
		LocalDateTime reviewedAt,
		@JsonRawValue String counselorReview,
		ClinicalMetricsDto clinicalMetrics,
		LocalDateTime startedAt) {

	public record ClinicalMetricsDto(
			Double firstTryAccuracy,
			Double avgEyeContactRatio,
			Double avgSpeechWordCount,
			String goalStatus,
			String goalDetail,
			List<String> observedCommFunctions,
			List<String> confusedEmotions,
			List<TurnMetric> turns,
			List<AttemptMetric> videoAttempts,
			List<AlertMetric> alerts) {
	}

	public record TurnMetric(
			int turnNo,
			String turnRole,
			boolean firstTryCorrect,
			int totalAttempts,
			String promptCode,
			Double avgResponseLatencyMs,
			String note) {
	}

	public record AttemptMetric(
			int attemptNo,
			boolean isGuided,
			String targetEmotion,
			String detectedEmotion,
			Double confidence,
			Double eyeContactRatio,
			Integer speechWordCount,
			String speechText,
			boolean isSuccess,
			boolean isBlocked,
			String exceptionType) {
	}

	public record AlertMetric(
			String source,
			String category,
			LocalDateTime createdAt) {
	}

	public static ReportDetailResponse from(ReportRow report, ClinicalMetricsDto clinicalMetrics) {
		return new ReportDetailResponse(
				report.getReportId(),
				report.getSessionId(),
				report.getStatus(),
				report.getSummary(),
				report.getHomeMission(),
				report.getDetail(),
				report.getTopicTitle(),
				report.getPlaceName(),
				report.getPlaceCode(),
				report.getNpcName(),
				report.getNpcEmotion(),
				report.getTargetSkill(),
				report.getDurationSeconds(),
				report.getReviewStatus() != null ? report.getReviewStatus() : "DRAFT",
				report.getReviewerName(),
				report.getReviewedAt(),
				report.getCounselorReview(),
				clinicalMetrics,
				report.getStartedAt());
	}
}
