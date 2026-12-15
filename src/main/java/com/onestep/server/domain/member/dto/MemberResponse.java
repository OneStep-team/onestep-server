package com.onestep.server.domain.member.dto;

import java.time.LocalDateTime;

public record MemberResponse(
		String email,
		String name,
		String phone,
		RegionResponse region,
		LocalDateTime createdAt,
		ChildResponse child) {
}
