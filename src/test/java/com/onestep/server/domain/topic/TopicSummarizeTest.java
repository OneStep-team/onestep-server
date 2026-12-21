package com.onestep.server.domain.topic;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.infra.ai.AiCallException;
import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.infra.ai.dto.AiTopic;
import com.onestep.server.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class TopicSummarizeTest extends IntegrationTest {

	private static final String BODY = """
			{ "placeId": 1, "rawGuardianPrompt": "친구들이 미끄럼틀 줄에 자꾸 새치기해서 화가 나요", "preferredEmotion": "ANGRY" }
			""";

	@MockitoBean
	private AiClient aiClient;

	private Long memberId;

	@BeforeEach
	void setUp() {
		memberId = testData.insertMember("summarize@onestep.com");
	}

	@Test
	@DisplayName("보호자가 쓴 내용을 AI가 연습 주제 초안으로 정리해 준다")
	void summarize() throws Exception {
		given(aiClient.summarizeTopic(any())).willReturn(new AiTopic.SummarizeResponse(
				"미끄럼틀 줄 서기", "ANGRY", "놀이터에서 친구가 새치기한 상황", "함께 화내주기", 2, false, false, null));

		mockMvc.perform(post("/api/topics/summarize").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content(BODY))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.title").value("미끄럼틀 줄 서기"))
				.andExpect(jsonPath("$.result.targetSkill").value("함께 화내주기"))
				.andExpect(jsonPath("$.result.blocked").value(false));
	}

	@Test
	@DisplayName("AI 서버가 응답하지 않으면 503")
	void aiUnavailable() throws Exception {
		given(aiClient.summarizeTopic(any())).willThrow(new AiCallException());

		mockMvc.perform(post("/api/topics/summarize").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content(BODY))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.code").value("AI_UNAVAILABLE"));
	}

	@Test
	@DisplayName("자유 메모 없이 장소·감정·선호 기술만으로도 초안과 미리 보기를 생성한다")
	void summarizeWithoutMemoReturnsPreviewAndCoachingTip() throws Exception {
		AiTopic.FirstTurnPreview preview = new AiTopic.FirstTurnPreview(
				"어떡해, 좋아하는 빵을 떨어뜨렸어.",
				java.util.List.of(
						new AiTopic.PreviewChoice("속상했겠다, 같이 정리할까?", true),
						new AiTopic.PreviewChoice("왜 조심 안 했어?", false),
						new AiTopic.PreviewChoice("잘 모르겠어", false)));
		given(aiClient.summarizeTopic(any())).willReturn(new AiTopic.SummarizeResponse(
				"지유가 빵을 떨어뜨렸어요", "SAD", "빵집에서 지유가 아끼던 빵을 떨어뜨린 상황",
				"위로하기", 2, false, false, null, preview, "5초 정도 기다려 주세요."));

		String emptyMemoBody = """
				{ "placeId": 2, "rawGuardianPrompt": "", "preferredEmotion": "SAD", "preferredSkill": "위로하기", "preferredDifficulty": 2, "excludeTitles": ["이전 주제"] }
				""";

		mockMvc.perform(post("/api/topics/summarize").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content(emptyMemoBody))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.title").value("지유가 빵을 떨어뜨렸어요"))
				.andExpect(jsonPath("$.result.targetSkill").value("위로하기"))
				.andExpect(jsonPath("$.result.difficulty").value(2))
				.andExpect(jsonPath("$.result.firstTurnPreview.npcLine").value("어떡해, 좋아하는 빵을 떨어뜨렸어."))
				.andExpect(jsonPath("$.result.firstTurnPreview.choices[0].recommended").value(true))
				.andExpect(jsonPath("$.result.coachingTip").value("5초 정도 기다려 주세요."));
	}
}
