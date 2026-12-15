package com.onestep.server.domain.alert;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class AlertTest extends IntegrationTest {

	private Long memberId;
	private Long uncheckedId;

	@BeforeEach
	void setUp() {
		memberId = testData.insertMember("alert@onestep.com");
		Long sessionId = testData.insertSession(testData.insertChild(memberId), 1L);
		uncheckedId = testData.insertAlert(sessionId, false);
		testData.insertAlert(sessionId, true);
	}

	@Test
	@DisplayName("확인 여부 필터에 따라 개수가 다르고, 안 읽은 수가 함께 나온다")
	void list() throws Exception {
		mockMvc.perform(get("/api/alerts").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.uncheckedCount").value(1))
				.andExpect(jsonPath("$.result.alerts.length()").value(2));
		mockMvc.perform(get("/api/alerts").param("checked", "false").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(jsonPath("$.result.alerts.length()").value(1))
				.andExpect(jsonPath("$.result.alerts[0].isChecked").value(false));
	}

	@Test
	@DisplayName("확인 처리하면 안 읽은 수가 줄어든다")
	void check() throws Exception {
		mockMvc.perform(patch("/api/alerts/{id}/check", uncheckedId).header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/alerts").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(jsonPath("$.result.uncheckedCount").value(0));
	}

	@Test
	@DisplayName("남의 알림은 403, 없는 알림은 404다")
	void forbiddenAndNotFound() throws Exception {
		Long otherMemberId = testData.insertMember("other-alert@onestep.com");

		mockMvc.perform(patch("/api/alerts/{id}/check", uncheckedId).header(HttpHeaders.AUTHORIZATION, guardianToken(otherMemberId)))
				.andExpect(status().isForbidden());
		mockMvc.perform(patch("/api/alerts/{id}/check", 999_999L).header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isNotFound());
	}
}
