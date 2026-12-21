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
	@DisplayName("리포트 목록에 연습 주제 제목, 장소, 목표 기술과 상태가 나온다")
	void list() throws Exception {
		mockMvc.perform(get("/api/reports").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result[0].reportId").value(reportId))
				.andExpect(jsonPath("$.result[0].topicTitle").value("그네를 높이 탄 날"))
				.andExpect(jsonPath("$.result[0].placeName").value("놀이터"))
				.andExpect(jsonPath("$.result[0].placeCode").value("PLAYGROUND"))
				.andExpect(jsonPath("$.result[0].targetSkill").exists())
				.andExpect(jsonPath("$.result[0].status").value("DONE"));
	}

	@Test
	@DisplayName("리포트 상세에 AI가 정리한 summary, 분석과 연습 주제·장소·목표 기술이 나온다")
	void detail() throws Exception {
		mockMvc.perform(get("/api/reports/{id}", reportId).header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.reportId").value(reportId))
				.andExpect(jsonPath("$.result.status").value("DONE"))
				.andExpect(jsonPath("$.result.summary").value("기쁨 감정은 잘 읽었어요."))
				.andExpect(jsonPath("$.result.homeMission").value("가족의 표정을 보고 기분을 맞혀 보세요."))
				.andExpect(jsonPath("$.result.detail.sessionOverview").value("생일 케이크 세션"))
				.andExpect(jsonPath("$.result.topicTitle").value("그네를 높이 탄 날"))
				.andExpect(jsonPath("$.result.placeName").value("놀이터"))
				.andExpect(jsonPath("$.result.placeCode").value("PLAYGROUND"))
				.andExpect(jsonPath("$.result.targetSkill").exists())
				.andExpect(jsonPath("$.result.startedAt").exists())
				.andExpect(jsonPath("$.result.turns").doesNotExist())
				.andExpect(jsonPath("$.result.attempts").doesNotExist());
	}

	@Test
	@DisplayName("AI가 새로 만든 주제의 리포트에도 장소와 목표 기술이 포함된다")
	void aiGeneratedTopicReportIncludesPlaceAndSkill() throws Exception {
		Long childId = testData.jdbc().sql("SELECT child_id FROM child_profiles WHERE member_id = :id")
				.param("id", memberId).query(Long.class).single();
		testData.jdbc().sql("""
						INSERT INTO learning_sessions (child_id, place_id, topic_id, topic_title, npc_emotion, target_skill, status)
						VALUES (:childId, 2, NULL, 'AI 새 주제', 'SAD', '위로하기', 'DONE')
						""")
				.param("childId", childId).update();
		Long aiSessionId = testData.jdbc().sql("SELECT session_id FROM learning_sessions WHERE topic_title = 'AI 새 주제'")
				.query(Long.class).single();
		Long aiReportId = testData.insertReport(aiSessionId, "DONE");

		mockMvc.perform(get("/api/reports").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result[?(@.reportId == %d)].placeName".formatted(aiReportId)).value("빵집"))
				.andExpect(jsonPath("$.result[?(@.reportId == %d)].placeCode".formatted(aiReportId)).value("BAKERY"))
				.andExpect(jsonPath("$.result[?(@.reportId == %d)].targetSkill".formatted(aiReportId)).value("위로하기"));
		mockMvc.perform(get("/api/reports/{id}", aiReportId).header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.placeName").value("빵집"))
				.andExpect(jsonPath("$.result.placeCode").value("BAKERY"))
				.andExpect(jsonPath("$.result.targetSkill").value("위로하기"));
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
