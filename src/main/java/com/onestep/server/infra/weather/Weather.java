package com.onestep.server.infra.weather;

public record Weather(WeatherType type, Double temperature, Boolean isDay) {

	public Weather(WeatherType type, Double temperature) {
		this(type, temperature, null);
	}
}
