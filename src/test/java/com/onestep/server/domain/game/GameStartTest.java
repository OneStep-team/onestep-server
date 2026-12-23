package com.onestep.server.domain.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.infra.ai.AiCallException;
import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.infra.ai.dto.AiDialogue;
import com.onestep.server.support.IntegrationTest;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class GameStartTest extends IntegrationTest {

	@MockitoBean
	private AiClient aiClient;

	private Long memberId;
	private Long childId;

	@BeforeEach
	void setUp() {
		memberId = testData.insertMember("game@onestep.com");
		childId = testData.insertChild(memberId);
	}

	@Test
	@DisplayName("아이 토큰(MEMBER)으로 마을 장소와 NPC 목록을 본다")
	void places() throws Exception {
		mockMvc.perform(get("/api/game/places").header(HttpHeaders.AUTHORIZATION, memberToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result[0].code").value("PLAYGROUND"))
				.andExpect(jsonPath("$.result[0].npc.name").value("민수"))
				.andExpect(jsonPath("$.result[0].topics").doesNotExist());
	}

	@Test
	@DisplayName("대화를 시작하면 AI가 고른 주제와 1턴을 받고, 정답 여부는 내려주지 않는다")
	void start() throws Exception {
		given(aiClient.createDraft(any())).willReturn(new AiDialogue.DraftResponse(
				null, 3L, "미끄럼틀 새치기", null, "ANGRY", "함께 화내주기", firstTurn(), false, null, "요약", null));

		mockMvc.perform(post("/api/game/sessions").header(HttpHeaders.AUTHORIZATION, memberToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"childId\": %d, \"placeId\": 1}".formatted(childId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.result.sessionId").isNumber())
				.andExpect(jsonPath("$.result.topicTitle").value("미끄럼틀 새치기"))
				.andExpect(jsonPath("$.result.commLevel").value(2))
				.andExpect(jsonPath("$.result.turn.npcLine").value("내 표정을 보고 어떤 기분일까?"))
				.andExpect(jsonPath("$.result.turn.choices[0].text").value("화났어"))
				.andExpect(jsonPath("$.result.turn.choices[0].isCorrect").doesNotExist())
				.andExpect(jsonPath("$.result.timings.dialogueTransitionDelayMs").value(2500))
				.andExpect(jsonPath("$.result.isFallback").value(false));

		Integer turns = testData.jdbc().sql("""
						SELECT COUNT(*) FROM chat_turns t JOIN learning_sessions s ON s.session_id = t.session_id
						WHERE s.child_id = :childId AND s.topic_id = 3
						""")
				.param("childId", childId).query(Integer.class).single();
		assertThat(turns).isEqualTo(1);
	}

	@Test
	@DisplayName("AI가 만든 주제는 연습 주제로 저장하지 않고 세션에만 남기고, 다음 시작 때 최근 주제로 보낸다")
	void startWithGeneratedTopic() throws Exception {
		given(aiClient.createDraft(any())).willReturn(generatedDraft("모래성이 무너진 날", "SAD"));

		for (int i = 0; i < 2; i++) {
			mockMvc.perform(post("/api/game/sessions").header(HttpHeaders.AUTHORIZATION, memberToken(memberId))
							.contentType(MediaType.APPLICATION_JSON)
							.content("{\"childId\": %d, \"placeId\": 1}".formatted(childId)))
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.result.topicTitle").value("모래성이 무너진 날"))
					.andExpect(jsonPath("$.result.topicEmotion").value("SAD"))
					.andExpect(jsonPath("$.result.isFallback").value(false));
		}

		Integer sessions = testData.jdbc().sql("""
						SELECT COUNT(*) FROM learning_sessions
						WHERE child_id = :childId AND place_id = 1 AND topic_id IS NULL
						  AND topic_situation = '쌓던 모래성이 무너져 속상한 상황' AND target_skill = '위로하기'
						""")
				.param("childId", childId).query(Integer.class).single();
		assertThat(sessions).isEqualTo(2);

		ArgumentCaptor<AiDialogue.DraftRequest> captor = ArgumentCaptor.forClass(AiDialogue.DraftRequest.class);
		then(aiClient).should(times(2)).createDraft(captor.capture());
		assertThat(captor.getAllValues().getFirst().generateTopic()).isTrue();
		assertThat(captor.getAllValues().getFirst().recentTopics()).isEmpty();
		assertThat(captor.getAllValues().getLast().recentTopics())
				.containsExactly(new AiDialogue.RecentTopic("모래성이 무너진 날", "SAD", "위로하기"));
	}

	@Test
	@DisplayName("보호자가 등록한 주제는 AI가 주제를 만들 때 쓰도록 후보로 보낸다")
	void sendCustomTopics() throws Exception {
		Long topicId = testData.insertTopic(memberId, "친구 생일 축하하기");
		testData.deleteTopic(testData.insertTopic(memberId, "지운 주제"));
		testData.insertTopic(testData.insertMember("other-topic@onestep.com"), "남의 주제");
		given(aiClient.createDraft(any())).willReturn(generatedDraft("케이크를 떨어뜨린 날", "SAD"));

		mockMvc.perform(post("/api/game/sessions").header(HttpHeaders.AUTHORIZATION, memberToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"childId\": %d, \"placeId\": 2}".formatted(childId)))
				.andExpect(status().isCreated());

		ArgumentCaptor<AiDialogue.DraftRequest> captor = ArgumentCaptor.forClass(AiDialogue.DraftRequest.class);
		then(aiClient).should().createDraft(captor.capture());
		assertThat(captor.getValue().candidateTopics()).filteredOn(topic -> !topic.isDefault())
				.extracting(AiDialogue.TopicCandidate::topicId).containsExactly(topicId);
	}

	@Test
	@DisplayName("AI가 만든 주제의 감정이 잘못됐으면 장소 기본 콘텐츠로 시작한다")
	void startWithInvalidGeneratedTopic() throws Exception {
		given(aiClient.createDraft(any())).willReturn(generatedDraft("모래성이 무너진 날", "LONELY"));

		mockMvc.perform(post("/api/game/sessions").header(HttpHeaders.AUTHORIZATION, memberToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"childId\": %d, \"placeId\": 1}".formatted(childId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.result.topicTitle").value("그네를 높이 탄 날"))
				.andExpect(jsonPath("$.result.isFallback").value(true));
	}

	@Test
	@DisplayName("AI가 기본 콘텐츠로 대신하면 주제도 기본 콘텐츠에 맞춘다")
	void aiFallback() throws Exception {
		given(aiClient.createDraft(any())).willReturn(new AiDialogue.DraftResponse(
				null, 3L, "미끄럼틀 새치기", null, "ANGRY", "함께 화내주기", firstTurn(), true, null, "요약", null));

		mockMvc.perform(post("/api/game/sessions").header(HttpHeaders.AUTHORIZATION, memberToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"childId\": %d, \"placeId\": 1}".formatted(childId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.result.topicTitle").value("그네를 높이 탄 날"))
				.andExpect(jsonPath("$.result.isFallback").value(true));
	}

	@Test
	@DisplayName("AI 서버가 응답하지 않으면 장소 기본 콘텐츠로 시작한다")
	void fallback() throws Exception {
		given(aiClient.createDraft(any())).willThrow(new AiCallException());

		mockMvc.perform(post("/api/game/sessions").header(HttpHeaders.AUTHORIZATION, memberToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"childId\": %d, \"placeId\": 1}".formatted(childId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.result.topicTitle").value("그네를 높이 탄 날"))
				.andExpect(jsonPath("$.result.turn.npcLine").value("나 오늘 그네를 타서 신났는데 내 표정이 어때 보여?"))
				.andExpect(jsonPath("$.result.isFallback").value(true));
	}

	@Test
	@DisplayName("대화를 시작할 때 아이의 감정 통계와 최근 상황을 AI에 함께 보낸다")
	void sendLearningProfile() throws Exception {
		testData.jdbc().sql("""
						INSERT INTO child_learning_profiles (child_id, completed_session_count, recent_episode_summaries, emotion_stats)
						VALUES (:childId, 2, '["생일 케이크를 샀다"]', '{"HAPPY": {"success": 1, "total": 2}}')
						""")
				.param("childId", childId)
				.update();
		given(aiClient.createDraft(any())).willReturn(new AiDialogue.DraftResponse(
				null, 3L, "미끄럼틀 새치기", null, "ANGRY", "함께 화내주기", firstTurn(), false, null, "요약", null));

		mockMvc.perform(post("/api/game/sessions").header(HttpHeaders.AUTHORIZATION, memberToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"childId\": %d, \"placeId\": 1}".formatted(childId)))
				.andExpect(status().isCreated());

		ArgumentCaptor<AiDialogue.DraftRequest> captor = ArgumentCaptor.forClass(AiDialogue.DraftRequest.class);
		then(aiClient).should().createDraft(captor.capture());
		AiDialogue.ChildProfile profile = captor.getValue().childProfile();
		assertThat(profile.completedSessionCount()).isEqualTo(2);
		assertThat(profile.recentSituations().toString()).contains("생일 케이크를 샀다");
		assertThat(profile.emotionStats().toString()).contains("HAPPY");
	}

	@Test
	@DisplayName("다른 보호자의 아이로는 시작할 수 없다")
	void otherChild() throws Exception {
		Long otherChildId = testData.insertChild(testData.insertMember("other-game@onestep.com"));

		mockMvc.perform(post("/api/game/sessions").header(HttpHeaders.AUTHORIZATION, memberToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"childId\": %d, \"placeId\": 1}".formatted(otherChildId)))
				.andExpect(status().isForbidden());
	}

	private static AiDialogue.DraftResponse generatedDraft(String title, String emotion) {
		return new AiDialogue.DraftResponse(null, null, title, "쌓던 모래성이 무너져 속상한 상황", emotion, "위로하기",
				firstTurn(), false, null, "요약", null);
	}

	@Test
	@DisplayName("첫 시도 정답률이 가장 낮은 연습 기술을 AI에 보낸다")
	void weakestTargetSkill() throws Exception {
		insertPractice("위로하기", false);
		insertPractice("함께 화내주기", true);
		given(aiClient.createDraft(any())).willReturn(new AiDialogue.DraftResponse(
				null, 3L, "미끄럼틀 새치기", null, "ANGRY", "함께 화내주기", firstTurn(), false, null, "요약", null));

		mockMvc.perform(post("/api/game/sessions").header(HttpHeaders.AUTHORIZATION, memberToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"childId\": %d, \"placeId\": 1}".formatted(childId)))
				.andExpect(status().isCreated());

		ArgumentCaptor<AiDialogue.DraftRequest> captor = ArgumentCaptor.forClass(AiDialogue.DraftRequest.class);
		then(aiClient).should().createDraft(captor.capture());
		assertThat(captor.getValue().childProfile().weakestTargetSkill()).isEqualTo("위로하기");
	}

	private void insertPractice(String targetSkill, boolean correct) {
		Long sessionId = testData.insertSession(childId, 1L, "DONE");
		testData.jdbc().sql("UPDATE learning_sessions SET target_skill = :skill WHERE session_id = :id")
				.param("skill", targetSkill).param("id", sessionId).update();
		String[] roles = {"EMOTION", "SITUATION", "REACTION"};
		for (int i = 0; i < roles.length; i++) {
			testData.jdbc().sql("INSERT INTO chat_turns (session_id, turn_no, turn_role, npc_line, choices) VALUES (:id, :no, :role, '대사', '[]')")
					.param("id", sessionId).param("no", i + 1).param("role", roles[i]).update();
			testData.jdbc().sql("""
							INSERT INTO chat_answers (turn_id, attempt_no, answer_text, is_correct)
							SELECT turn_id, 1, '답', :correct FROM chat_turns WHERE session_id = :id AND turn_no = :no
							""")
					.param("correct", correct).param("id", sessionId).param("no", i + 1).update();
		}
	}

	static AiDialogue.Turn firstTurn() {
		return new AiDialogue.Turn(1, "EMOTION", "내 표정을 보고 어떤 기분일까?", "눈썹이 찌푸려져 있어.", List.of(
				new AiDialogue.Choice(1, "화났어", "😠", true, false, "COOPERATIVE", null, "맞아! 속상해서 화가 났어."),
				new AiDialogue.Choice(2, "기뻐", "😄", false, false, "DISTRACTOR", null, "웃고 있지는 않아."),
				new AiDialogue.Choice(3, "잘 모르겠어", "🤔", false, true, "HELP_REQUEST", null, "눈썹을 봐 줄래?")));
	}
}
