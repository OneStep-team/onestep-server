package com.onestep.server.domain.report;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.support.IntegrationTest;
import java.math.BigDecimal;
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
		Long emotionTurn = testData.insertTurn(sessionId, 1, "EMOTION");
		testData.insertAnswer(emotionTurn, 1, false, false);
		testData.insertAnswer(emotionTurn, 2, true, false);
		Long situationTurn = testData.insertTurn(sessionId, 2, "SITUATION");
		testData.insertAnswer(situationTurn, 1, false, true);
		testData.insertAttempt(sessionId, 1, "HAPPY", "NEUTRAL", new BigDecimal("64.50"), false);
		reportId = testData.insertReport(sessionId, "DONE");
	}

	@Test
	@DisplayName("리포트 목록에 연습 주제 제목과 상태가 나온다")
	void list() throws Exception {
		mockMvc.perform(get("/api/reports").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result[0].reportId").value(reportId))
				.andExpect(jsonPath("$.result[0].topicTitle").value("케이크 고르기"))
				.andExpect(jsonPath("$.result[0].status").value("DONE"));
	}

	@Test
	@DisplayName("리포트 상세에 세션, 턴, 영상편지 시도가 묶여 나온다")
	void detail() throws Exception {
		mockMvc.perform(get("/api/reports/{id}", reportId).header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.summary").value("기쁨 감정은 잘 읽었어요."))
				.andExpect(jsonPath("$.result.session.npcEmotion").value("HAPPY"))
				.andExpect(jsonPath("$.result.session.closingChoice").value("VIDEO_LETTER"))
				.andExpect(jsonPath("$.result.turns[0].turnRole").value("EMOTION"))
				.andExpect(jsonPath("$.result.turns[0].isCorrect").value(true))
				.andExpect(jsonPath("$.result.turns[1].unknownCount").value(1))
				.andExpect(jsonPath("$.result.attempts[0].detectedEmotion").value("NEUTRAL"))
				.andExpect(jsonPath("$.result.attempts[0].isSuccess").value(false));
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
