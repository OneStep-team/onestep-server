package com.onestep.server.domain.report.model;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OverallReviewRow {

	private Long childId;
	private String periodKey;
	private String reviewStatus;
	private String assessment;
	private String plan;
	private String orgName;
	private String reviewerName;
	private LocalDateTime reviewedAt;
	private LocalDateTime updatedAt;
}
