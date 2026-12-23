package com.onestep.server.domain.member.service;

import com.onestep.server.domain.member.dto.ChildRequest;
import com.onestep.server.domain.member.dto.ChildResponse;
import com.onestep.server.domain.member.dto.MemberResponse;
import com.onestep.server.domain.member.dto.MemberUpdateRequest;
import com.onestep.server.domain.member.dto.PasswordChangeRequest;
import com.onestep.server.domain.member.dto.PinChangeRequest;
import com.onestep.server.domain.member.dto.RegionResponse;
import com.onestep.server.domain.member.dto.RegionRequest;
import com.onestep.server.domain.member.dto.SignupRequest;
import com.onestep.server.domain.member.dto.SignupResponse;
import com.onestep.server.domain.member.error.MemberErrorCode;
import com.onestep.server.domain.member.mapper.ChildProfileMapper;
import com.onestep.server.domain.member.mapper.MemberMapper;
import com.onestep.server.domain.member.model.ChildProfile;
import com.onestep.server.domain.member.model.Member;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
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

	@Transactional(readOnly = true)
	public MemberResponse getMe(Long memberId) {
		Member member = getActiveMember(memberId);
		List<ChildProfile> children = childProfileMapper.findActiveByMemberId(memberId);
		ChildResponse child = children.isEmpty() ? null : ChildResponse.of(children.getFirst(), today());
		return new MemberResponse(
				member.getEmail(),
				member.getName(),
				member.getPhone(),
				RegionResponse.from(member),
				member.getCreatedAt(),
				child);
	}

	@Transactional
	public MemberResponse updateMe(Long memberId, MemberUpdateRequest request) {
		getActiveMember(memberId);
		RegionRequest region = request.region();
		memberMapper.updateInfo(Member.builder()
				.memberId(memberId)
				.name(request.name())
				.phone(request.phone())
				.regionName(region == null ? null : region.name())
				.regionLat(region == null ? null : region.lat())
				.regionLon(region == null ? null : region.lon())
				.build());
		return getMe(memberId);
	}

	@Transactional
	public ChildResponse updateChild(Long memberId, Long childId, ChildRequest request) {
		ChildProfile child = childProfileMapper.findActiveById(childId);
		if (child == null) {
			throw new BusinessException(CommonErrorCode.NOT_FOUND);
		}
		if (!child.getMemberId().equals(memberId)) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
		ChildProfile updated = ChildProfile.builder()
				.childId(childId)
				.memberId(memberId)
				.nickname(request.nickname())
				.birthDate(request.birthDate())
				.commLevel(request.commLevel())
				.interests(request.interests())
				.build();
		childProfileMapper.update(updated);
		return ChildResponse.of(updated, today());
	}

	@Transactional
	public void changePassword(Long memberId, PasswordChangeRequest request) {
		verifyPassword(getActiveMember(memberId), request.currentPassword());
		memberMapper.updatePassword(memberId, passwordEncoder.encode(request.newPassword()));
	}

	@Transactional
	public void changePin(Long memberId, PinChangeRequest request) {
		verifyPassword(getActiveMember(memberId), request.currentPassword());
		memberMapper.updatePin(memberId, passwordEncoder.encode(request.newPin()));
	}

	/** 보호자와 아이의 정보를 모두 지운다. 되돌릴 수 없다. 외래 키 때문에 자식 표부터 지운다. */
	@Transactional
	public void withdraw(Long memberId, String password) {
		verifyPassword(getActiveMember(memberId), password);
		memberMapper.deleteAlerts(memberId);
		memberMapper.deleteReports(memberId);
		memberMapper.deleteAttempts(memberId);
		memberMapper.deleteAnswers(memberId);
		memberMapper.deleteTurns(memberId);
		memberMapper.deleteSessions(memberId);
		memberMapper.deleteLearningProfiles(memberId);
		memberMapper.deleteOverallReviews(memberId);
		memberMapper.deleteChildren(memberId);
		memberMapper.deleteTopics(memberId);
		memberMapper.deleteMember(memberId);
	}

	private void verifyPassword(Member member, String password) {
		if (!passwordEncoder.matches(password, member.getPassword())) {
			throw new BusinessException(MemberErrorCode.PASSWORD_MISMATCH);
		}
	}

	private Member getActiveMember(Long memberId) {
		Member member = memberMapper.findActiveById(memberId);
		if (member == null) {
			throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
		}
		return member;
	}

	private LocalDate today() {
		return LocalDate.now(clock);
	}
}
