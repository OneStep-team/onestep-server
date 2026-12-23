package com.onestep.server.infra.weather;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WeatherClientTest {

	private HttpServer server;
	private WeatherClient weatherClient;

	@BeforeEach
	void setUp() throws IOException {
		server = HttpServer.create(new InetSocketAddress(0), 0);
		server.start();
		String baseUrl = "http://localhost:" + server.getAddress().getPort() + "/v1";
		weatherClient = new WeatherClient(new WeatherProperties(baseUrl, Duration.ofSeconds(1), Duration.ofMinutes(10),
				Duration.ofMinutes(1)));
	}

	@AfterEach
	void tearDown() {
		server.stop(0);
	}

	@Test
	@DisplayName("동네 좌표로 현재 날씨를 조회해 날씨 종류와 기온으로 바꾼다")
	void fetch() {
		AtomicReference<String> query = new AtomicReference<>();
		server.createContext("/v1/forecast", exchange -> {
			query.set(exchange.getRequestURI().getQuery());
			respond(exchange, 200,
					"{\"latitude\":36.1,\"current\":{\"time\":\"2026-12-18T12:00\",\"temperature_2m\":3.4,\"weather_code\":61,\"is_day\":1}}");
		});

		Weather weather = weatherClient.fetch(new BigDecimal("36.100000"), new BigDecimal("128.400000"));

		assertThat(weather.type()).isEqualTo(WeatherType.RAINY);
		assertThat(weather.temperature()).isEqualTo(3.4);
		assertThat(weather.isDay()).isTrue();
		assertThat(query.get()).contains("latitude=36.100000", "longitude=128.400000",
				"current=temperature_2m,weather_code,is_day");
	}

	@Test
	@DisplayName("is_day가 0이면 밤(false)으로 변환한다")
	void fetchNight() {
		server.createContext("/v1/forecast", exchange -> respond(exchange, 200,
				"{\"latitude\":36.1,\"current\":{\"time\":\"2026-12-18T22:00\",\"temperature_2m\":-1.0,\"weather_code\":0,\"is_day\":0}}"));

		Weather weather = weatherClient.fetch(new BigDecimal("36.100000"), new BigDecimal("128.400000"));

		assertThat(weather.type()).isEqualTo(WeatherType.SUNNY);
		assertThat(weather.isDay()).isFalse();
	}

	@Test
	@DisplayName("날씨 API가 오류를 내면 WeatherCallException으로 바꾼다")
	void serverError() {
		server.createContext("/v1/forecast", exchange -> respond(exchange, 500, "{\"error\":true}"));

		assertThatThrownBy(() -> weatherClient.fetch(BigDecimal.ONE, BigDecimal.ONE))
				.isInstanceOf(WeatherCallException.class);
	}

	@ParameterizedTest(name = "WMO {0} → {1}")
	@CsvSource({"0, SUNNY", "1, SUNNY", "3, CLOUDY", "45, CLOUDY", "53, RAINY", "80, RAINY", "95, RAINY",
			"71, SNOWY", "86, SNOWY"})
	@DisplayName("WMO 날씨 코드를 맑음, 흐림, 비, 눈으로 나눈다")
	void weatherType(int code, WeatherType type) {
		assertThat(WeatherType.fromWmoCode(code)).isEqualTo(type);
	}

	private static void respond(HttpExchange exchange, int status, String body) throws IOException {
		byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
		exchange.getResponseHeaders().add("Content-Type", "application/json");
		exchange.sendResponseHeaders(status, bytes.length);
		try (OutputStream os = exchange.getResponseBody()) {
			os.write(bytes);
		}
	}
}
