package com.onestep.server.global.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("onestep.cors")
public record CorsProperties(List<String> allowedOrigins) {
}
