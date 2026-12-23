package com.onestep.server.domain.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.domain.game.service.StaleCallFinisher;
import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.support.IntegrationTest;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class GameFinishTest extends IntegrationTest {

	@MockitoBean
	private AiClient aiClient;

	@Autowired
	private StaleCallFinisher staleCallFinisher;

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
		Long sessionId = testData.insertSession(childId, 6L, "CALL");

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
	@DisplayName("이미 끝난 세션을 다시 끝내면 그대로 성공하고 리포트를 또 만들지 않는다")
	void alreadyDone() throws Exception {
		Long sessionId = testData.insertSession(childId, 6L, "DONE");

		mockMvc.perform(post("/api/game/sessions/{id}/finish", sessionId)
						.header(HttpHeaders.AUTHORIZATION, memberToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.status").value("DONE"));

		assertThat(testData.jdbc().sql("SELECT COUNT(*) FROM guardian_reports WHERE session_id = :id")
				.param("id", sessionId).query(Integer.class).single()).isZero();
	}

	@Test
	@DisplayName("하루 넘게 멈춘 영상편지만 자동으로 끝내고, 끝난 시각은 마지막 활동 시각으로 남긴다")
	void finishStaleCalls() {
		Long staleCall = insertCall("CALL", 30, 29);
		Long staleReady = insertCall("READY", 30, null);
		Long returned = insertCall("CALL", 30, 1);
		Long tooOld = insertCall("CALL", 24 * 8, 24 * 8);
		Long chat = insertCall("CHAT", 30, null);

		staleCallFinisher.finishStaleCalls();

		assertThat(List.of(sessionStatus(staleCall), sessionStatus(staleReady), sessionStatus(returned),
				sessionStatus(tooOld), sessionStatus(chat))).containsExactly("DONE", "DONE", "CALL", "CALL", "CHAT");
		assertThat(testData.jdbc().sql("SELECT status FROM guardian_reports WHERE session_id = :id")
				.param("id", staleCall).query(String.class).single()).isEqualTo("GENERATING");
		assertThat(testData.jdbc().sql("SELECT TIMESTAMPDIFF(MINUTE, started_at, ended_at) FROM learning_sessions WHERE session_id = :id")
				.param("id", staleCall).query(Integer.class).single()).isBetween(59, 61);
	}

	private Long insertCall(String status, int startedHoursAgo, Integer attemptHoursAgo) {
		Long sessionId = testData.insertSession(childId, 6L, status);
		testData.jdbc().sql("UPDATE learning_sessions SET started_at = NOW() - INTERVAL :hours HOUR WHERE session_id = :id")
				.param("hours", startedHoursAgo).param("id", sessionId).update();
		if (attemptHoursAgo != null) {
			testData.jdbc().sql("""
							INSERT INTO video_letter_attempts (session_id, attempt_no, target_emotion, is_success, created_at)
							VALUES (:id, 1, 'HAPPY', FALSE, NOW() - INTERVAL :hours HOUR)
							""")
					.param("id", sessionId).param("hours", attemptHoursAgo).update();
		}
		return sessionId;
	}

	private String sessionStatus(Long sessionId) {
		return testData.jdbc().sql("SELECT status FROM learning_sessions WHERE session_id = :id")
				.param("id", sessionId).query(String.class).single();
	}
}
