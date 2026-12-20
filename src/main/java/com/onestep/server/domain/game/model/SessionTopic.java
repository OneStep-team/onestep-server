package com.onestep.server.domain.game.model;

import com.onestep.server.domain.topic.model.Emotion;
import com.onestep.server.infra.ai.dto.AiDialogue;
import java.util.Arrays;

public record SessionTopic(Long topicId, String title, String situation, String npcEmotion, String targetSkill) {

	private static final int MAX_LENGTH = 100;

	public static SessionTopic from(CandidateTopic topic) {
		return new SessionTopic(topic.getTopicId(), topic.getTitle(), topic.getSituation(), topic.getNpcEmotion(),
				topic.getTargetSkill());
	}

	public static SessionTopic generated(AiDialogue.DraftResponse draft) {
		return new SessionTopic(null, draft.topicTitle(), draft.topicSituation(), draft.topicEmotion(),
				draft.targetSkill());
	}

	public boolean isValid() {
		return title != null && !title.isBlank() && title.length() <= MAX_LENGTH
				&& (targetSkill == null || targetSkill.length() <= MAX_LENGTH)
				&& Arrays.stream(Emotion.values()).anyMatch(emotion -> emotion.name().equals(npcEmotion));
	}
}
