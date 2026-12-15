package com.onestep.server.domain.member.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MemberUpdateRequest(
		@NotBlank(message = "이름은 필수입니다.") @Size(max = 50) String name,
		@Size(max = 20) String phone,
		@Valid RegionRequest region) {
}
