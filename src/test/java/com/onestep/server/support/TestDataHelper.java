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

	public JdbcClient jdbc() {
		return jdbcClient;
	}
}
