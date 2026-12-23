package com.onestep.server.domain.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.onestep.server.infra.ai.AiCallException;
import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.infra.ai.dto.AiDialogue;
import com.onestep.server.infra.ai.dto.AiSafety;
import com.onestep.server.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

class GameAnswerTest extends IntegrationTest {

	@MockitoBean
	private AiClient aiClient;

	private Long memberId;
	private Long childId;

	@BeforeEach
	void setUp() {
		memberId = testData.insertMember("answer@onestep.com");
		childId = testData.insertChild(memberId);
	}

	@Test
	@DisplayName("정답을 고르면 칭찬과 다음 턴을 받는다")
	void correct() throws Exception {
		Long sessionId = startSession();
		given(aiClient.nextTurn(anyLong(), any())).willReturn(new AiDialogue.NextTurnResponse(
				1, "맞아! 속상해서 화가 났어.", secondTurn(), false, false, 4500));

		answer(sessionId, "{\"turnNo\": 1, \"choiceIndex\": 1, \"responseLatencyMs\": 3800}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.result").value("CORRECT"))
				.andExpect(jsonPath("$.result.npcReaction").value("맞아! 속상해서 화가 났어."))
				.andExpect(jsonPath("$.result.nextTurn.turnNo").value(2))
				.andExpect(jsonPath("$.result.nextTurn.choices[0].isCorrect").doesNotExist());

