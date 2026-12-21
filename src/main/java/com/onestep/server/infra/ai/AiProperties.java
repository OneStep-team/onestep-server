package com.onestep.server.infra.ai;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("onestep.ai")
public record AiProperties(String baseUrl, Duration timeout, Duration videoLetterTimeout, Duration reportTimeout,
		String internalApiKey) {
}
