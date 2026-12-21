package com.onestep.server.domain.topic.dto;

import com.onestep.server.domain.topic.model.Emotion;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record TopicSummarizeRequest(
		@NotNull(message = "장소는 필수입니다.") Long placeId,
		@Size(max = 1000) String rawGuardianPrompt,
		Emotion preferredEmotion,
		@Size(max = 100) String titleHint,
		@Size(max = 100) String preferredSkill,
		@Min(1) @Max(3) Integer preferredDifficulty,
		List<String> excludeTitles) {
}
