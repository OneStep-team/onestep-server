package com.onestep.server.domain.auth.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import com.onestep.server.domain.auth.dto.LoginRequest;
import com.onestep.server.domain.auth.dto.TokenResponse;
import com.onestep.server.domain.auth.dto.PinLockedResult;
import com.onestep.server.domain.auth.error.AuthErrorCode;
import com.onestep.server.domain.member.mapper.MemberMapper;
import com.onestep.server.domain.member.model.Member;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.security.JwtProvider;
import com.onestep.server.global.security.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

	private static final int MAX_LOGIN_FAIL_COUNT = 5;
	private static final Duration LOGIN_LOCK_DURATION = Duration.ofMinutes(1);

	private final MemberMapper memberMapper;
	private final PasswordEncoder passwordEncoder;
	private final JwtProvider jwtProvider;
	private final Clock clock;

	@Transactional(noRollbackFor = BusinessException.class)
	public TokenResponse login(LoginRequest request) {
		Member member = memberMapper.findActiveByEmailForUpdate(request.email());
		if (member == null) {
			throw new BusinessException(AuthErrorCode.LOGIN_FAILED);
		}
		LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
		LocalDateTime lockedUntil = member.getLoginLockedUntil();
		if (lockedUntil != null && now.isBefore(lockedUntil)) {
			throw new BusinessException(AuthErrorCode.LOGIN_LOCKED, new PinLockedResult(lockedUntil));
		}
		if (!passwordEncoder.matches(request.password(), member.getPassword())) {
			int failCount = (lockedUntil == null ? member.getLoginFailCount() : 0) + 1;
			if (failCount >= MAX_LOGIN_FAIL_COUNT) {
				LocalDateTime newLockedUntil = now.plus(LOGIN_LOCK_DURATION);
				memberMapper.updateLoginStatus(member.getMemberId(), 0, newLockedUntil);
				throw new BusinessException(AuthErrorCode.LOGIN_LOCKED, new PinLockedResult(newLockedUntil));
			}
			memberMapper.updateLoginStatus(member.getMemberId(), failCount, null);
			throw new BusinessException(AuthErrorCode.LOGIN_FAILED);
		}
		if (member.getLoginFailCount() > 0 || lockedUntil != null) {
			memberMapper.updateLoginStatus(member.getMemberId(), 0, null);
		}
		return new TokenResponse(jwtProvider.createToken(member.getMemberId(), Role.MEMBER), Role.MEMBER);
	}
}
