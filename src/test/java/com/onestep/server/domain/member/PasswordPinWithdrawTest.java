package com.onestep.server.domain.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.support.IntegrationTest;
import com.onestep.server.support.TestDataHelper;
import java.nio.charset.StandardCharsets;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.web.servlet.ResultActions;

class PasswordPinWithdrawTest extends IntegrationTest {

	@Autowired
	private DataSource dataSource;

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

	@Test
	@DisplayName("탈퇴하면 그 회원의 기록만 모두 지워지고 같은 이메일로 다시 가입할 수 있다")
	void withdrawErasesData() throws Exception {
		Long otherId = testData.insertMember("stay@onestep.com");
		Long otherSession = testData.insertSession(testData.insertChild(otherId), 6L, "DONE");
		Long childId = childId();
		Long sessionId = insertRecords(childId);

		mockMvc.perform(delete("/api/members/me").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"password\":\"%s\"}".formatted(TestDataHelper.PASSWORD)))
				.andExpect(status().isOk());

		assertErased(childId, sessionId);
		assertThat(count("learning_sessions", "session_id", otherSession)).isEqualTo(1);
		assertThat(testData.insertMember(EMAIL)).isNotNull();
	}

	@Test
	@DisplayName("V15: 예전에 숨기기만 한 탈퇴 회원의 정보를 지우고 다른 회원은 그대로 둔다")
	void eraseWithdrawnMembers() {
		Long otherId = testData.insertMember("stay@onestep.com");
		Long otherSession = testData.insertSession(testData.insertChild(otherId), 6L, "DONE");
		Long childId = childId();
		Long sessionId = insertRecords(childId);
		testData.jdbc().sql("UPDATE members SET deleted_at = NOW() WHERE member_id = :id").param("id", memberId).update();
		testData.jdbc().sql("UPDATE child_profiles SET deleted_at = NOW() WHERE member_id = :id").param("id", memberId).update();

		ScriptUtils.executeSqlScript(DataSourceUtils.getConnection(dataSource), new EncodedResource(
				new ClassPathResource("db/migration/V15__erase_withdrawn_members.sql"), StandardCharsets.UTF_8));

		assertErased(childId, sessionId);
		assertThat(count("members", "member_id", otherId)).isEqualTo(1);
		assertThat(count("learning_sessions", "session_id", otherSession)).isEqualTo(1);
	}

	private Long childId() {
		return testData.jdbc().sql("SELECT child_id FROM child_profiles WHERE member_id = :id")
				.param("id", memberId).query(Long.class).single();
	}

	private Long insertRecords(Long childId) {
		Long topicId = testData.insertTopic(memberId, "우리 아이 주제");
		Long sessionId = testData.insertSession(childId, topicId, "DONE");
		testData.insertReport(sessionId, "DONE");
		testData.insertAlert(sessionId, false);
		testData.jdbc().sql("INSERT INTO chat_turns (session_id, turn_no, turn_role, npc_line, choices) VALUES (:id, 1, 'EMOTION', '하늘아', '[]')")
				.param("id", sessionId).update();
		testData.jdbc().sql("INSERT INTO chat_answers (turn_id, attempt_no, answer_text) SELECT turn_id, 1, '답' FROM chat_turns WHERE session_id = :id")
				.param("id", sessionId).update();
		testData.jdbc().sql("INSERT INTO video_letter_attempts (session_id, attempt_no, target_emotion, speech_text, is_success) VALUES (:id, 1, 'HAPPY', '말', FALSE)")
				.param("id", sessionId).update();
		testData.jdbc().sql("INSERT INTO child_learning_profiles (child_id) VALUES (:id)").param("id", childId).update();
		testData.jdbc().sql("INSERT INTO guardian_overall_reviews (child_id, period_key) VALUES (:id, '1W')").param("id", childId).update();
		return sessionId;
	}

	private void assertErased(Long childId, Long sessionId) {
		for (String table : new String[] {"chat_turns", "video_letter_attempts", "guardian_reports", "guardian_alerts", "learning_sessions"}) {
			assertThat(count(table, "session_id", sessionId)).as(table).isZero();
		}
		for (String table : new String[] {"child_learning_profiles", "guardian_overall_reviews", "child_profiles"}) {
			assertThat(count(table, "child_id", childId)).as(table).isZero();
		}
		assertThat(count("practice_topics", "member_id", memberId)).isZero();
		assertThat(count("members", "member_id", memberId)).isZero();
	}

	private int count(String table, String column, Long id) {
		return testData.jdbc().sql("SELECT COUNT(*) FROM " + table + " WHERE " + column + " = :id")
				.param("id", id).query(Integer.class).single();
	}

	private ResultActions login(String password) throws Exception {
		return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(EMAIL, password)));
	}
}
