package com.onestep.server.global.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

@Component
public class JwtProvider {

	private static final String MODE_CLAIM = "mode";

	private final SecretKey key;
	private final Duration validity;
	private final Clock clock;

	public JwtProvider(JwtProperties jwtProperties, Clock clock) {
		this.key = Keys.hmacShaKeyFor(jwtProperties.secret().getBytes(StandardCharsets.UTF_8));
		this.validity = jwtProperties.accessTokenValidity();
		this.clock = clock;
	}

	public String createToken(Long memberId, TokenMode mode) {
		Instant now = clock.instant();
		return Jwts.builder()
				.subject(String.valueOf(memberId))
				.claim(MODE_CLAIM, mode.name())
				.issuedAt(Date.from(now))
				.expiration(Date.from(now.plus(validity)))
				.signWith(key)
				.compact();
	}

	public AuthMember parse(String token) {
		Claims claims = Jwts.parser()
				.verifyWith(key)
				.build()
				.parseSignedClaims(token)
				.getPayload();
		return new AuthMember(
				Long.valueOf(claims.getSubject()),
				TokenMode.valueOf(claims.get(MODE_CLAIM, String.class)));
	}
}
