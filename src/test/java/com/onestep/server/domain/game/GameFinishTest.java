package com.onestep.server.domain.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class GameFinishTest extends IntegrationTest {

	@MockitoBean
	private AiClient aiClient;

	private Long memberId;
	private Long childId;

	@BeforeEach
	void setUp() {
		memberId = testData.insertMember("finish@onestep.com");
		childId = testData.insertChild(memberId);
	}

	@Test
	@DisplayName("영상편지를 마치면 세션이 끝나고 리포트가 생성 중 상태로 만들어진다")
	void finish() throws Exception {
		Long sessionId = insertSession("CALL");

		mockMvc.perform(post("/api/game/sessions/{id}/finish", sessionId)
						.header(HttpHeaders.AUTHORIZATION, memberToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.status").value("DONE"));

		assertThat(testData.jdbc().sql("SELECT status FROM learning_sessions WHERE session_id = :id")
				.param("id", sessionId).query(String.class).single()).isEqualTo("DONE");
		assertThat(testData.jdbc().sql("SELECT status FROM guardian_reports WHERE session_id = :id")
				.param("id", sessionId).query(String.class).single()).isEqualTo("GENERATING");
	}

	@Test
	@DisplayName("이미 끝난 세션은 다시 끝낼 수 없다")
	void alreadyDone() throws Exception {
		Long sessionId = insertSession("DONE");

		mockMvc.perform(post("/api/game/sessions/{id}/finish", sessionId)
						.header(HttpHeaders.AUTHORIZATION, memberToken(memberId)))
				.andExpect(status().isConflict());
	}

	private Long insertSession(String status) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		testData.jdbc().sql("INSERT INTO learning_sessions (child_id, topic_id, status) VALUES (:childId, 6, :status)")
				.param("childId", childId)
				.param("status", status)
				.update(keyHolder);
		return keyHolder.getKey().longValue();
	}
}
