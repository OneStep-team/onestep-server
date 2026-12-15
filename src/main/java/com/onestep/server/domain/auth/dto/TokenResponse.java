package com.onestep.server.domain.auth.dto;

import com.onestep.server.global.security.Role;

public record TokenResponse(String accessToken, Role role) {
}
