package com.onestep.server.infra.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public final class AiReport {

	private AiReport() {
	}

	public record ChatAnswer(
			int attemptNo,
			String answerText,
			@JsonProperty("isCorrect") Boolean isCorrect,
			@JsonProperty("isUnknown") boolean isUnknown,
			@JsonProperty("isBlocked") boolean isBlocked,
			String alertCategory,
			String choiceType,
			boolean highlightShown,
			Integer responseLatencyMs) {
	}

	public record ChatTurn(int turnNo, String turnRole, String npcLine, String hint, List<ChatAnswer> answers) {
	}

	public record SafetyAlert(String source, String category, String createdAt) {
	}

	public record Request(
			Long sessionId,
			String sessionStatus,
			String placeCode,
			String npcName,
			Long topicId,
			String topicTitle,
			String topicSituation,
			String targetEmotion,
			String targetSkill,
			String closingChoice,
			@JsonProperty("isFallback") boolean isFallback,
			Long durationSeconds,
			AiDialogue.ChildProfile childProfile,
			List<ChatTurn> chatTurns,
			List<Object> videoLetterAttempts,
			List<SafetyAlert> safetyAlerts,
			Object previousBaseline,
			List<AiDialogue.RagDocument> ragDocuments) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record LearningProfile(
			Integer completedSessionCount,
			Object recentTopicIds,
			Object recentEpisodeSummaries,
			Object emotionStats,
			Object confusedEmotionPairs,
			String weakTurnRole,
			Object recentClosingChoices,
			String lastHomeMission) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Response(
			Long sessionId,
			String status,
			String summary,
			String homeMission,
			Object detail,
			LearningProfile updatedLearningProfile,
			@JsonProperty("isFallback") boolean isFallback,
			boolean retryRecommended) {
	}
}
