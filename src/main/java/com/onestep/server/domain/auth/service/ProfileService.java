package com.onestep.server.domain.auth.service;

import com.onestep.server.domain.auth.dto.ProfileResponse;
import com.onestep.server.domain.member.mapper.ChildProfileMapper;
import com.onestep.server.domain.member.mapper.MemberMapper;
import com.onestep.server.domain.member.model.Member;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileService {

	private final MemberMapper memberMapper;
	private final ChildProfileMapper childProfileMapper;

	@Transactional(readOnly = true)
	public ProfileResponse getProfiles(Long memberId) {
		Member member = getActiveMember(memberId);
		List<ProfileResponse.Child> children = childProfileMapper.findActiveByMemberId(memberId).stream()
				.map(child -> new ProfileResponse.Child(child.getChildId(), child.getNickname()))
				.toList();
		return new ProfileResponse(new ProfileResponse.Guardian(member.getName()), children);
	}

	private Member getActiveMember(Long memberId) {
		Member member = memberMapper.findActiveById(memberId);
		if (member == null) {
			throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
		}
		return member;
	}
}
