package com.onestep.server.support;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class TestDataHelper {

	public static final String PASSWORD = "onestep1234";
	public static final String PIN = "1234";

	private final JdbcClient jdbcClient;
	private final PasswordEncoder passwordEncoder;

	public TestDataHelper(JdbcClient jdbcClient, PasswordEncoder passwordEncoder) {
		this.jdbcClient = jdbcClient;
		this.passwordEncoder = passwordEncoder;
	}

	public Long insertMember(String email) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		jdbcClient.sql("""
						INSERT INTO members (email, password, name, phone, pin, account_type, agreed_at)
						VALUES (:email, :password, '김보호', '010-1234-5678', :pin, 'GUARDIAN', NOW())
						""")
				.param("email", email)
				.param("password", passwordEncoder.encode(PASSWORD))
				.param("pin", passwordEncoder.encode(PIN))
				.update(keyHolder);
		return keyHolder.getKey().longValue();
	}

	public Long insertChild(Long memberId) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		jdbcClient.sql("""
						INSERT INTO child_profiles (member_id, nickname, birth_date, comm_level, interests)
						VALUES (:memberId, '하늘', :birthDate, 2, '공룡')
						""")
				.param("memberId", memberId)
				.param("birthDate", LocalDate.of(2018, 5, 3))
				.update(keyHolder);
		return keyHolder.getKey().longValue();
	}

	public Long insertTopic(Long memberId, String title) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		jdbcClient.sql("""
						INSERT INTO practice_topics (member_id, place_id, title, npc_emotion, situation, target_skill, difficulty, is_default)
						VALUES (:memberId, 2, :title, 'HAPPY', '생일이라 케이크를 사러 왔다', '감정 공감', 1, FALSE)
						""")
				.param("memberId", memberId)
				.param("title", title)
				.update(keyHolder);
		return keyHolder.getKey().longValue();
	}

	public void deleteTopic(Long topicId) {
		jdbcClient.sql("UPDATE practice_topics SET deleted_at = NOW() WHERE topic_id = :id").param("id", topicId).update();
	}

	public Long insertSession(Long childId, Long topicId) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		jdbcClient.sql("""
						INSERT INTO learning_sessions (child_id, topic_id, status, closing_choice, started_at, ended_at)
						VALUES (:childId, :topicId, 'DONE', 'VIDEO_LETTER', NOW(), NOW())
						""")
				.param("childId", childId)
				.param("topicId", topicId)
				.update(keyHolder);
		return keyHolder.getKey().longValue();
	}

	public Long insertReport(Long sessionId, String status) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		jdbcClient.sql("""
						INSERT INTO guardian_reports (session_id, status, summary, home_mission, detail, metrics)
						VALUES (:sessionId, :status, '기쁨 감정은 잘 읽었어요.', '가족의 표정을 보고 기분을 맞혀 보세요.',
						        '{"sessionOverview": "생일 케이크 세션"}', '{"overallFirstTryAccuracy": 66.7}')
						""")
				.param("sessionId", sessionId)
				.param("status", status)
				.update(keyHolder);
		return keyHolder.getKey().longValue();
	}

	public void insertReportAt(Long sessionId, LocalDateTime createdAt) {
		jdbcClient.sql("""
						INSERT INTO guardian_reports (session_id, status, summary, created_at)
						VALUES (:sessionId, 'DONE', '요약', :createdAt)
						""")
				.param("sessionId", sessionId)
				.param("createdAt", createdAt)
				.update();
	}

	public Long insertAlert(Long sessionId, boolean checked) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		jdbcClient.sql("""
						INSERT INTO guardian_alerts (session_id, source, category, is_checked)
						VALUES (:sessionId, 'VIDEO_LETTER', 'ANXIETY', :checked)
						""")
				.param("sessionId", sessionId)
				.param("checked", checked)
				.update(keyHolder);
		return keyHolder.getKey().longValue();
	}

	public JdbcClient jdbc() {
		return jdbcClient;
	}
}
