package com.onestep.server.infra.ai;

import com.onestep.server.infra.ai.dto.AiDialogue;
import com.onestep.server.infra.ai.dto.AiHealth;
import com.onestep.server.infra.ai.dto.AiReport;
import com.onestep.server.infra.ai.dto.AiSafety;
import com.onestep.server.infra.ai.dto.AiTopic;
import com.onestep.server.infra.ai.dto.AiVideoLetter;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
public class AiClient {

	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
	private static final String INTERNAL_API_KEY_HEADER = "X-AI-INTERNAL-KEY";
	private static final MediaType DEFAULT_AUDIO_MEDIA_TYPE = MediaType.parseMediaType("audio/webm");

	private final RestClient restClient;
	private final RestClient videoLetterRestClient;
	private final RestClient reportRestClient;

	public AiClient(AiProperties properties) {
		this.restClient = createRestClient(properties.baseUrl(), properties.timeout(), properties.internalApiKey());
		this.videoLetterRestClient = createRestClient(properties.baseUrl(), properties.videoLetterTimeout(),
				properties.internalApiKey());
		this.reportRestClient = createRestClient(properties.baseUrl(), properties.reportTimeout(),
				properties.internalApiKey());
	}

	public AiHealth health() {
		return call("health", () -> restClient.get()
				.uri("/health")
				.retrieve()
				.body(AiHealth.class));
	}

	public AiSafety.Response checkSafety(AiSafety.Request request) {
		return call("safety/check", () -> restClient.post()
				.uri("/safety/check")
				.body(request)
				.retrieve()
				.body(AiSafety.Response.class));
	}

	public AiTopic.SummarizeResponse summarizeTopic(AiTopic.SummarizeRequest request) {
		return call("topics/summarize", () -> restClient.post()
				.uri("/topics/summarize")
				.body(request)
				.retrieve()
				.body(AiTopic.SummarizeResponse.class));
	}

	public AiDialogue.DraftResponse createDraft(AiDialogue.DraftRequest request) {
		return call("dialogue/draft", () -> restClient.post()
				.uri("/dialogue/sessions/draft")
				.body(request)
				.retrieve()
				.body(AiDialogue.DraftResponse.class));
	}

	public AiDialogue.RefineResponse refine(Long sessionId, AiDialogue.RefineRequest request) {
		return call("dialogue/refine", () -> restClient.post()
				.uri("/dialogue/sessions/{sessionId}/refine", sessionId)
				.body(request)
				.retrieve()
				.body(AiDialogue.RefineResponse.class));
	}

	public AiDialogue.NextTurnResponse nextTurn(Long sessionId, AiDialogue.NextTurnRequest request) {
		return call("dialogue/next-turn", () -> restClient.post()
				.uri("/dialogue/sessions/{sessionId}/next-turn", sessionId)
				.body(request)
				.retrieve()
				.body(AiDialogue.NextTurnResponse.class));
	}

	public void deleteDraft(Long sessionId) {
		call("dialogue/draft delete", () -> restClient.delete()
				.uri("/dialogue/sessions/{sessionId}/draft", sessionId)
				.retrieve()
				.toBodilessEntity());
	}

	public AiVideoLetter.PrepareResponse prepareVideoLetter(Long sessionId, AiVideoLetter.PrepareRequest request) {
		return call("video-letter/prepare", () -> videoLetterRestClient.post()
				.uri("/video-letter/sessions/{sessionId}/prepare", sessionId)
				.body(request)
				.retrieve()
				.body(AiVideoLetter.PrepareResponse.class));
	}

	public List<AiVideoLetter.FeedbackAudio> getCoachingPack(String npcName) {
		return call("video-letter/coaching-pack", () -> videoLetterRestClient.get()
				.uri("/video-letter/coaching-pack?npcName={npcName}", npcName)
				.retrieve()
				.body(new ParameterizedTypeReference<List<AiVideoLetter.FeedbackAudio>>() {
				}));
	}

	public AiVideoLetter.EvaluateResponse evaluateVideoLetter(AiVideoLetter.EvaluateRequest request) {
		return call("video-letter/evaluate", () -> videoLetterRestClient.post()
				.uri("/video-letter/evaluate")
				.body(request)
				.retrieve()
				.body(AiVideoLetter.EvaluateResponse.class));
	}

	public AiVideoLetter.EvaluateResponse evaluateVideoLetterAudio(AiVideoLetter.EvaluateRequest metadata,
			byte[] audio, String filename, String contentType) {
		HttpHeaders metadataHeaders = new HttpHeaders();
		metadataHeaders.setContentType(MediaType.APPLICATION_JSON);
		HttpHeaders audioHeaders = new HttpHeaders();
		audioHeaders.setContentType(parseAudioMediaType(contentType));
		ByteArrayResource audioResource = new ByteArrayResource(audio) {
			@Override
			public String getFilename() {
				return filename;
			}
		};

		MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
		parts.add("metadata", new HttpEntity<>(metadata, metadataHeaders));
		parts.add("audio", new HttpEntity<>(audioResource, audioHeaders));

		return call("video-letter/evaluate-audio", () -> videoLetterRestClient.post()
				.uri("/video-letter/evaluate-audio")
				.contentType(MediaType.MULTIPART_FORM_DATA)
				.body(parts)
				.retrieve()
				.body(AiVideoLetter.EvaluateResponse.class));
	}

	public void deleteVideoLetterCache(Long sessionId) {
		call("video-letter/cache delete", () -> restClient.delete()
				.uri("/video-letter/sessions/{sessionId}/cache", sessionId)
				.retrieve()
				.toBodilessEntity());
	}

	public AiReport.Response generateReport(AiReport.Request request) {
		return call("reports/generate", () -> reportRestClient.post()
				.uri("/reports/generate")
				.body(request)
				.retrieve()
				.body(AiReport.Response.class));
	}

	private <T> T call(String api, Supplier<T> request) {
		try {
			return request.get();
		} catch (RestClientResponseException e) {
			log.warn("AI 호출 실패: {} {} {}", api, e.getStatusCode(), e.getResponseBodyAsString());
			throw new AiCallException();
		} catch (RestClientException e) {
			log.warn("AI 호출 실패: {} {}", api, e.getMessage());
			throw new AiCallException();
		}
	}

	private static MediaType parseAudioMediaType(String contentType) {
		if (contentType == null || contentType.isBlank()) {
			return DEFAULT_AUDIO_MEDIA_TYPE;
		}
		try {
			return MediaType.parseMediaType(contentType);
		} catch (InvalidMediaTypeException e) {
			log.warn("잘못된 오디오 Content-Type, 기본값 사용: {}", contentType);
			return DEFAULT_AUDIO_MEDIA_TYPE;
		}
	}

	private static RestClient createRestClient(String baseUrl, Duration readTimeout, String internalApiKey) {
		HttpClient httpClient = HttpClient.newBuilder()
				.version(HttpClient.Version.HTTP_1_1)
				.connectTimeout(CONNECT_TIMEOUT)
				.build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(readTimeout);
		RestClient.Builder builder = RestClient.builder()
				.baseUrl(baseUrl)
				.requestFactory(requestFactory);
		if (internalApiKey != null && !internalApiKey.isBlank()) {
			builder.defaultHeader(INTERNAL_API_KEY_HEADER, internalApiKey.trim());
		}
		return builder.build();
	}
}
