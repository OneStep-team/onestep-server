package com.onestep.server.domain.report;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class ReportReviewAndOverviewTest extends IntegrationTest {

	private Long memberId;
	private Long childId;
	private Long doneReportId;
	private Long failedReportId;

	@BeforeEach
	void setUp() {
		memberId = testData.insertMember("hil-report@onestep.com");
		childId = testData.insertChild(memberId);
		Long session1 = testData.insertSession(childId, 1L);
		doneReportId = testData.insertReport(session1, "DONE");
		Long session2 = testData.insertSession(childId, 2L);
		failedReportId = testData.insertReport(session2, "FAILED");
	}

	@Test
	@DisplayName("종합 리포트 overview는 1W와 4W 기간을 집계하고 상담사 검토 저장 후 재조회된다")
	void overviewAndOverallReview() throws Exception {
		mockMvc.perform(get("/api/reports/overview").param("period", "1W")
						.header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.period").value("1W"))
				.andExpect(jsonPath("$.result.child.childId").value(childId))
				.andExpect(jsonPath("$.result.sessionCount").value(2))
				.andExpect(jsonPath("$.result.emotionStats.length()").value(5))
				.andExpect(jsonPath("$.result.aiDraftAssessment").isNotEmpty())
				.andExpect(jsonPath("$.result.aiDraftPlan").isNotEmpty());

		String reviewBody = """
				{
				  "period": "4W",
				  "reviewStatus": "APPROVED",
				  "assessment": "상담사 수정 종합 소견",
				  "plan": "향후 2주간 시각 단서 병행",
				  "orgName": "한걸음 센터",
				  "reviewerName": "김지연 언어재활사"
				}
				""";

		mockMvc.perform(put("/api/reports/overview/review")
						.header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content(reviewBody))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.period").value("4W"))
				.andExpect(jsonPath("$.result.review.reviewStatus").value("APPROVED"))
				.andExpect(jsonPath("$.result.review.assessment").value("상담사 수정 종합 소견"))
				.andExpect(jsonPath("$.result.review.reviewerName").value("김지연 언어재활사"))
				.andExpect(jsonPath("$.result.review.reviewedAt").exists());
	}

	@Test
	@DisplayName("회기별 리포트 검토·수정을 저장하고 확정할 수 있다")
	void saveAndApproveSessionReportReview() throws Exception {
		String body = """
				{
				  "reviewStatus": "APPROVED",
				  "orgName": "한걸음 발달센터",
				  "reviewerName": "김지연 언어재활사",
				  "syncToGuardian": true,
				  "goalStatus": "부분 달성",
				  "goalDetail": "수용 2/3 독립, 표현 2차 충족",
				  "clinicalAssessment": "수정된 임상 소견입니다.",
				  "safetyFollowUp": "추가 특이사항 없음",
				  "nextPlan": "슬픔과 차분함 비교 활동을 진행합니다.",
				  "turns": [{ "turnNo": 1, "promptCode": "I", "note": "독립 반응" }],
				  "missionScripts": ["오늘 기분 어땠는지 함께 이야기해 볼까?"]
				}
				""";

		mockMvc.perform(put("/api/reports/{id}/review", doneReportId)
						.header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.reviewStatus").value("APPROVED"))
				.andExpect(jsonPath("$.result.reviewerName").value("김지연 언어재활사"))
				.andExpect(jsonPath("$.result.reviewedAt").exists())
				.andExpect(jsonPath("$.result.counselorReview.clinicalAssessment").value("수정된 임상 소견입니다."))
				.andExpect(jsonPath("$.result.counselorReview.syncToGuardian").value(true))
				.andExpect(jsonPath("$.result.clinicalMetrics").exists())
				.andExpect(jsonPath("$.result.turns").doesNotExist())
				.andExpect(jsonPath("$.result.attempts").doesNotExist());

		mockMvc.perform(get("/api/reports/{id}", doneReportId)
						.header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.reviewStatus").value("APPROVED"))
				.andExpect(jsonPath("$.result.counselorReview.goalStatus").value("부분 달성"));
	}

	@Test
	@DisplayName("완료되지 않은 리포트 검토는 409, 타인 리포트는 403, 없는 리포트는 404")
	void reviewGuards() throws Exception {
		String draftBody = """
				{ "reviewStatus": "DRAFT", "clinicalAssessment": "임시 저장" }
				""";
		Long otherMemberId = testData.insertMember("other-hil@onestep.com");

		mockMvc.perform(put("/api/reports/{id}/review", failedReportId)
						.header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content(draftBody))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("REVIEW_NOT_READY"));

		mockMvc.perform(put("/api/reports/{id}/review", doneReportId)
						.header(HttpHeaders.AUTHORIZATION, guardianToken(otherMemberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content(draftBody))
				.andExpect(status().isForbidden());

		mockMvc.perform(put("/api/reports/{id}/review", 999_999L)
						.header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content(draftBody))
				.andExpect(status().isNotFound());
	}
}
