package com.onestep.server.domain.alert.service;

import com.onestep.server.domain.alert.dto.AlertListResponse;
import com.onestep.server.domain.alert.mapper.AlertMapper;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AlertService {

	private final AlertMapper alertMapper;

	@Transactional(readOnly = true)
	public AlertListResponse getAlerts(Long memberId, Boolean checked) {
		return new AlertListResponse(
				alertMapper.countUnchecked(memberId),
				alertMapper.findByMemberId(memberId, checked));
	}

	@Transactional
	public void checkAlert(Long memberId, Long alertId) {
		Long ownerMemberId = alertMapper.findOwnerMemberId(alertId);
		if (ownerMemberId == null) {
			throw new BusinessException(CommonErrorCode.NOT_FOUND);
		}
		if (!ownerMemberId.equals(memberId)) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
		alertMapper.check(alertId);
	}
}
