package com.onestep.server.domain.report;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class ReportReadTest extends IntegrationTest {

	private Long memberId;
	private Long reportId;

	@BeforeEach
	void setUp() {
		memberId = testData.insertMember("report@onestep.com");
		Long sessionId = testData.insertSession(testData.insertChild(memberId), 1L);
		reportId = testData.insertReport(sessionId, "DONE");
	}

	@Test
	@DisplayName("리포트 목록에 연습 주제 제목과 상태가 나온다")
	void list() throws Exception {
		mockMvc.perform(get("/api/reports").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result[0].reportId").value(reportId))
				.andExpect(jsonPath("$.result[0].topicTitle").value("그네를 높이 탄 날"))
				.andExpect(jsonPath("$.result[0].status").value("DONE"));
	}

	@Test
	@DisplayName("리포트 상세에 AI가 정리한 summary, 분석, 지표와 연습 주제 제목이 나온다")
	void detail() throws Exception {
		mockMvc.perform(get("/api/reports/{id}", reportId).header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.reportId").value(reportId))
				.andExpect(jsonPath("$.result.status").value("DONE"))
				.andExpect(jsonPath("$.result.summary").value("기쁨 감정은 잘 읽었어요."))
				.andExpect(jsonPath("$.result.homeMission").value("가족의 표정을 보고 기분을 맞혀 보세요."))
				.andExpect(jsonPath("$.result.detail.sessionOverview").value("생일 케이크 세션"))
				.andExpect(jsonPath("$.result.metrics.overallFirstTryAccuracy").value(66.7))
				.andExpect(jsonPath("$.result.topicTitle").value("그네를 높이 탄 날"))
				.andExpect(jsonPath("$.result.startedAt").exists())
				.andExpect(jsonPath("$.result.turns").doesNotExist())
				.andExpect(jsonPath("$.result.attempts").doesNotExist());
	}

	@Test
	@DisplayName("다른 보호자의 리포트는 403, 없는 리포트는 404다")
	void forbiddenAndNotFound() throws Exception {
		Long otherMemberId = testData.insertMember("other-report@onestep.com");

		mockMvc.perform(get("/api/reports/{id}", reportId).header(HttpHeaders.AUTHORIZATION, guardianToken(otherMemberId)))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/reports/{id}", 999_999L).header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isNotFound());
	}
}
