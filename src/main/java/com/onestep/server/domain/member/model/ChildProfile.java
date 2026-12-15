package com.onestep.server.domain.member.model;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChildProfile {

	private Long childId;
	private Long memberId;
	private String nickname;
	private LocalDate birthDate;
	private Integer commLevel;
	private String interests;
}
