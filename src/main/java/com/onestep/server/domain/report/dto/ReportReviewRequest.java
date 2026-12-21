package com.onestep.server.domain.report.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ReportReviewRequest(
		@NotBlank @Pattern(regexp = "DRAFT|APPROVED", message = "reviewStatus는 DRAFT 또는 APPROVED여야 합니다.")
		String reviewStatus,
		@Size(max = 100) String orgName,
		@Size(max = 60) String reviewerName,
		Boolean syncToGuardian,
		@Size(max = 30) String goalStatus,
		@Size(max = 200) String goalDetail,
		@Size(max = 3000) String clinicalAssessment,
		@Size(max = 1000) String safetyFollowUp,
		@Size(max = 2000) String nextPlan,
		List<TurnReview> turns,
		List<String> missionScripts) {

	public record TurnReview(
			int turnNo,
			@Size(max = 10) String promptCode,
			@Size(max = 300) String note) {
	}
}
