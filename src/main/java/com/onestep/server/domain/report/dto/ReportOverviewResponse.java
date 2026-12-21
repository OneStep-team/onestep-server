package com.onestep.server.domain.report.dto;

import com.onestep.server.domain.report.model.ReportSummary;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ReportOverviewResponse(
		String period,
		LocalDate fromDate,
		LocalDate toDate,
		ChildInfo child,
		WeeklyPracticeResponse weekly,
		int sessionCount,
		int prevSessionCount,
		int totalMinutes,
		Double avgFirstTryAccuracy,
		Double avgEyeContactRatio,
		Double eyeContactDelta,
		Double avgSpeechWordCount,
		List<EmotionStatRow> emotionStats,
		String topConfusedPair,
		String latestParentSummary,
		LatestHomeMission latestHomeMission,
		List<ReportSummary> recentSessions,
		List<SafetyAlertItem> safetyAlerts,
		String aiDraftAssessment,
		String aiDraftPlan,
		OverallReview review) {

	public record ChildInfo(
			Long childId,
			String nickname,
			int age,
			int commLevel) {
	}

	public record EmotionStatRow(
			String emotion,
			int attempts,
			Integer successRate,
			Double avgEyeContactRatio,
			String confusedWith) {
	}

	public record LatestHomeMission(
			Long reportId,
			String title,
			String targetSkill,
			int durationMinutes,
			String situationAndPrep) {
	}

	public record SafetyAlertItem(
			Long alertId,
			Long sessionId,
			String topicTitle,
			String placeName,
			String npcEmotion,
			String source,
			String category,
			LocalDateTime createdAt) {
	}

	public record OverallReview(
			String reviewStatus,
			String assessment,
			String plan,
			String orgName,
			String reviewerName,
			LocalDateTime reviewedAt) {
	}
}
