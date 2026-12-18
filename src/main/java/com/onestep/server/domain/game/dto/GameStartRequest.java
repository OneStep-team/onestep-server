package com.onestep.server.domain.game.dto;

import jakarta.validation.constraints.NotNull;

public record GameStartRequest(
		@NotNull(message = "아이는 필수입니다.") Long childId,
		@NotNull(message = "장소는 필수입니다.") Long placeId,
		Long topicId) {
}
