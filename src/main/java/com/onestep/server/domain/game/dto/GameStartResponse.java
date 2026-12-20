package com.onestep.server.domain.game.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GameStartResponse(
		Long sessionId,
		String topicTitle,
		String topicEmotion,
		int commLevel,
		GameTurnResponse turn,
		TimingsResponse timings,
		@JsonProperty("isFallback") boolean isFallback) {
}
