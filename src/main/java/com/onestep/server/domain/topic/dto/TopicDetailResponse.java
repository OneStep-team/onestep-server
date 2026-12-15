package com.onestep.server.domain.topic.dto;

import com.onestep.server.domain.topic.model.TopicDetail;
import java.time.LocalDateTime;

public record TopicDetailResponse(
		Long topicId,
		String title,
		Place place,
		String npcEmotion,
		String situation,
		String targetSkill,
		Integer difficulty,
		Boolean isDefault,
		String authorName,
		boolean editable,
		LocalDateTime createdAt) {

	public static TopicDetailResponse of(TopicDetail topic, Long memberId) {
		return new TopicDetailResponse(
				topic.getTopicId(),
				topic.getTitle(),
				new Place(topic.getPlaceId(), topic.getPlaceName()),
				topic.getNpcEmotion(),
				topic.getSituation(),
				topic.getTargetSkill(),
				topic.getDifficulty(),
				topic.getIsDefault(),
				topic.getAuthorName(),
				!topic.getIsDefault() && memberId.equals(topic.getMemberId()),
				topic.getCreatedAt());
	}

	public record Place(Long placeId, String name) {
	}
}
