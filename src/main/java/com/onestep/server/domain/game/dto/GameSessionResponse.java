package com.onestep.server.domain.game.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.onestep.server.domain.game.model.SessionRow;
import com.onestep.server.domain.game.model.VideoLetterAttempt;
import com.onestep.server.domain.game.model.VideoLetterProgress;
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
		int videoLetterRemainingChances,
		boolean videoLetterFinished,
		@JsonProperty("isFallback") boolean isFallback) {

	public static GameSessionResponse of(SessionRow session, GameTurnResponse turn, List<VideoLetterAttempt> attempts) {
		VideoLetterProgress progress = new VideoLetterProgress(attempts);
		return new GameSessionResponse(session.getSessionId(), session.getChildId(), session.getPlaceId(),
				session.getNpcName(), session.getStatus(), session.getClosingChoice(), session.getTopicTitle(),
				session.getNpcEmotion(), session.getCommLevel(), turn, TimingsResponse.of(session.getCommLevel()),
				attempts.size(), progress.remainingChances(), progress.isFinished(), session.getIsFallback());
	}
}
