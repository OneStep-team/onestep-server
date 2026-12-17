package com.onestep.server.domain.game.dto;

import com.onestep.server.domain.game.model.ClosingChoice;
import jakarta.validation.constraints.NotNull;

public record GameClosingRequest(@NotNull(message = "마무리 선택은 필수입니다.") ClosingChoice choice) {
}
