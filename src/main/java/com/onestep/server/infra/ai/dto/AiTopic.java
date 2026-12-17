package com.onestep.server.infra.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

public final class AiTopic {

	private AiTopic() {
	}

	public record SummarizeRequest(String placeCode, String rawGuardianPrompt, String preferredEmotion) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record SummarizeResponse(
			String title,
			String npcEmotion,
			String situation,
			String targetSkill,
			Integer difficulty,
			boolean fallback,
			boolean blocked,
			String stabilizingMessage) {
	}
}
