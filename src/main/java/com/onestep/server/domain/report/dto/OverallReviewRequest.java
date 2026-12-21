package com.onestep.server.domain.report.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OverallReviewRequest(
		@NotBlank @Pattern(regexp = "1W|4W", message = "period는 1W 또는 4W여야 합니다.")
		String period,
		@NotBlank @Pattern(regexp = "DRAFT|APPROVED", message = "reviewStatus는 DRAFT 또는 APPROVED여야 합니다.")
		String reviewStatus,
		@Size(max = 3000) String assessment,
		@Size(max = 3000) String plan,
		@Size(max = 100) String orgName,
		@Size(max = 60) String reviewerName) {
}
