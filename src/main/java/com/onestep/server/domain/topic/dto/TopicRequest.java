package com.onestep.server.domain.topic.dto;

import com.onestep.server.domain.topic.model.Emotion;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TopicRequest(
		@NotNull(message = "장소는 필수입니다.") Long placeId,
		@NotBlank(message = "제목은 필수입니다.") @Size(max = 100) String title,
		@NotNull(message = "NPC 감정은 필수입니다.") Emotion npcEmotion,
		@NotBlank(message = "목표 기술은 필수입니다.") @Size(max = 100) String targetSkill,
		String situation,
		@Min(1) @Max(3) Integer difficulty) {
}
