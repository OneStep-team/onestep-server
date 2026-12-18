package com.onestep.server.infra.weather;

public enum WeatherType {

	SUNNY, CLOUDY, RAINY, SNOWY;

	public static WeatherType fromWmoCode(int code) {
		if (code <= 1) {
			return SUNNY;
		}
		if (code <= 48) {
			return CLOUDY;
		}
		if ((code >= 71 && code <= 77) || code == 85 || code == 86) {
			return SNOWY;
		}
		return RAINY;
	}
}
