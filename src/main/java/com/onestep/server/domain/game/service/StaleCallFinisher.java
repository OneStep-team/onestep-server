package com.onestep.server.domain.game.service;

import com.onestep.server.domain.game.mapper.GameMapper;
import com.onestep.server.domain.game.model.SessionRow;
import java.util.List;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** 영상편지 도중에 화면을 닫아 하루 넘게 멈춘 연습을 끝내, 그때까지의 기록으로 리포트를 만든다. */
@Slf4j
@Component
@RequiredArgsConstructor
public class StaleCallFinisher {

	private final GameMapper gameMapper;
	private final SessionCompleter sessionCompleter;
	private final TransactionTemplate transactionTemplate;

	@Scheduled(initialDelay = 1, fixedDelay = 1, timeUnit = TimeUnit.HOURS)
	public void finishStaleCalls() {
		List<Long> sessionIds = gameMapper.findStaleCallIds();
		for (Long sessionId : sessionIds) {
			try {
				transactionTemplate.executeWithoutResult(status -> finish(sessionId));
			} catch (RuntimeException e) {
				log.error("멈춘 연습 종료 실패: sessionId={}", sessionId, e);
			}
		}
	}

	private void finish(Long sessionId) {
		gameMapper.lockSession(sessionId);
		SessionRow latest = gameMapper.findSession(sessionId);
		if (latest == null || (!"READY".equals(latest.getStatus()) && !"CALL".equals(latest.getStatus()))) {
			return;
		}
		sessionCompleter.complete(sessionId, null);
		// 리포트의 연습 시간이 하루로 나오지 않게, 끝난 시각은 마지막으로 활동한 때로 둔다.
		gameMapper.updateEndedAtToLastActivity(sessionId);
	}
}
