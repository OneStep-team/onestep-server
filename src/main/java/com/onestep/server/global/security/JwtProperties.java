package com.onestep.server.global.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("onestep.jwt")
public record JwtProperties(String secret, Duration accessTokenValidity) {
}
