package com.onestep.server.infra.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

public final class AiSafety {

	private AiSafety() {
	}

	public record Request(String source, String text) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Response(
			boolean blocked,
			String category,
			String stabilizingMessage,
			boolean shouldCreateAlert,
			String detectionTier,
			String matchedRule) {
	}
}
