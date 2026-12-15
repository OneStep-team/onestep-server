package com.onestep.server.domain.member.service;

import com.onestep.server.domain.member.dto.ChildRequest;
import com.onestep.server.domain.member.dto.RegionRequest;
import com.onestep.server.domain.member.dto.SignupRequest;
import com.onestep.server.domain.member.dto.SignupResponse;
import com.onestep.server.domain.member.error.MemberErrorCode;
import com.onestep.server.domain.member.mapper.ChildProfileMapper;
import com.onestep.server.domain.member.mapper.MemberMapper;
import com.onestep.server.domain.member.model.ChildProfile;
import com.onestep.server.domain.member.model.Member;
import com.onestep.server.global.error.BusinessException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MemberService {

	private final MemberMapper memberMapper;
	private final ChildProfileMapper childProfileMapper;
	private final PasswordEncoder passwordEncoder;
	private final Clock clock;

	@Transactional
	public SignupResponse signup(SignupRequest request) {
		if (memberMapper.existsByEmail(request.email())) {
			throw new BusinessException(MemberErrorCode.DUPLICATE_EMAIL);
		}

		RegionRequest region = request.region();
		Member member = Member.builder()
				.email(request.email())
				.password(passwordEncoder.encode(request.password()))
				.name(request.name())
				.phone(request.phone())
				.pin(passwordEncoder.encode(request.pin()))
				.regionName(region == null ? null : region.name())
				.regionLat(region == null ? null : region.lat())
				.regionLon(region == null ? null : region.lon())
				.agreedAt(LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS))
				.build();
		memberMapper.insert(member);

		ChildRequest child = request.child();
		childProfileMapper.insert(ChildProfile.builder()
				.memberId(member.getMemberId())
				.nickname(child.nickname())
				.birthDate(child.birthDate())
				.commLevel(child.commLevel())
				.interests(child.interests())
				.build());

		return new SignupResponse(member.getMemberId());
	}
}
