package com.onestep.server.infra.weather;

public class WeatherCallException extends RuntimeException {

	public WeatherCallException(Throwable cause) {
		super("날씨 API 호출 실패", cause);
	}
}
