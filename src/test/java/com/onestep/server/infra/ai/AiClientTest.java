package com.onestep.server.infra.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AiClientTest {

	private HttpServer server;
	private AiClient aiClient;

	@BeforeEach
	void setUp() throws IOException {
		server = HttpServer.create(new InetSocketAddress(0), 0);
		server.start();
		String baseUrl = "http://localhost:" + server.getAddress().getPort() + "/api/ai";
		aiClient = new AiClient(new AiProperties(baseUrl, Duration.ofSeconds(1), Duration.ofSeconds(1)));
	}

	@AfterEach
	void tearDown() {
		server.stop(0);
	}

	@Test
	@DisplayName("AI 서버 응답을 받고, 모르는 필드는 무시한다")
	void health() {
		server.createContext("/api/ai/health", exchange -> respond(exchange, 200,
				"{\"status\":\"UP\",\"mockEnabled\":false,\"apiKeyConfigured\":true,\"timeoutSeconds\":10}"));

		assertThat(aiClient.health().status()).isEqualTo("UP");
	}

	@Test
	@DisplayName("AI 서버가 오류를 내면 AI_UNAVAILABLE 예외로 바꾼다")
	void serverError() {
		server.createContext("/api/ai/health", exchange -> respond(exchange, 500,
				"{\"status\":500,\"error\":\"INTERNAL_SERVER_ERROR\",\"message\":\"오류\"}"));

		assertThatThrownBy(() -> aiClient.health()).isInstanceOf(AiCallException.class);
	}

	@Test
	@DisplayName("AI 서버가 제한 시간 안에 답하지 않으면 AI_UNAVAILABLE 예외로 바꾼다")
	void timeout() {
		server.createContext("/api/ai/health", exchange -> {
			try {
				Thread.sleep(2000);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			respond(exchange, 200, "{\"status\":\"UP\"}");
		});

		assertThatThrownBy(() -> aiClient.health()).isInstanceOf(AiCallException.class);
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
