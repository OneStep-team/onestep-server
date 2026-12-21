package com.onestep.server.domain.member;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.support.IntegrationTest;
import com.onestep.server.support.TestDataHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class PasswordPinWithdrawTest extends IntegrationTest {

	private static final String EMAIL = "change@onestep.com";
	private static final String NEW_PASSWORD = "newpass5678";

	private Long memberId;

	@BeforeEach
	void setUp() {
		memberId = testData.insertMember(EMAIL);
		testData.insertChild(memberId);
	}

	@Test
	@DisplayName("현재 비밀번호가 틀리면 400 PASSWORD_MISMATCH다")
	void passwordMismatch() throws Exception {
		mockMvc.perform(patch("/api/members/me/password").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"currentPassword\":\"wrong1234\",\"newPassword\":\"%s\"}".formatted(NEW_PASSWORD)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("PASSWORD_MISMATCH"));
	}

	@Test
	@DisplayName("비밀번호를 바꾸면 새 비밀번호로만 로그인된다")
	void changePassword() throws Exception {
		mockMvc.perform(patch("/api/members/me/password").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"currentPassword\":\"%s\",\"newPassword\":\"%s\"}"
								.formatted(TestDataHelper.PASSWORD, NEW_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result").doesNotExist());

		login(NEW_PASSWORD).andExpect(status().isOk());
		login(TestDataHelper.PASSWORD).andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("PIN을 바꾸면 새 PIN으로 보호자 화면에 들어간다")
	void changePin() throws Exception {
		mockMvc.perform(patch("/api/members/me/pin").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"currentPassword\":\"%s\",\"newPin\":\"5678\"}".formatted(TestDataHelper.PASSWORD)))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/profiles/guardian").header(HttpHeaders.AUTHORIZATION, memberToken(memberId))
						.contentType(MediaType.APPLICATION_JSON).content("{\"pin\":\"5678\"}"))
				.andExpect(status().isOk());
	}

	@Test
	@DisplayName("탈퇴하면 로그인할 수 없고 기존 토큰으로 보호자·게임 API를 쓸 수 없다")
	void withdraw() throws Exception {
		String oldToken = guardianToken(memberId);
		mockMvc.perform(delete("/api/members/me").header(HttpHeaders.AUTHORIZATION, oldToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"password\":\"%s\"}".formatted(TestDataHelper.PASSWORD)))
				.andExpect(status().isOk());

		login(TestDataHelper.PASSWORD).andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/topics").header(HttpHeaders.AUTHORIZATION, oldToken))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/reports").header(HttpHeaders.AUTHORIZATION, oldToken))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/alerts").header(HttpHeaders.AUTHORIZATION, oldToken))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/game/weather").header(HttpHeaders.AUTHORIZATION, oldToken))
				.andExpect(status().isUnauthorized());
	}

	private ResultActions login(String password) throws Exception {
		return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(EMAIL, password)));
	}
}
