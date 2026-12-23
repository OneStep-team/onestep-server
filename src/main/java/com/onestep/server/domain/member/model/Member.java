package com.onestep.server.domain.member.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Member {

	private Long memberId;
	private String email;
	private String password;
	private Integer loginFailCount;
	private LocalDateTime loginLockedUntil;
	private String name;
	private String phone;
	private String pin;
	private Integer pinFailCount;
	private LocalDateTime pinLockedUntil;
	private String regionName;
	private BigDecimal regionLat;
	private BigDecimal regionLon;
	private LocalDateTime agreedAt;
	private LocalDateTime createdAt;
}
