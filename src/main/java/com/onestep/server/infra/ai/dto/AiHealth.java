package com.onestep.server.infra.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AiHealth(String status, Map<String, String> models, boolean mockEnabled, boolean apiKeyConfigured) {
}
