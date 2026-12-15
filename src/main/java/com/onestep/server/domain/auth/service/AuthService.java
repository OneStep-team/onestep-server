package com.onestep.server.domain.auth.service;

import com.onestep.server.domain.auth.dto.LoginRequest;
import com.onestep.server.domain.auth.dto.TokenResponse;
import com.onestep.server.domain.auth.error.AuthErrorCode;
import com.onestep.server.domain.member.mapper.MemberMapper;
import com.onestep.server.domain.member.model.Member;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.security.JwtProvider;
import com.onestep.server.global.security.TokenMode;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

	private final MemberMapper memberMapper;
	private final PasswordEncoder passwordEncoder;
	private final JwtProvider jwtProvider;

	@Transactional(readOnly = true)
	public TokenResponse login(LoginRequest request) {
		Member member = memberMapper.findActiveByEmail(request.email());
		if (member == null || !passwordEncoder.matches(request.password(), member.getPassword())) {
			throw new BusinessException(AuthErrorCode.LOGIN_FAILED);
		}
		return new TokenResponse(jwtProvider.createToken(member.getMemberId(), TokenMode.LOGIN), TokenMode.LOGIN);
	}
}