		assertThat(countAnswers(sessionId, "is_correct = TRUE AND a.response_latency_ms = 3800")).isEqualTo(1);
	}

	@Test
	@DisplayName("오답을 고르면 힌트를 받고 같은 턴에 머문다")
	void wrong() throws Exception {
		Long sessionId = startSession();
		given(aiClient.refine(anyLong(), any())).willReturn(new AiDialogue.RefineResponse(
				1, false, null, null, "웃고 있지는 않아. 눈썹을 다시 볼래?", false, true));

		answer(sessionId, "{\"turnNo\": 1, \"choiceIndex\": 2}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.result").value("RETRY"))
				.andExpect(jsonPath("$.result.highlightCorrectChoice").value(false))
				.andExpect(jsonPath("$.result.correctChoiceIndex").doesNotExist())
				.andExpect(jsonPath("$.result.nextTurn").doesNotExist());

		assertThat(countAnswers(sessionId, "is_correct = FALSE")).isEqualTo(1);
	}

	@Test
	@DisplayName("정답을 강조할 때는 정답 선택지 번호를 함께 준다")
	void highlight() throws Exception {
		Long sessionId = startSession();
		given(aiClient.refine(anyLong(), any())).willReturn(new AiDialogue.RefineResponse(
				1, false, null, null, "눈썹을 다시 볼래?", true, true));

		answer(sessionId, "{\"turnNo\": 1, \"choiceIndex\": 2}").andExpect(status().isOk());
		answer(sessionId, "{\"turnNo\": 1, \"choiceIndex\": 2}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.highlightCorrectChoice").value(true))
				.andExpect(jsonPath("$.result.correctChoiceIndex").value(1));
	}

	@Test
	@DisplayName("세션을 조회하면 지금 턴을 정답 없이 받는다")
	void getSession() throws Exception {
		Long sessionId = startSession();
		given(aiClient.nextTurn(anyLong(), any())).willReturn(new AiDialogue.NextTurnResponse(
				1, "맞아!", secondTurn(), false, false, 4500));
		answer(sessionId, "{\"turnNo\": 1, \"choiceIndex\": 1}").andExpect(status().isOk());

		mockMvc.perform(get("/api/game/sessions/{id}", sessionId)
						.header(HttpHeaders.AUTHORIZATION, memberToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.status").value("CHAT"))
				.andExpect(jsonPath("$.result.commLevel").value(2))
				.andExpect(jsonPath("$.result.turn.turnNo").value(2))
				.andExpect(jsonPath("$.result.turn.choices[0].isCorrect").doesNotExist())
				.andExpect(jsonPath("$.result.videoLetterAttemptCount").value(0))
				.andExpect(jsonPath("$.result.videoLetterFinished").value(false));
	}

	@Test
	@DisplayName("다른 회원의 세션은 조회할 수 없다")
	void getOtherSession() throws Exception {
		Long sessionId = startSession();
		Long otherId = testData.insertMember("other-session@onestep.com");

		mockMvc.perform(get("/api/game/sessions/{id}", sessionId)
						.header(HttpHeaders.AUTHORIZATION, memberToken(otherId)))
				.andExpect(status().isForbidden());
	}

	@Test
	@DisplayName("기본 콘텐츠로 시작한 세션은 AI를 부르지 않고 기본 콘텐츠의 다음 턴을 준다")
	void fallback() throws Exception {
		given(aiClient.createDraft(any())).willThrow(new AiCallException());
		startRequest();
		Long sessionId = latestSessionId();

		answer(sessionId, "{\"turnNo\": 1, \"choiceIndex\": 1}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.result").value("CORRECT"))
				.andExpect(jsonPath("$.result.nextTurn.npcLine").value("내가 오늘 혼자서 그네를 높이 탔는데 왜 기쁠까?"));

		verify(aiClient, never()).nextTurn(anyLong(), any());
	}

	@Test
	@DisplayName("기본 콘텐츠도 아이의 의사소통 수준에 맞는 대사로 끝까지 이어진다")
	void fallbackByCommLevel() throws Exception {
		given(aiClient.createDraft(any())).willThrow(new AiCallException());
		testData.jdbc().sql("UPDATE child_profiles SET comm_level = 1 WHERE child_id = :id").param("id", childId).update();
		startRequest();
		Long easy = latestSessionId();
		answer(easy, "{\"turnNo\": 1, \"choiceIndex\": %d}".formatted(correctIndex(easy)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.nextTurn.npcLine").value("맞아, 나 지금 기뻐! 오늘 혼자 그네를 탔거든.\n내가 왜 기쁠까?"));

		testData.jdbc().sql("UPDATE child_profiles SET comm_level = 3 WHERE child_id = :id").param("id", childId).update();
		startRequest();
		Long hard = latestSessionId();
		answer(hard, "{\"turnNo\": 1, \"choiceIndex\": %d}".formatted(correctIndex(hard)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.nextTurn.npcLine").value("맞아, 나 정말 뿌듯해! 사실 어제까지만 해도 무서워서 못 탔는데, 오늘 처음으로 혼자서 그네를 높이 탔거든.\n내가 왜 이렇게 기분이 좋을까?"));
	}

	private int correctIndex(Long sessionId) {
		String choices = testData.jdbc().sql("SELECT choices FROM chat_turns WHERE session_id = :id AND turn_no = 1")
				.param("id", sessionId).query(String.class).single();
		List<Map<String, Object>> parsed = JsonPath.parse(choices).read("$[?(@.isCorrect == true)]");
		return (int) parsed.getFirst().get("index");
	}

	@Test
	@DisplayName("기본 콘텐츠 세션은 1차 오답에 부드러운 말 힌트만 주고 2차 오답부터 직접 힌트와 정답 강조를 준다")
	void fallbackTwoStageHints() throws Exception {
		given(aiClient.createDraft(any())).willThrow(new AiCallException());
		startRequest();
		Long sessionId = latestSessionId();

		answer(sessionId, "{\"turnNo\": 1, \"choiceIndex\": 2}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.result").value("RETRY"))
				.andExpect(jsonPath("$.result.npcReaction").value("나는 울고 있지 않아~ 내 눈이랑 입 모양을 한 번 더 자세히 살펴볼래?"))
				.andExpect(jsonPath("$.result.highlightCorrectChoice").value(false))
				.andExpect(jsonPath("$.result.correctChoiceIndex").doesNotExist());

		answer(sessionId, "{\"turnNo\": 1, \"choiceIndex\": 2}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.result").value("RETRY"))
				.andExpect(jsonPath("$.result.npcReaction").value("내 입이 활짝 웃고 있어! 어떤 기분일까?"))
				.andExpect(jsonPath("$.result.highlightCorrectChoice").value(true))
				.andExpect(jsonPath("$.result.correctChoiceIndex").value(1));

		verify(aiClient, never()).refine(anyLong(), any());
	}

	@Test
	@DisplayName("대화 도중 AI 서버에 닿지 않으면 저장해 둔 같은 주제의 대사로 이어 간다")
	void aiDownMidDialogue() throws Exception {
		Long sessionId = startSession(List.of(secondTurn()));
		given(aiClient.refine(anyLong(), any())).willThrow(new AiCallException());
		given(aiClient.nextTurn(anyLong(), any())).willThrow(new AiCallException());

		answer(sessionId, "{\"turnNo\": 1, \"choiceIndex\": 2}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.result").value("RETRY"))
				.andExpect(jsonPath("$.result.npcReaction").value("웃고 있지는 않아."));
		answer(sessionId, "{\"turnNo\": 1, \"choiceIndex\": 1}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.npcReaction").value("맞아! 속상해서 화가 났어."))
				.andExpect(jsonPath("$.result.nextTurn.npcLine").value(secondTurn().npcLine()));
	}

	@Test
	@DisplayName("오답 반응은 AI 서버의 대사 다듬기를 기다리지 않는다")
	void wrongDoesNotWaitForRefine() throws Exception {
		Long sessionId = startSession();
		CountDownLatch answered = new CountDownLatch(1);
		CompletableFuture<Boolean> refinedAfterAnswer = new CompletableFuture<>();
		given(aiClient.refine(anyLong(), any())).willAnswer(invocation -> {
			refinedAfterAnswer.complete(answered.await(10, TimeUnit.SECONDS));
			return null;
		});

		answer(sessionId, "{\"turnNo\": 1, \"choiceIndex\": 2}").andExpect(status().isOk());
		answered.countDown();

		assertThat(refinedAfterAnswer.get(10, TimeUnit.SECONDS)).isTrue();
	}

	@Test
	@DisplayName("AI 서버가 세션을 잊고 다른 이야기를 주면 저장해 둔 대사를 쓴다")
	void aiForgotSession() throws Exception {
		Long sessionId = startSession(List.of(secondTurn()));
		AiDialogue.Turn unrelated = new AiDialogue.Turn(2, "SITUATION", "나는 왜 그네를 탔을까?", "그네", secondTurn().choices());
		given(aiClient.nextTurn(anyLong(), any())).willReturn(new AiDialogue.NextTurnResponse(
				1, "맞아!", unrelated, false, true, 4500));

		answer(sessionId, "{\"turnNo\": 1, \"choiceIndex\": 1}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.nextTurn.npcLine").value(secondTurn().npcLine()));
	}

	@Test
	@DisplayName("위험한 자유 발화는 막고 보호자 알림을 남긴다")
	void blocked() throws Exception {
		Long sessionId = startSession();
		given(aiClient.checkSafety(any())).willReturn(new AiSafety.Response(
				true, "SELF_HARM", "지금 마음이 많이 힘들구나.", true, "RULE", "SELF_HARM_RULE"));

		answer(sessionId, "{\"turnNo\": 1, \"choiceIndex\": 1, \"freeText\": \"죽고 싶어\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.result").value("BLOCKED"))
				.andExpect(jsonPath("$.result.stabilizingMessage").value("지금 마음이 많이 힘들구나."));

		Integer alerts = testData.jdbc().sql("SELECT COUNT(*) FROM guardian_alerts WHERE session_id = :id")
				.param("id", sessionId).query(Integer.class).single();
		assertThat(alerts).isEqualTo(1);
	}

	@Test
	@DisplayName("아직 나오지 않은 턴에 답하면 409")
	void futureTurn() throws Exception {
		Long sessionId = startSession();

		answer(sessionId, "{\"turnNo\": 2, \"choiceIndex\": 1}")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("INVALID_STATUS"));
	}

	private Long startSession() throws Exception {
		return startSession(null);
	}

	private Long startSession(List<AiDialogue.Turn> backupTurns) throws Exception {
		given(aiClient.createDraft(any())).willReturn(new AiDialogue.DraftResponse(
				null, 3L, "미끄럼틀 새치기", null, "ANGRY", "함께 화내주기", GameStartTest.firstTurn(), false, null, "요약",
				backupTurns));
		startRequest();
		return latestSessionId();
	}

	private void startRequest() throws Exception {
		mockMvc.perform(post("/api/game/sessions").header(HttpHeaders.AUTHORIZATION, memberToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"childId\": %d, \"placeId\": 1}".formatted(childId)))
				.andExpect(status().isCreated());
	}

	private Long latestSessionId() {
		return testData.jdbc().sql("SELECT MAX(session_id) FROM learning_sessions WHERE child_id = :childId")
				.param("childId", childId).query(Long.class).single();
	}

	private ResultActions answer(Long sessionId, String body) throws Exception {
		return mockMvc.perform(post("/api/game/sessions/{id}/answers", sessionId)
				.header(HttpHeaders.AUTHORIZATION, memberToken(memberId))
				.contentType(MediaType.APPLICATION_JSON)
				.content(body));
	}

	private int countAnswers(Long sessionId, String condition) {
		return testData.jdbc().sql("""
						SELECT COUNT(*) FROM chat_answers a JOIN chat_turns t ON t.turn_id = a.turn_id
						WHERE t.session_id = :id AND a.""" + condition)
				.param("id", sessionId).query(Integer.class).single();
	}

	private static AiDialogue.Turn secondTurn() {
		return new AiDialogue.Turn(2, "SITUATION", "친구가 줄을 새치기했어. 왜 화가 났을까?", "줄을 서 있었어.", List.of(
				new AiDialogue.Choice(1, "새치기해서", "🚶", true, false, "COOPERATIVE", null, "응!"),
				new AiDialogue.Choice(2, "배고파서", "🍚", false, false, "DISTRACTOR", null, "아니야~"),
				new AiDialogue.Choice(3, "잘 모르겠어", "🤔", false, true, "HELP_REQUEST", null, "다시 볼까?")));
	}
}
