package com.onestep.server.domain.weather.model;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class Region {

	private String name;
	private BigDecimal lat;
	private BigDecimal lon;

	public boolean hasLocation() {
		return lat != null && lon != null;
	}
}
