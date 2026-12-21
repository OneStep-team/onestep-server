package com.onestep.server.infra.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onestep.server.infra.ai.dto.AiVideoLetter;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AiClientTest {

	private HttpServer server;
	private AiClient aiClient;
	private String baseUrl;

	@BeforeEach
	void setUp() throws IOException {
		server = HttpServer.create(new InetSocketAddress(0), 0);
		server.start();
		baseUrl = "http://localhost:" + server.getAddress().getPort() + "/api/ai";
		aiClient = new AiClient(new AiProperties(baseUrl, Duration.ofSeconds(1), Duration.ofSeconds(1),
				Duration.ofSeconds(1), null));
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
			respond(exchange, 200,
					"{\"status\":\"UP\",\"mockEnabled\":false,\"apiKeyConfigured\":true,\"timeoutSeconds\":10}");
		});

		assertThatThrownBy(() -> aiClient.health()).isInstanceOf(AiCallException.class);
	}

	@Test
	@DisplayName("코칭 음성은 친구 이름을 보내고 영상편지 제한 시간으로 기다린다")
	void getCoachingPack() {
		AiClient client = new AiClient(new AiProperties(baseUrl, Duration.ofMillis(100), Duration.ofSeconds(3),
				Duration.ofSeconds(1), null));
		AtomicReference<String> query = new AtomicReference<>();
		server.createContext("/api/ai/video-letter/coaching-pack", exchange -> {
			query.set(exchange.getRequestURI().getQuery());
			try {
				Thread.sleep(500);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			respond(exchange, 200, "[{\"kind\":\"EXPRESSION_COACHING\",\"text\":\"웃어 볼까?\",\"audioBase64\":\"SUQz\"}]");
		});

		assertThat(client.getCoachingPack("지유")).hasSize(1);
		assertThat(query.get()).isEqualTo("npcName=지유");
	}

	@Test
	@DisplayName("녹음 파일은 metadata(JSON)와 audio 파트로 나눠 AI 서버에 보낸다")
	void evaluateVideoLetterAudio() {
		AtomicReference<String> requestType = new AtomicReference<>();
		AtomicReference<String> requestBody = new AtomicReference<>();
		server.createContext("/api/ai/video-letter/evaluate-audio", exchange -> {
			requestType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
			requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			respond(exchange, 200, """
					{"attemptNo":1,"isGuided":false,"targetEmotion":"SAD","detectedEmotion":"SAD",
					"speechText":"많이 속상했겠다","isExpressionOk":true,"isSpeechOk":true,"isSuccess":true,
					"failureReason":"NONE","isBlocked":false,"feedbackAudios":[],"playEndingAnimation":true,
					"showModelAnswer":false,"evalTier":"RULE","totalWrongCount":0,"isFallback":false}
					""");
		});
		AiVideoLetter.EvaluateRequest metadata = new AiVideoLetter.EvaluateRequest(35L, 1, false, "지유", "BAKERY", 2,
				"SAD", "다 팔린 초코빵", "초코빵이 다 팔려 속상하다", "위로하기", "SAD", 0.8, 0.9, 64.0, 74.0, true, null,
				null, null, "speech.webm", "audio/webm", true, 2700, 3100, null, null, null, Map.of("SAD", 0.8));

		AiVideoLetter.EvaluateResponse response = aiClient.evaluateVideoLetterAudio(metadata,
				"webm-bytes".getBytes(StandardCharsets.UTF_8), "speech.webm", "audio/webm;codecs=opus");

		assertThat(response.isSuccess()).isTrue();
		assertThat(response.speechText()).isEqualTo("많이 속상했겠다");
		assertThat(requestType.get()).startsWith("multipart/form-data").contains("boundary=");
		assertThat(requestBody.get())
				.contains("name=\"metadata\"", "Content-Type: application/json", "\"sessionId\":35",
						"\"isGuided\":false", "\"topicTitle\":\"다 팔린 초코빵\"")
				.contains("name=\"audio\"", "filename=\"speech.webm\"", "Content-Type: audio/webm;codecs=opus",
						"webm-bytes");
	}

	@Test
	@DisplayName("내부 API 키가 설정되면 X-AI-INTERNAL-KEY 헤더를 보내고 비어 있으면 생략한다")
	void sendsInternalApiKeyWhenConfigured() {
		AtomicReference<String> keyHeader = new AtomicReference<>();
		server.createContext("/api/ai/health", exchange -> {
			keyHeader.set(exchange.getRequestHeaders().getFirst("X-AI-INTERNAL-KEY"));
			respond(exchange, 200,
					"{\"status\":\"UP\",\"mockEnabled\":false,\"apiKeyConfigured\":true,\"timeoutSeconds\":10}");
		});

		AiClient clientWithKey = new AiClient(new AiProperties(baseUrl, Duration.ofSeconds(1), Duration.ofSeconds(1),
				Duration.ofSeconds(1), "secret-internal-key"));
		clientWithKey.health();
		assertThat(keyHeader.get()).isEqualTo("secret-internal-key");

		aiClient.health();
		assertThat(keyHeader.get()).isNull();
	}

	@Test
	@DisplayName("잘못된 오디오 Content-Type은 기본값 audio/webm으로 대체한다")
	void fallsBackToDefaultAudioContentTypeWhenMalformed() {
		AtomicReference<String> requestBody = new AtomicReference<>();
		server.createContext("/api/ai/video-letter/evaluate-audio", exchange -> {
			requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			respond(exchange, 200, """
					{"attemptNo":1,"isGuided":false,"targetEmotion":"HAPPY","detectedEmotion":"HAPPY",
					"speechText":"안녕","isExpressionOk":true,"isSpeechOk":true,"isSuccess":true,
					"failureReason":"NONE","isBlocked":false,"feedbackAudios":[],"playEndingAnimation":true,
					"showModelAnswer":false,"evalTier":"RULE","totalWrongCount":0,"isFallback":false}
					""");
		});
		AiVideoLetter.EvaluateRequest metadata = new AiVideoLetter.EvaluateRequest(1L, 1, false, "민수", "PLAYGROUND", 2,
				"HAPPY", "그네", "그네 타기", "감정 공감", "HAPPY", 0.8, 0.9, 64.0, 74.0, true, null,
				null, null, "speech.webm", "audio/webm", true, 1000, 2000, null, null, null, Map.of("HAPPY", 0.8));

		AiVideoLetter.EvaluateResponse response = aiClient.evaluateVideoLetterAudio(metadata,
				"webm-bytes".getBytes(StandardCharsets.UTF_8), "speech.webm", "invalid;;;type");

		assertThat(response.isSuccess()).isTrue();
		assertThat(requestBody.get()).contains("name=\"audio\"", "Content-Type: audio/webm");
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
