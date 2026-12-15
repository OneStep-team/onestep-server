package com.onestep.server.domain.member.dto;

import com.onestep.server.domain.member.model.Member;
import java.math.BigDecimal;

public record RegionResponse(String name, BigDecimal lat, BigDecimal lon) {

	public static RegionResponse from(Member member) {
		if (member.getRegionName() == null) {
			return null;
		}
		return new RegionResponse(member.getRegionName(), member.getRegionLat(), member.getRegionLon());
	}
}
