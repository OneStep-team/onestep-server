package com.onestep.server.global.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityAccessTest {

	private static final String PROFILE_URL = "/api/profiles/none";
	private static final String GUARDIAN_URL = "/api/none";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtProvider jwtProvider;

	@Test
	@DisplayName("토큰이 없으면 401이다")
	void noToken() throws Exception {
		mockMvc.perform(get(PROFILE_URL))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
		mockMvc.perform(get(GUARDIAN_URL))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("위조된 토큰은 401이다")
	void invalidToken() throws Exception {
		mockMvc.perform(get(PROFILE_URL).header(HttpHeaders.AUTHORIZATION, "Bearer invalid.token.value"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("LOGIN 토큰은 프로필 URL만 통과하고 보호자 URL은 403이다")
	void loginToken() throws Exception {
		String token = bearer(TokenMode.LOGIN);

		mockMvc.perform(get(PROFILE_URL).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNotFound());
		mockMvc.perform(get(GUARDIAN_URL).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}

	@Test
	@DisplayName("GUARDIAN 토큰은 프로필 URL과 보호자 URL을 모두 통과한다")
	void guardianToken() throws Exception {
		String token = bearer(TokenMode.GUARDIAN);

		mockMvc.perform(get(PROFILE_URL).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNotFound());
		mockMvc.perform(get(GUARDIAN_URL).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNotFound());
	}

	@Test
	@DisplayName("인증이 필요 없는 URL은 토큰 없이 통과한다")
	void permitAll() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk());
	}

	private String bearer(TokenMode mode) {
		return "Bearer " + jwtProvider.createToken(999L, mode);
	}
}
