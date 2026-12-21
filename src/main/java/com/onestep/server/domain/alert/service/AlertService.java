package com.onestep.server.domain.alert.service;

import com.onestep.server.domain.alert.dto.AlertListResponse;
import com.onestep.server.domain.alert.mapper.AlertMapper;
import com.onestep.server.domain.member.mapper.MemberMapper;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AlertService {

	private final AlertMapper alertMapper;
	private final MemberMapper memberMapper;

	@Transactional(readOnly = true)
	public AlertListResponse getAlerts(Long memberId, Boolean checked) {
		requireActiveMember(memberId);
		return new AlertListResponse(
				alertMapper.countUnchecked(memberId),
				alertMapper.findByMemberId(memberId, checked));
	}

	@Transactional
	public void checkAlert(Long memberId, Long alertId) {
		requireActiveMember(memberId);
		Long ownerMemberId = alertMapper.findOwnerMemberId(alertId);
		if (ownerMemberId == null) {
			throw new BusinessException(CommonErrorCode.NOT_FOUND);
		}
		if (!ownerMemberId.equals(memberId)) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
		alertMapper.check(alertId);
	}

	private void requireActiveMember(Long memberId) {
		if (memberMapper.findActiveById(memberId) == null) {
			throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
		}
	}
}
