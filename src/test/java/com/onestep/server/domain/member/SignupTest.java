package com.onestep.server.domain.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.support.TestDataHelper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SignupTest {

	private static final String EMAIL = "signup@onestep.com";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private TestDataHelper testData;

	@Test
	@DisplayName("가입하면 보호자와 아동 프로필이 1행씩 저장되고 비밀번호와 PIN은 해시로 저장된다")
	void signup() throws Exception {
		mockMvc.perform(post("/api/members").contentType(MediaType.APPLICATION_JSON).content(body(EMAIL, "onestep1234")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.code").value("CREATED"))
				.andExpect(jsonPath("$.result.memberId").isNumber());

		Long memberId = testData.jdbc().sql("SELECT member_id FROM members WHERE email = :email")
				.param("email", EMAIL).query(Long.class).single();
		String password = testData.jdbc().sql("SELECT password FROM members WHERE member_id = :id")
				.param("id", memberId).query(String.class).single();
		String pin = testData.jdbc().sql("SELECT pin FROM members WHERE member_id = :id")
				.param("id", memberId).query(String.class).single();
		Integer childCount = testData.jdbc().sql("SELECT COUNT(*) FROM child_profiles WHERE member_id = :id")
				.param("id", memberId).query(Integer.class).single();

		assertThat(password).isNotEqualTo("onestep1234").startsWith("$2");
		assertThat(pin).isNotEqualTo("1234").startsWith("$2");
		assertThat(childCount).isEqualTo(1);
	}

	@Test
	@DisplayName("이미 가입된 이메일이면 409다")
	void duplicateEmail() throws Exception {
		testData.insertMember(EMAIL);

		mockMvc.perform(post("/api/members").contentType(MediaType.APPLICATION_JSON).content(body(EMAIL, "onestep1234")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("DUPLICATE_EMAIL"));
	}

	@Test
	@DisplayName("비밀번호 규칙을 어기면 400이다")
	void invalidPassword() throws Exception {
		mockMvc.perform(post("/api/members").contentType(MediaType.APPLICATION_JSON).content(body(EMAIL, "short")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_INPUT"))
				.andExpect(jsonPath("$.result[0].field").value("password"));
	}

	@Test
	@DisplayName("아동 정보가 없으면 400이다")
	void missingChild() throws Exception {
		String body = """
				{ "email": "%s", "password": "onestep1234", "name": "김보호", "pin": "1234", "agreed": true }
				""".formatted(EMAIL);

		mockMvc.perform(post("/api/members").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.result[0].field").value("child"));
	}

	private static String body(String email, String password) {
		return """
				{
				  "email": "%s",
				  "password": "%s",
				  "name": "김보호",
				  "phone": "010-1234-5678",
				  "region": { "name": "구미시 진평동", "lat": 36.1, "lon": 128.4 },
				  "pin": "1234",
				  "agreed": true,
				  "child": { "nickname": "하늘", "birthDate": "2018-05-03", "commLevel": 2, "interests": "공룡, 기차" }
				}
				""".formatted(email, password);
	}
}
