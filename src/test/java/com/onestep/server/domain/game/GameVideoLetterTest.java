package com.onestep.server.domain.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.infra.ai.dto.AiVideoLetter;
import com.onestep.server.support.IntegrationTest;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

class GameVideoLetterTest extends IntegrationTest {

	private static final String CLOSING_CHOICES = """
			[{"index":1,"text":"영상편지 보내기","emoji":"📹","isCorrect":null,"isUnknown":false,"choiceType":"COOPERATIVE","closingChoice":"VIDEO_LETTER","npcReaction":"좋아!"},
			 {"index":2,"text":"종료","emoji":"👋","isCorrect":null,"isUnknown":false,"choiceType":"POLITE_REFUSAL","closingChoice":"QUIT","npcReaction":"또 만나자!"}]
			""";

	@MockitoBean
	private AiClient aiClient;

	private Long memberId;
	private Long childId;
	private Long sessionId;

	@BeforeEach
	void setUp() {
		memberId = testData.insertMember("letter@onestep.com");
		childId = testData.insertChild(memberId);
		sessionId = testData.insertSession(childId, 6L, "CHAT");
		testData.jdbc().sql("""
						INSERT INTO chat_turns (session_id, turn_no, turn_role, npc_line, choices)
						VALUES (:sessionId, 4, 'CLOSING', '이제 얼굴을 보면서 연습해 볼까?', :choices)
						""")
				.param("sessionId", sessionId)
				.param("choices", CLOSING_CHOICES)
				.update();
	}

	@Test
	@DisplayName("종료를 고르면 세션이 끝난다")
	void quit() throws Exception {
		closing("QUIT")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.status").value("DONE"));

		assertThat(sessionStatus()).isEqualTo("DONE");
	}

	@Test
	@DisplayName("영상편지를 고르면 인사 음성을 받고 READY가 된다")
	void videoLetter() throws Exception {
		given(aiClient.prepareVideoLetter(anyLong(), any())).willReturn(new AiVideoLetter.PrepareResponse(
				sessionId, "하늘아, 같이 연습해 보자!", "SUQz", "힌트", "잘했어!", "audio/mpeg", null, true));

		closing("VIDEO_LETTER")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.status").value("READY"))
				.andExpect(jsonPath("$.result.greetingText").value("하늘아, 같이 연습해 보자!"));

		assertThat(sessionStatus()).isEqualTo("READY");
	}

	@Test
	@DisplayName("영상편지 선택을 다시 보내면 답을 또 저장하지 않고 인사를 다시 준다")
	void videoLetterAgain() throws Exception {
		given(aiClient.prepareVideoLetter(anyLong(), any())).willReturn(new AiVideoLetter.PrepareResponse(
				sessionId, "하늘아, 같이 연습해 보자!", "SUQz", "힌트", "잘했어!", "audio/mpeg", null, true));

		closing("VIDEO_LETTER").andExpect(status().isOk());
		closing("VIDEO_LETTER")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.greetingText").value("하늘아, 같이 연습해 보자!"));

		Integer answers = testData.jdbc().sql("""
						SELECT COUNT(*) FROM chat_answers a JOIN chat_turns t ON t.turn_id = a.turn_id
						WHERE t.session_id = :id
						""")
				.param("id", sessionId).query(Integer.class).single();
		assertThat(answers).isEqualTo(1);
	}

