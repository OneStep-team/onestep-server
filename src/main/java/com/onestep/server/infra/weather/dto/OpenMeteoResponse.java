package com.onestep.server.infra.weather.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenMeteoResponse(Current current) {

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Current(
			@JsonProperty("temperature_2m") Double temperature,
			@JsonProperty("weather_code") Integer weatherCode,
			@JsonProperty("is_day") Integer isDay) {
	}
}
