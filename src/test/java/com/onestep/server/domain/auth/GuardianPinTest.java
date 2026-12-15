package com.onestep.server.domain.auth;

import static org.assertj.core.api.Assertions.assertThat;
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

class GuardianPinTest extends IntegrationTest {

	private static final String WRONG_PIN = "9999";

	private Long memberId;

	@BeforeEach
	void setUp() {
		memberId = testData.insertMember("pin@onestep.com");
	}

	@Test
	@DisplayName("PIN이 맞으면 GUARDIAN 토큰을 받고 실패 횟수가 0으로 돌아간다")
	void success() throws Exception {
		submit(WRONG_PIN);

		submit(TestDataHelper.PIN)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.role").value("GUARDIAN"))
				.andExpect(jsonPath("$.result.accessToken").isString());

		assertThat(failCount()).isZero();
	}

	@Test
	@DisplayName("PIN이 틀리면 401과 남은 횟수를 준다")
	void mismatch() throws Exception {
		submit(WRONG_PIN)
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("PIN_MISMATCH"))
				.andExpect(jsonPath("$.result.remainingCount").value(4));
		submit(WRONG_PIN)
				.andExpect(jsonPath("$.result.remainingCount").value(3));
	}

	@Test
	@DisplayName("5회째 틀리면 423으로 잠기고, 잠긴 동안에는 맞는 PIN도 423이다")
	void lock() throws Exception {
		for (int i = 0; i < 4; i++) {
			submit(WRONG_PIN);
		}

		submit(WRONG_PIN)
				.andExpect(status().isLocked())
				.andExpect(jsonPath("$.code").value("PIN_LOCKED"))
				.andExpect(jsonPath("$.result.lockedUntil").isString());
		submit(TestDataHelper.PIN)
				.andExpect(status().isLocked());
	}

	@Test
	@DisplayName("잠금 시간이 지나면 다시 시도할 수 있다")
	void unlockAfterTime() throws Exception {
		testData.jdbc().sql("UPDATE members SET pin_locked_until = NOW() - INTERVAL 1 MINUTE WHERE member_id = :id")
				.param("id", memberId).update();

		submit(WRONG_PIN)
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.result.remainingCount").value(4));
		submit(TestDataHelper.PIN)
				.andExpect(status().isOk());
	}

	private ResultActions submit(String pin) throws Exception {
		return mockMvc.perform(post("/api/profiles/guardian")
				.header(HttpHeaders.AUTHORIZATION, memberToken(memberId))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"pin\":\"%s\"}".formatted(pin)));
	}

	private Integer failCount() {
		return testData.jdbc().sql("SELECT pin_fail_count FROM members WHERE member_id = :id")
				.param("id", memberId).query(Integer.class).single();
	}
}
