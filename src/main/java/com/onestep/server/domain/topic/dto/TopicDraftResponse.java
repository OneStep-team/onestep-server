package com.onestep.server.domain.topic.dto;

import com.onestep.server.infra.ai.dto.AiTopic;

public record TopicDraftResponse(
		String title,
		String npcEmotion,
		String situation,
		String targetSkill,
		Integer difficulty,
		boolean blocked,
		String stabilizingMessage) {

	public static TopicDraftResponse from(AiTopic.SummarizeResponse response) {
		return new TopicDraftResponse(response.title(), response.npcEmotion(), response.situation(),
				response.targetSkill(), response.difficulty(), response.blocked(), response.stabilizingMessage());
	}
}
