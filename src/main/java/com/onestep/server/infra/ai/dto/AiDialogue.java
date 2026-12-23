package com.onestep.server.infra.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public final class AiDialogue {

	private AiDialogue() {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Choice(
			int index,
			String text,
			String emoji,
			@JsonProperty("isCorrect") Boolean isCorrect,
			@JsonProperty("isUnknown") boolean isUnknown,
			String choiceType,
			String closingChoice,
			String npcReaction) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Turn(int turnNo, String turnRole, String npcLine, String hint, List<Choice> choices) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Timings(
			Integer commLevel,
			Integer dialogueTransitionDelayMs,
			Integer vadSilenceEndMs,
			Integer noResponseThresholdMs,
			Integer preSpeechBufferMs,
			Integer minSpeechMs) {
	}

	public record TopicCandidate(
			Long topicId,
			String placeCode,
			String title,
			String npcEmotion,
			String situation,
			String targetSkill,
			Integer difficulty,
			@JsonProperty("isDefault") boolean isDefault) {
	}

	public record ChildProfile(
			Long childId,
			String nickname,
			int age,
			int commLevel,
			String interests,
			String weatherType,
			Double temperature,
			Integer completedSessionCount,
			Object recentTopicIds,
			Object confusedEmotionPairs,
			String weakTurnRole,
			Object recentClosingChoices,
			String lastHomeMission,
			Object recentSituations,
			Object emotionStats,
			String weakestTargetSkill) {
	}

	public record RagDocument(Long docId, String placeCode, String targetSkill, String title, String content,
			String source) {
	}

	public record RecentTopic(String title, String npcEmotion, String targetSkill) {
	}

	public record DraftRequest(
			Long sessionId,
			String placeCode,
			String npcName,
			String npcPersonality,
			boolean generateTopic,
			List<TopicCandidate> candidateTopics,
			List<RecentTopic> recentTopics,
			ChildProfile childProfile,
			List<RagDocument> ragDocuments,
			String dbDefaultContentJson) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record DraftResponse(
			Long sessionId,
			Long selectedTopicId,
			String topicTitle,
			String topicSituation,
			String topicEmotion,
			String targetSkill,
			Turn firstTurn,
			@JsonProperty("isFallback") boolean isFallback,
			Timings recommendedTimings,
			String episodeSummary,
			List<Turn> backupTurns) {
	}

	public record RefineRequest(
			int currentTurnNo,
			Integer selectedChoiceIndex,
			String selectedChoiceText,
			@JsonProperty("isUnknown") boolean isUnknown,
			int attemptNo,
			String freeText,
			String placeCode,
			Integer responseLatencyMs) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record RefineResponse(
			int turnNo,
			@JsonProperty("isBlocked") boolean isBlocked,
			String alertCategory,
			String stabilizingMessage,
			String npcReaction,
			boolean highlightCorrectChoice,
			boolean refineTriggered) {
	}

	public record NextTurnRequest(
			int currentTurnNo,
			Integer selectedChoiceIndex,
			String selectedChoiceText,
			String placeCode,
			Integer responseLatencyMs) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record NextTurnResponse(
			int completedTurnNo,
			String praiseReaction,
			Turn nextTurn,
			boolean refinedApplied,
			@JsonProperty("isFallback") boolean isFallback,
			Integer recommendedTransitionDelayMs) {
	}
}
