package com.onestep.server.domain.auth.dto;

import java.time.LocalDateTime;

public record PinLockedResult(LocalDateTime lockedUntil) {
}
