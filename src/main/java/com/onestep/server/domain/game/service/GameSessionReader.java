package com.onestep.server.domain.game.service;

import com.onestep.server.domain.game.mapper.GameMapper;
import com.onestep.server.domain.game.model.SessionRow;
import com.onestep.server.domain.member.mapper.ChildProfileMapper;
import com.onestep.server.domain.member.model.ChildProfile;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GameSessionReader {

	private final GameMapper gameMapper;
	private final ChildProfileMapper childProfileMapper;

	public ChildProfile getOwnedChild(Long memberId, Long childId) {
		ChildProfile child = childProfileMapper.findActiveById(childId);
		if (child == null) {
			throw new BusinessException(CommonErrorCode.NOT_FOUND);
		}
		if (!child.getMemberId().equals(memberId)) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
		return child;
	}

	public SessionRow getOwnedSession(Long memberId, Long sessionId) {
		SessionRow session = gameMapper.findSession(sessionId);
		if (session == null) {
			throw new BusinessException(CommonErrorCode.NOT_FOUND);
		}
		if (!session.getMemberId().equals(memberId)) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
		return session;
	}
}
