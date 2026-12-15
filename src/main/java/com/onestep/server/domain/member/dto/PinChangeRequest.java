package com.onestep.server.domain.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record PinChangeRequest(
		@NotBlank(message = "현재 비밀번호는 필수입니다.") String currentPassword,
		@NotBlank(message = "새 PIN은 필수입니다.")
		@Pattern(regexp = SignupRequest.PIN_REGEX, message = "PIN은 숫자 4자리입니다.") String newPin) {
}
