package com.onestep.server.domain.auth.dto;

import com.onestep.server.global.security.TokenMode;

public record TokenResponse(String accessToken, TokenMode mode) {
}
