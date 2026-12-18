package com.onestep.server.domain.weather.controller;

import com.onestep.server.domain.weather.dto.WeatherResponse;
import com.onestep.server.domain.weather.service.WeatherService;
import com.onestep.server.global.response.ApiResponse;
import com.onestep.server.global.security.AuthMember;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/game")
@RequiredArgsConstructor
public class WeatherController {

	private final WeatherService weatherService;

	@GetMapping("/weather")
	public ApiResponse<WeatherResponse> getWeather(@AuthenticationPrincipal AuthMember authMember) {
		return ApiResponse.ok(weatherService.getForMember(authMember.memberId()));
	}
}
