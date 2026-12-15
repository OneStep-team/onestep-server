package com.onestep.server.domain.member.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record ChildRequest(
		@NotBlank(message = "닉네임은 필수입니다.") @Size(max = 50) String nickname,
		@NotNull(message = "생년월일은 필수입니다.") @Past LocalDate birthDate,
		@NotNull(message = "의사소통 수준은 필수입니다.") @Min(1) @Max(3) Integer commLevel,
		@Size(max = 255) String interests) {
}
