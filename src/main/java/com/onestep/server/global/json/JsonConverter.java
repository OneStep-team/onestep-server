package com.onestep.server.global.json;

import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class JsonConverter {

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	public String write(Object value) {
		return value == null ? null : jsonMapper.writeValueAsString(value);
	}

	public <T> T read(String json, Class<T> type) {
		return json == null ? null : jsonMapper.readValue(json, type);
	}

	public <T> List<T> readList(String json, Class<T[]> arrayType) {
		return json == null ? List.of() : Arrays.asList(jsonMapper.readValue(json, arrayType));
	}

	public Object readTree(String json) {
		return read(json, Object.class);
	}
}
