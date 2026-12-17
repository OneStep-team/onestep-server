package com.onestep.server.domain.game.service;

import com.onestep.server.domain.game.mapper.GameMapper;
import com.onestep.server.domain.report.event.ReportRequestedEvent;
import com.onestep.server.domain.report.mapper.ReportMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class SessionCompleter {

	private final GameMapper gameMapper;
	private final ReportMapper reportMapper;
	private final ApplicationEventPublisher eventPublisher;

	@Transactional
	public void complete(Long sessionId, String closingChoice) {
		gameMapper.updateSessionStatus(sessionId, "DONE", closingChoice, true);
		reportMapper.insertReport(sessionId);
		eventPublisher.publishEvent(new ReportRequestedEvent(sessionId));
	}
}
