package com.onestep.server.infra.weather;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("onestep.weather")
public record WeatherProperties(String baseUrl, Duration timeout, Duration cacheTtl, Duration failureCacheTtl) {
}
