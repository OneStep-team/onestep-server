package com.onestep.server.infra.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

public final class AiTopic {

	private AiTopic() {
	}

	public record SummarizeRequest(
			String placeCode,
			String rawGuardianPrompt,
			String preferredEmotion,
			String titleHint,
			String preferredSkill,
			Integer preferredDifficulty,
			AiDialogue.ChildProfile childProfile,
			List<String> recentTopicTitles,
			List<String> excludeTitles) {

		public SummarizeRequest(String placeCode, String rawGuardianPrompt, String preferredEmotion) {
			this(placeCode, rawGuardianPrompt, preferredEmotion, null, null, null, null, List.of(), List.of());
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record FirstTurnPreview(String npcLine, List<PreviewChoice> choices) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record PreviewChoice(String text, boolean recommended) {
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
			String stabilizingMessage,
			FirstTurnPreview firstTurnPreview,
			String coachingTip) {

		public SummarizeResponse(
				String title,
				String npcEmotion,
				String situation,
				String targetSkill,
				Integer difficulty,
				boolean fallback,
				boolean blocked,
				String stabilizingMessage) {
			this(title, npcEmotion, situation, targetSkill, difficulty, fallback, blocked, stabilizingMessage, null, null);
		}
	}
}
