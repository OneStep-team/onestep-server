package com.onestep.server.domain.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.support.IntegrationTest;
import com.onestep.server.support.TestDataHelper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class LoginProfileTest extends IntegrationTest {

	private static final String EMAIL = "login@onestep.com";

	@Test
	@DisplayName("로그인하면 MEMBER 권한 토큰을 받는다")
	void login() throws Exception {
		testData.insertMember(EMAIL);

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content(body(EMAIL, TestDataHelper.PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.accessToken").isString())
				.andExpect(jsonPath("$.result.role").value("MEMBER"));
	}

	@Test
	@DisplayName("이메일이 틀린 경우와 비밀번호가 틀린 경우 같은 401 메시지를 준다")
	void loginFailed() throws Exception {
		testData.insertMember(EMAIL);

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content(body("none@onestep.com", TestDataHelper.PASSWORD)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("LOGIN_FAILED"))
				.andExpect(jsonPath("$.message").value("이메일 또는 비밀번호가 올바르지 않습니다."));
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content(body(EMAIL, "wrong1234")))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("LOGIN_FAILED"))
				.andExpect(jsonPath("$.message").value("이메일 또는 비밀번호가 올바르지 않습니다."));
	}

	@Test
	@DisplayName("비밀번호를 5번 틀리면 1분 동안 맞는 비밀번호로도 로그인할 수 없다")
	void loginLocked() throws Exception {
		Long memberId = testData.insertMember(EMAIL);
		for (int i = 0; i < 4; i++) {
			mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
							.content(body(EMAIL, "wrong1234")))
					.andExpect(status().isUnauthorized());
		}
		for (String password : new String[] {"wrong1234", TestDataHelper.PASSWORD}) {
			mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
							.content(body(EMAIL, password)))
					.andExpect(status().isLocked())
					.andExpect(jsonPath("$.code").value("LOGIN_LOCKED"))
					.andExpect(jsonPath("$.result.lockedUntil").exists());
		}

		testData.jdbc().sql("UPDATE members SET login_locked_until = '2020-01-01 00:00:00' WHERE member_id = :id")
				.param("id", memberId).update();
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content(body(EMAIL, TestDataHelper.PASSWORD)))
				.andExpect(status().isOk());
	}

	@Test
	@DisplayName("탈퇴한 계정은 로그인할 수 없다")
	void withdrawnMember() throws Exception {
		Long memberId = testData.insertMember(EMAIL);
		testData.jdbc().sql("UPDATE members SET deleted_at = NOW() WHERE member_id = :id").param("id", memberId).update();

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content(body(EMAIL, TestDataHelper.PASSWORD)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("LOGIN_FAILED"));
	}

	@Test
	@DisplayName("MEMBER 권한으로 프로필 목록을 받고, 보호자 API는 403이다")
	void profiles() throws Exception {
		Long memberId = testData.insertMember(EMAIL);
		Long childId = testData.insertChild(memberId);
		String token = memberToken(memberId);

		mockMvc.perform(get("/api/profiles").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.guardian.name").value("김보호"))
				.andExpect(jsonPath("$.result.children[0].childId").value(childId))
				.andExpect(jsonPath("$.result.children[0].nickname").value("하늘"));
		mockMvc.perform(get("/api/topics").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isForbidden());
	}

	private static String body(String email, String password) {
		return """
				{ "email": "%s", "password": "%s" }
				""".formatted(email, password);
	}
}
