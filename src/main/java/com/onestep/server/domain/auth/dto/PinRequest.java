package com.onestep.server.domain.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record PinRequest(@NotBlank(message = "PIN은 필수입니다.") String pin) {
}
