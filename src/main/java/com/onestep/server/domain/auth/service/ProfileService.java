package com.onestep.server.domain.auth.service;

import com.onestep.server.domain.auth.dto.PinLockedResult;
import com.onestep.server.domain.auth.dto.PinMismatchResult;
import com.onestep.server.domain.auth.dto.ProfileResponse;
import com.onestep.server.domain.auth.dto.TokenResponse;
import com.onestep.server.domain.auth.error.AuthErrorCode;
import com.onestep.server.domain.member.mapper.ChildProfileMapper;
import com.onestep.server.domain.member.mapper.MemberMapper;
import com.onestep.server.domain.member.model.Member;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import com.onestep.server.global.security.JwtProvider;
import com.onestep.server.global.security.Role;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileService {

	private static final int MAX_PIN_FAIL_COUNT = 5;
	private static final Duration PIN_LOCK_DURATION = Duration.ofMinutes(1);

	private final MemberMapper memberMapper;
	private final ChildProfileMapper childProfileMapper;
	private final PasswordEncoder passwordEncoder;
	private final JwtProvider jwtProvider;
	private final Clock clock;

	@Transactional(readOnly = true)
	public ProfileResponse getProfiles(Long memberId) {
		Member member = getActiveMember(memberId);
		List<ProfileResponse.Child> children = childProfileMapper.findActiveByMemberId(memberId).stream()
				.map(child -> new ProfileResponse.Child(child.getChildId(), child.getNickname()))
				.toList();
		return new ProfileResponse(new ProfileResponse.Guardian(member.getName()), children);
	}

	@Transactional(noRollbackFor = BusinessException.class)
	public TokenResponse selectGuardian(Long memberId, String pin) {
		Member member = memberMapper.findActiveByIdForUpdate(memberId);
		if (member == null) {
			throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
		}
		LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
		LocalDateTime lockedUntil = member.getPinLockedUntil();

		if (lockedUntil != null && now.isBefore(lockedUntil)) {
			throw new BusinessException(AuthErrorCode.PIN_LOCKED, new PinLockedResult(lockedUntil));
		}

		if (passwordEncoder.matches(pin, member.getPin())) {
			memberMapper.updatePinStatus(memberId, 0, null);
			return new TokenResponse(jwtProvider.createToken(memberId, Role.GUARDIAN), Role.GUARDIAN);
		}

		int failCount = (lockedUntil == null ? member.getPinFailCount() : 0) + 1;
		if (failCount >= MAX_PIN_FAIL_COUNT) {
			LocalDateTime newLockedUntil = now.plus(PIN_LOCK_DURATION);
			memberMapper.updatePinStatus(memberId, 0, newLockedUntil);
			throw new BusinessException(AuthErrorCode.PIN_LOCKED, new PinLockedResult(newLockedUntil));
		}
		memberMapper.updatePinStatus(memberId, failCount, null);
		throw new BusinessException(AuthErrorCode.PIN_MISMATCH, new PinMismatchResult(MAX_PIN_FAIL_COUNT - failCount));
	}

	private Member getActiveMember(Long memberId) {
		Member member = memberMapper.findActiveById(memberId);
		if (member == null) {
			throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
		}
		return member;
	}
}
