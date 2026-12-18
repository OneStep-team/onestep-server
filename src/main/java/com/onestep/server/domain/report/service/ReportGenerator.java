package com.onestep.server.domain.report.service;

import com.onestep.server.domain.game.mapper.GameMapper;
import com.onestep.server.domain.game.model.SessionRow;
import com.onestep.server.domain.report.event.ReportRequestedEvent;
import com.onestep.server.domain.report.mapper.ReportMapper;
import com.onestep.server.domain.report.model.LearningProfileUpsert;
import com.onestep.server.global.json.JsonConverter;
import com.onestep.server.infra.ai.AiCallException;
import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.infra.ai.dto.AiReport;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReportGenerator {

	private static final Set<String> TURN_ROLES = Set.of("EMOTION", "SITUATION", "REACTION");
	private static final int MAX_HOME_MISSION_LENGTH = 255;

	private final GameMapper gameMapper;
	private final ReportMapper reportMapper;
	private final ReportRequestFactory reportRequestFactory;
	private final AiClient aiClient;
	private final JsonConverter jsonConverter;
	private final TransactionTemplate transactionTemplate;

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onReportRequested(ReportRequestedEvent event) {
		generate(event.sessionId());
	}

	public void generate(Long sessionId) {
		try {
			SessionRow session = gameMapper.findSession(sessionId);
			AiReport.Response response = aiClient.generateReport(reportRequestFactory.create(session));
			if (response == null || !"DONE".equals(response.status())) {
				reportMapper.updateFailed(sessionId);
				return;
			}
			transactionTemplate.executeWithoutResult(status -> {
				reportMapper.updateDone(sessionId, response.summary(), response.homeMission(),
						jsonConverter.write(response.detail()));
				if (response.updatedLearningProfile() != null) {
					reportMapper.upsertLearningProfile(toUpsert(session.getChildId(), response.updatedLearningProfile()));
				}
			});
			clearAiCache(sessionId);
		} catch (RuntimeException e) {
			log.warn("리포트 생성 실패: sessionId={}", sessionId, e);
			reportMapper.updateFailed(sessionId);
		}
	}

	private void clearAiCache(Long sessionId) {
		try {
			aiClient.deleteVideoLetterCache(sessionId);
			aiClient.deleteDraft(sessionId);
		} catch (AiCallException e) {
			log.warn("AI 캐시 정리 실패: sessionId={}", sessionId);
		}
	}

	private LearningProfileUpsert toUpsert(Long childId, AiReport.LearningProfile profile) {
		String lastHomeMission = profile.lastHomeMission();
		if (lastHomeMission != null && lastHomeMission.length() > MAX_HOME_MISSION_LENGTH) {
			lastHomeMission = lastHomeMission.substring(0, MAX_HOME_MISSION_LENGTH);
		}
		return LearningProfileUpsert.builder()
				.childId(childId)
				.completedSessionCount(profile.completedSessionCount() != null ? profile.completedSessionCount() : 0)
				.recentTopicIds(jsonConverter.write(profile.recentTopicIds()))
				.recentEpisodeSummaries(jsonConverter.write(profile.recentEpisodeSummaries()))
				.emotionStats(jsonConverter.write(profile.emotionStats()))
				.confusedEmotionPairs(jsonConverter.write(profile.confusedEmotionPairs()))
				.weakTurnRole(profile.weakTurnRole() != null && TURN_ROLES.contains(profile.weakTurnRole())
						? profile.weakTurnRole() : null)
				.recentClosingChoices(jsonConverter.write(profile.recentClosingChoices()))
				.lastHomeMission(lastHomeMission)
				.build();
	}
}
