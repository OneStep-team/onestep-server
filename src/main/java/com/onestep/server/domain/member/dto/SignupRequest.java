package com.onestep.server.domain.member.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
		@NotBlank(message = "이메일은 필수입니다.") @Email @Size(max = 100) String email,
		@NotBlank(message = "비밀번호는 필수입니다.")
		@Pattern(regexp = PASSWORD_REGEX, message = "비밀번호는 영문과 숫자를 포함해 8자 이상이어야 합니다.") String password,
		@NotBlank(message = "이름은 필수입니다.") @Size(max = 50) String name,
		@Size(max = 20) String phone,
		@Valid RegionRequest region,
		@NotBlank(message = "PIN은 필수입니다.") @Pattern(regexp = PIN_REGEX, message = "PIN은 숫자 4자리입니다.") String pin,
		@NotNull(message = "동의 여부는 필수입니다.") @AssertTrue(message = "아동 정보 수집에 동의해야 합니다.") Boolean agreed,
		@NotNull(message = "아동 정보는 필수입니다.") @Valid ChildRequest child) {

	public static final String PASSWORD_REGEX = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$";
	public static final String PIN_REGEX = "^\\d{4}$";
}
