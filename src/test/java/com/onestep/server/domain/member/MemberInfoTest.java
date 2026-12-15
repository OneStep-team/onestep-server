package com.onestep.server.domain.member;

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

class MemberInfoTest extends IntegrationTest {

	private Long memberId;
	private Long childId;

	@BeforeEach
	void setUp() {
		memberId = testData.insertMember("info@onestep.com");
		childId = testData.insertChild(memberId);
	}

	@Test
	@DisplayName("내 정보에 아동 프로필과 나이가 있고 비밀번호와 PIN은 없다")
	void getMe() throws Exception {
		mockMvc.perform(get("/api/members/me").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.email").value("info@onestep.com"))
				.andExpect(jsonPath("$.result.child.childId").value(childId))
				.andExpect(jsonPath("$.result.child.age").isNumber())
				.andExpect(jsonPath("$.result.password").doesNotExist())
				.andExpect(jsonPath("$.result.pin").doesNotExist());
	}

	@Test
	@DisplayName("보호자 정보를 수정하면 바로 반영된다")
	void updateMe() throws Exception {
		String body = """
				{ "name": "이보호", "phone": "010-0000-0000", "region": { "name": "구미시 인동동", "lat": 36.1, "lon": 128.4 } }
				""";

		mockMvc.perform(put("/api/members/me").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.name").value("이보호"))
				.andExpect(jsonPath("$.result.region.name").value("구미시 인동동"));
	}

	@Test
	@DisplayName("아동 프로필을 수정하고, 다른 보호자의 아동은 403이다")
	void updateChild() throws Exception {
		String body = """
				{ "nickname": "바다", "birthDate": "2019-01-01", "commLevel": 3, "interests": "기차" }
				""";
		Long otherMemberId = testData.insertMember("other@onestep.com");

		mockMvc.perform(put("/api/members/me/children/{childId}", childId)
						.header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.nickname").value("바다"))
				.andExpect(jsonPath("$.result.commLevel").value(3));
		mockMvc.perform(put("/api/members/me/children/{childId}", childId)
						.header(HttpHeaders.AUTHORIZATION, guardianToken(otherMemberId))
						.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isForbidden());
	}
}
