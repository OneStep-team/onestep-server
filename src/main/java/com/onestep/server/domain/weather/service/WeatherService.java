package com.onestep.server.domain.weather.service;

import com.onestep.server.domain.member.mapper.MemberMapper;
import com.onestep.server.domain.weather.dto.WeatherResponse;
import com.onestep.server.domain.weather.mapper.WeatherMapper;
import com.onestep.server.domain.weather.model.Region;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import com.onestep.server.infra.weather.Weather;
import com.onestep.server.infra.weather.WeatherCallException;
import com.onestep.server.infra.weather.WeatherClient;
import com.onestep.server.infra.weather.WeatherProperties;
import com.onestep.server.infra.weather.WeatherType;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class WeatherService {

	private static final Weather DEFAULT_WEATHER = new Weather(WeatherType.SUNNY, null);

	private final WeatherMapper weatherMapper;
	private final MemberMapper memberMapper;
	private final WeatherClient weatherClient;
	private final WeatherProperties properties;
	private final Clock clock;
	private final Map<String, CachedWeather> cache = new ConcurrentHashMap<>();

	public WeatherResponse getForMember(Long memberId) {
		if (memberMapper.findActiveById(memberId) == null) {
			throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
		}
		Region region = weatherMapper.findRegionByMemberId(memberId);
		Weather weather = resolve(region);
		return new WeatherResponse(weather.type(), weather.temperature(),
				region != null ? region.getName() : null, weather == DEFAULT_WEATHER, weather.isDay());
	}

	public Weather getForChild(Long childId) {
		return resolve(weatherMapper.findRegionByChildId(childId));
	}

	private Weather resolve(Region region) {
		if (region == null || !region.hasLocation()) {
			return DEFAULT_WEATHER;
		}
		String key = region.getLat().setScale(2, RoundingMode.HALF_UP) + ","
				+ region.getLon().setScale(2, RoundingMode.HALF_UP);
		Instant now = clock.instant();
		CachedWeather cached = cache.get(key);
		if (cached != null && cached.expiresAt().isAfter(now)) {
			return cached.weather();
		}
		try {
			Weather weather = weatherClient.fetch(region.getLat(), region.getLon());
			cache.put(key, new CachedWeather(weather, now.plus(properties.cacheTtl())));
			return weather;
		} catch (WeatherCallException e) {
			log.warn("날씨 조회 실패, 맑음으로 진행: {}", key, e);
			cache.put(key, new CachedWeather(DEFAULT_WEATHER, now.plus(properties.failureCacheTtl())));
			return DEFAULT_WEATHER;
		}
	}

	private record CachedWeather(Weather weather, Instant expiresAt) {
	}
}
