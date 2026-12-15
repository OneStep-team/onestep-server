package com.onestep.server.support;

import java.time.LocalDate;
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
						INSERT INTO members (email, password, name, phone, pin, role, agreed_at)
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
						VALUES (:memberId, 2, :title, 'HAPPY', '생일이라 케이크를 사러 왔다', '축하하기', 1, FALSE)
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

	public JdbcClient jdbc() {
		return jdbcClient;
	}
}
