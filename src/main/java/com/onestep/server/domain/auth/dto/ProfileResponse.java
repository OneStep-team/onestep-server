package com.onestep.server.domain.auth.dto;

import java.util.List;

public record ProfileResponse(Guardian guardian, List<Child> children) {

	public record Guardian(String name) {
	}

	public record Child(Long childId, String nickname) {
	}
}
