package com.onestep.server.domain.game.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.onestep.server.domain.game.model.SessionRow;
import com.onestep.server.domain.game.model.VideoLetterAttempt;
import java.util.List;

public record GameSessionResponse(
		Long sessionId,
		Long childId,
		Long placeId,
		String npcName,
		String status,
		String closingChoice,
		String topicTitle,
		String topicEmotion,
		int commLevel,
		GameTurnResponse turn,
		TimingsResponse timings,
		int videoLetterAttemptCount,
		boolean videoLetterFinished,
		@JsonProperty("isFallback") boolean isFallback) {

	private static final int MAX_VIDEO_LETTER_ATTEMPTS = 3;

	public static GameSessionResponse of(SessionRow session, GameTurnResponse turn, List<VideoLetterAttempt> attempts) {
		boolean finished = attempts.size() >= MAX_VIDEO_LETTER_ATTEMPTS
				|| attempts.stream().anyMatch(attempt -> attempt.getIsSuccess() || attempt.getIsBlocked());
		return new GameSessionResponse(session.getSessionId(), session.getChildId(), session.getPlaceId(),
				session.getNpcName(), session.getStatus(), session.getClosingChoice(), session.getTopicTitle(),
				session.getNpcEmotion(), session.getCommLevel(), turn, TimingsResponse.of(session.getCommLevel()),
				attempts.size(), finished, session.getIsFallback());
	}
}
