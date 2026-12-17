package com.onestep.server.domain.topic.dto;

import com.onestep.server.domain.topic.model.Emotion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TopicSummarizeRequest(
		@NotNull(message = "장소는 필수입니다.") Long placeId,
		@NotBlank(message = "내용은 필수입니다.") @Size(max = 1000) String rawGuardianPrompt,
		Emotion preferredEmotion) {
}
