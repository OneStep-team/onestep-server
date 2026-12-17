package com.onestep.server.domain.game.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record GameAnswerRequest(
		@NotNull(message = "턴 번호는 필수입니다.") @Min(1) @Max(3) Integer turnNo,
		@NotNull(message = "선택지는 필수입니다.") Integer choiceIndex,
		@Size(max = 255) String freeText,
		@Min(0) Integer responseLatencyMs) {
}
