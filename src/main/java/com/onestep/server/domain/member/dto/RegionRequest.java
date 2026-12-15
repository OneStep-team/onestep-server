package com.onestep.server.domain.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record RegionRequest(
		@NotBlank(message = "동네 이름은 필수입니다.") @Size(max = 100) String name,
		@NotNull(message = "위도는 필수입니다.") BigDecimal lat,
		@NotNull(message = "경도는 필수입니다.") BigDecimal lon) {
}
