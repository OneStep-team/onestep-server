package com.onestep.server.global.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JwtProviderTest {

	private static final String SECRET = "test-jwt-secret-key-for-onestep-unit-test-0123456789";
	private static final String OTHER_SECRET = "other-jwt-secret-key-for-onestep-unit-test-0123456789";

	private final JwtProvider jwtProvider = provider(SECRET, Clock.systemUTC());

	@Test
	@DisplayName("발급한 토큰을 파싱하면 회원 ID와 모드가 나온다")
	void createAndParse() {
		String token = jwtProvider.createToken(1L, TokenMode.GUARDIAN);

		AuthMember authMember = jwtProvider.parse(token);

		assertThat(authMember.memberId()).isEqualTo(1L);
		assertThat(authMember.mode()).isEqualTo(TokenMode.GUARDIAN);
	}

	@Test
	@DisplayName("만료된 토큰은 거부한다")
	void expired() {
		Clock past = Clock.fixed(Instant.now().minus(Duration.ofDays(1)), ZoneOffset.UTC);
		String token = provider(SECRET, past).createToken(1L, TokenMode.LOGIN);

		assertThatThrownBy(() -> jwtProvider.parse(token)).isInstanceOf(ExpiredJwtException.class);
	}

	@Test
	@DisplayName("다른 키로 서명한 토큰은 거부한다")
	void forged() {
		String token = provider(OTHER_SECRET, Clock.systemUTC()).createToken(1L, TokenMode.GUARDIAN);

		assertThatThrownBy(() -> jwtProvider.parse(token)).isInstanceOf(JwtException.class);
	}

	private static JwtProvider provider(String secret, Clock clock) {
		return new JwtProvider(new JwtProperties(secret, Duration.ofHours(1)), clock);
	}
}