	@Test
	@DisplayName("기회 3번을 다 쓴 세션은 조회하면 끝난 것으로 나온다")
	void finishedAfterThreeAttempts() throws Exception {
		updateStatus("CALL");
		insertAttempt(1, null);
		insertAttempt(2, null);
		insertAttempt(3, null);

		mockMvc.perform(get("/api/game/sessions/{id}", sessionId)
						.header(HttpHeaders.AUTHORIZATION, memberToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.status").value("CALL"))
				.andExpect(jsonPath("$.result.videoLetterAttemptCount").value(3))
				.andExpect(jsonPath("$.result.videoLetterRemainingChances").value(0))
				.andExpect(jsonPath("$.result.videoLetterFinished").value(true));
	}

	@ParameterizedTest(name = "{0}")
	@ValueSource(strings = {"NO_RESPONSE", "NO_FACE"})
	@DisplayName("AI가 예외로 판정한 시도는 몇 번이든 기회에서 빼지 않는다")
	void exceptionKeepsChances(String exceptionType) throws Exception {
		updateStatus("CALL");
		insertAttempt(1, null);
		insertAttempt(2, exceptionType);
		insertAttempt(3, exceptionType);
		given(aiClient.evaluateVideoLetter(any())).willReturn(exception(exceptionType));

		submit("{\"detectedEmotion\":\"NEUTRAL\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.attemptNo").value(4))
				.andExpect(jsonPath("$.result.remainingChances").value(2))
				.andExpect(jsonPath("$.result.finished").value(false));

		ArgumentCaptor<AiVideoLetter.EvaluateRequest> captor = ArgumentCaptor.forClass(AiVideoLetter.EvaluateRequest.class);
		then(aiClient).should().evaluateVideoLetter(captor.capture());
		assertThat(captor.getValue().attemptNo()).isEqualTo(2);
	}

	@Test
	@DisplayName("예외가 섞여 있어도 3번째로 틀리면 종료 요청이 없어도 세션이 끝나고 리포트가 만들어진다")
	void finishedAfterThirdWrong() throws Exception {
		updateStatus("CALL");
		insertAttempt(1, null);
		insertAttempt(2, "NO_RESPONSE");
		insertAttempt(3, null);
		insertAttempt(4, "NO_FACE");
		given(aiClient.evaluateVideoLetter(any())).willReturn(evaluation(false, "BOTH_MISMATCH"));

		submit("{\"detectedEmotion\":\"NEUTRAL\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.remainingChances").value(0))
				.andExpect(jsonPath("$.result.finished").value(true));

		ArgumentCaptor<AiVideoLetter.EvaluateRequest> captor = ArgumentCaptor.forClass(AiVideoLetter.EvaluateRequest.class);
		then(aiClient).should().evaluateVideoLetter(captor.capture());
		assertThat(captor.getValue().attemptNo()).isEqualTo(3);
		assertThat(captor.getValue().isGuided()).isTrue();
		assertThat(sessionStatus()).isEqualTo("DONE");
		assertThat(testData.jdbc().sql("SELECT status FROM guardian_reports WHERE session_id = :id")
				.param("id", sessionId).query(String.class).single()).isEqualTo("GENERATING");

		submit("{\"detectedEmotion\":\"NEUTRAL\"}").andExpect(status().isConflict());
	}

	@Test
	@DisplayName("표정 코칭 음성은 친구별로 받아 다시 쓴다")
	void coachingPackByNpc() throws Exception {
		Long playgroundSessionId = testData.insertSession(childId, 1L, "READY");
		given(aiClient.getCoachingPack("지유")).willReturn(List.of(
				new AiVideoLetter.FeedbackAudio("EXPRESSION_COACHING", "활짝 웃어 볼까?", "SklZVQ==", "audio/mpeg")));
		given(aiClient.getCoachingPack("민수")).willReturn(List.of(
				new AiVideoLetter.FeedbackAudio("EXPRESSION_COACHING", "활짝 웃어 볼까?", "TUlOU1U=", "audio/mpeg")));

		for (int i = 0; i < 2; i++) {
			coachingPack(sessionId).andExpect(jsonPath("$.result[0].audioBase64").value("SklZVQ=="));
			coachingPack(playgroundSessionId).andExpect(jsonPath("$.result[0].audioBase64").value("TUlOU1U="));
		}

		then(aiClient).should(times(1)).getCoachingPack("지유");
		then(aiClient).should(times(1)).getCoachingPack("민수");
	}

