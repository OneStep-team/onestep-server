package com.onestep.server.domain.member.dto;

import com.onestep.server.domain.member.model.ChildProfile;
import java.time.LocalDate;
import java.time.Period;

public record ChildResponse(
		Long childId,
		String nickname,
		LocalDate birthDate,
		int age,
		Integer commLevel,
		String interests) {

	public static ChildResponse of(ChildProfile child, LocalDate today) {
		return new ChildResponse(
				child.getChildId(),
				child.getNickname(),
				child.getBirthDate(),
				Period.between(child.getBirthDate(), today).getYears(),
				child.getCommLevel(),
				child.getInterests());
	}
}
