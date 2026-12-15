package com.onestep.server.domain.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record PasswordChangeRequest(
		@NotBlank(message = "현재 비밀번호는 필수입니다.") String currentPassword,
		@NotBlank(message = "새 비밀번호는 필수입니다.")
		@Pattern(regexp = SignupRequest.PASSWORD_REGEX, message = "비밀번호는 영문과 숫자를 포함해 8자 이상이어야 합니다.")
		String newPassword) {
}