	@Test
	@DisplayName("녹음과 수치를 보내면 AI 판정을 받고 시도 기록이 남는다")
	void submitWithAudio() throws Exception {
		updateStatus("READY");
		given(aiClient.evaluateVideoLetterAudio(any(), any(), anyString(), anyString()))
				.willReturn(evaluation(false, "BOTH_MISMATCH"));

		mockMvc.perform(multipart("/api/game/sessions/{id}/video-letters", sessionId)
						.file(metadata("{\"detectedEmotion\":\"NEUTRAL\",\"confidence\":0.71,\"eyeContactRatio\":74.0,\"isExpressionOk\":false,\"speechStartLatencyMs\":1200,\"lowVolumeDetected\":true}"))
						.file(new MockMultipartFile("audio", "speech.webm", "audio/webm", new byte[] {1, 2, 3}))
						.header(HttpHeaders.AUTHORIZATION, memberToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.attemptNo").value(1))
				.andExpect(jsonPath("$.result.isSuccess").value(false))
				.andExpect(jsonPath("$.result.remainingChances").value(2))
				.andExpect(jsonPath("$.result.finished").value(false));

		assertThat(sessionStatus()).isEqualTo("CALL");
		Integer attempts = testData.jdbc().sql("SELECT COUNT(*) FROM video_letter_attempts WHERE session_id = :id")
				.param("id", sessionId).query(Integer.class).single();
		assertThat(attempts).isEqualTo(1);
		Integer latency = testData.jdbc()
				.sql("SELECT speech_start_latency_ms FROM video_letter_attempts WHERE session_id = :id AND is_low_volume")
				.param("id", sessionId).query(Integer.class).single();
		assertThat(latency).isEqualTo(1200);
	}

	@Test
	@DisplayName("녹음 없이(무응답) 보내면 JSON 판정을 쓴다")
	void submitWithoutAudio() throws Exception {
		updateStatus("CALL");
		given(aiClient.evaluateVideoLetter(any())).willReturn(exception("NO_RESPONSE"));

		mockMvc.perform(multipart("/api/game/sessions/{id}/video-letters", sessionId)
						.file(metadata("{\"exceptionType\":\"NO_RESPONSE\"}"))
						.header(HttpHeaders.AUTHORIZATION, memberToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.failureReason").value("NO_RESPONSE"));
	}

	@ParameterizedTest(name = "직전 2번째 시도 예외 {0} → isGuided {1}")
	@CsvSource(value = {"NONE, true", "NO_FACE, false", "NO_RESPONSE, true"})
	@DisplayName("2번째 시도에서 얼굴이 안 잡혔으면 3번째 시도를 모범 답안 시도로 보지 않는다")
	void guidedAfterSecondAttempt(String exceptionType, boolean guided) throws Exception {
		updateStatus("CALL");
		insertAttempt(1, null);
		insertAttempt(2, "NONE".equals(exceptionType) ? null : exceptionType);
		given(aiClient.evaluateVideoLetter(any())).willReturn(evaluation(false, "BOTH_MISMATCH"));

		mockMvc.perform(multipart("/api/game/sessions/{id}/video-letters", sessionId)
						.file(metadata("{\"detectedEmotion\":\"NEUTRAL\"}"))
						.header(HttpHeaders.AUTHORIZATION, memberToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.attemptNo").value(3));

		ArgumentCaptor<AiVideoLetter.EvaluateRequest> captor = ArgumentCaptor.forClass(AiVideoLetter.EvaluateRequest.class);
		then(aiClient).should().evaluateVideoLetter(captor.capture());
		assertThat(captor.getValue().isGuided()).isEqualTo(guided);
	}

	@Test
	@DisplayName("대화 중(CHAT)에는 영상편지를 보낼 수 없다")
	void submitBeforeReady() throws Exception {
		mockMvc.perform(multipart("/api/game/sessions/{id}/video-letters", sessionId)
						.file(metadata("{}"))
						.header(HttpHeaders.AUTHORIZATION, memberToken(memberId)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("INVALID_STATUS"));
	}

	private ResultActions submit(String json) throws Exception {
		return mockMvc.perform(multipart("/api/game/sessions/{id}/video-letters", sessionId)
				.file(metadata(json))
				.header(HttpHeaders.AUTHORIZATION, memberToken(memberId)));
	}

	private ResultActions coachingPack(Long sessionId) throws Exception {
		return mockMvc.perform(get("/api/game/sessions/{id}/coaching-pack", sessionId)
						.header(HttpHeaders.AUTHORIZATION, memberToken(memberId)))
				.andExpect(status().isOk());
	}

	private ResultActions closing(String choice) throws Exception {
		return mockMvc.perform(post("/api/game/sessions/{id}/closing", sessionId)
				.header(HttpHeaders.AUTHORIZATION, memberToken(memberId))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"choice\": \"%s\"}".formatted(choice)));
	}

	private static MockMultipartFile metadata(String json) {
		return new MockMultipartFile("metadata", "", MediaType.APPLICATION_JSON_VALUE,
				json.getBytes(StandardCharsets.UTF_8));
	}

	private void insertAttempt(int attemptNo, String exceptionType) {
		testData.jdbc().sql("""
						INSERT INTO video_letter_attempts (session_id, attempt_no, target_emotion, is_success, exception_type)
						VALUES (:sessionId, :attemptNo, 'HAPPY', FALSE, :exceptionType)
						""")
				.param("sessionId", sessionId)
				.param("attemptNo", attemptNo)
				.param("exceptionType", exceptionType)
				.update();
	}

	private void updateStatus(String status) {
		testData.jdbc().sql("UPDATE learning_sessions SET status = :status WHERE session_id = :id")
				.param("status", status).param("id", sessionId).update();
	}

	private String sessionStatus() {
		return testData.jdbc().sql("SELECT status FROM learning_sessions WHERE session_id = :id")
				.param("id", sessionId).query(String.class).single();
	}

	private static AiVideoLetter.EvaluateResponse exception(String exceptionType) {
		return new AiVideoLetter.EvaluateResponse(1, false, "HAPPY", null, null, null, null, null,
				null, null, null, false, exceptionType, exceptionType, false, null, null,
				"다시 해 볼까?", null, List.of(), false, false, null, null, "EXCEPTION", false);
	}

	private static AiVideoLetter.EvaluateResponse evaluation(boolean success, String failureReason) {
		return new AiVideoLetter.EvaluateResponse(1, false, "HAPPY", "NEUTRAL", 0.71, 0.74, 18.0, 74.0,
				"오늘 급식 뭐야", false, false, success, failureReason, null, false, null, null,
				"입꼬리를 올려 볼까?", "입꼬리를 올려 볼까?", List.of(), false, false, null, null, "LLM", false);
	}
}
