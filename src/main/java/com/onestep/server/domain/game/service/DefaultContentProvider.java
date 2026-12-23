package com.onestep.server.domain.game.service;

import com.onestep.server.domain.game.model.DefaultContent;
import com.onestep.server.global.json.JsonConverter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * AI를 쓸 수 없을 때 보여 줄 기본 대화를 아이의 의사소통 수준에 맞게 고른다.
 * 수준 2는 DB(places.default_content), 수준 1·3은 resources/default-content 파일을 쓴다.
 */
@Component
@RequiredArgsConstructor
public class DefaultContentProvider {

	private final JsonConverter jsonConverter;
	private final Map<String, String> files = new ConcurrentHashMap<>();

	public DefaultContent get(String placeCode, String dbContent, int commLevel) {
		return jsonConverter.read(json(placeCode, dbContent, commLevel), DefaultContent.class);
	}

	/** AI 서버에 예비 대화로 넘길 JSON. BE가 이어서 보여 줄 대화와 같아야 한다. */
	public String json(String placeCode, String dbContent, int commLevel) {
		if (commLevel != 1 && commLevel != 3) {
			return dbContent;
		}
		ClassPathResource resource = new ClassPathResource("default-content/%s_L%d.json".formatted(placeCode, commLevel));
		if (!resource.exists()) {
			return dbContent;
		}
		return files.computeIfAbsent(placeCode + commLevel, key -> read(resource));
	}

	private static String read(ClassPathResource resource) {
		try {
			return resource.getContentAsString(StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
