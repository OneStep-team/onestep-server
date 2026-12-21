package com.onestep.server.domain.weather.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.onestep.server.infra.weather.WeatherType;

public record WeatherResponse(
		WeatherType weatherType,
		Double temperature,
		String regionName,
		@JsonProperty("isDefault") boolean isDefault,
		Boolean isDay) {
}
