package com.onestep.server.domain.topic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class TopicWriteTest extends IntegrationTest {

	private static final String BODY = """
			{ "placeId": 2, "title": "생일 축하하기", "npcEmotion": "HAPPY", "targetSkill": "감정 공감",
			  "situation": "오늘 지유 생일이라 케이크를 사러 왔다", "difficulty": 1 }
			""";

	private Long memberId;

	@BeforeEach
	void setUp() {
		memberId = testData.insertMember("write@onestep.com");
	}

	@Test
	@DisplayName("연습 주제를 등록하면 201과 topicId를 받고 목록에 나온다")
	void create() throws Exception {
		mockMvc.perform(post("/api/topics").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON).content(BODY))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.result.topicId").isNumber());

		Integer count = testData.jdbc().sql("SELECT COUNT(*) FROM practice_topics WHERE member_id = :id AND is_default = FALSE")
				.param("id", memberId).query(Integer.class).single();
		assertThat(count).isEqualTo(1);
	}

	@Test
	@DisplayName("필수값이 없거나 감정 값이 틀리면 400이다")
	void invalid() throws Exception {
		mockMvc.perform(post("/api/topics").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON).content("{\"placeId\":2}"))
				.andExpect(status().isBadRequest());
		mockMvc.perform(post("/api/topics").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON).content(BODY.replace("HAPPY", "JOY")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_INPUT"));
	}

	@Test
	@DisplayName("내 주제를 수정하면 바뀐 상세를 받는다")
	void update() throws Exception {
		Long topicId = testData.insertTopic(memberId, "원래 제목");

		mockMvc.perform(put("/api/topics/{id}", topicId).header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON).content(BODY))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.title").value("생일 축하하기"));
	}

	@Test
	@DisplayName("기본 주제와 남의 주제는 수정, 삭제할 수 없다")
	void forbidden() throws Exception {
		Long otherTopicId = testData.insertTopic(testData.insertMember("other-write@onestep.com"), "남의 주제");

		mockMvc.perform(put("/api/topics/1").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId))
						.contentType(MediaType.APPLICATION_JSON).content(BODY))
				.andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/topics/1").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/topics/{id}", otherTopicId).header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isForbidden());
	}

	@Test
	@DisplayName("삭제하면 상세는 404지만 그 주제로 한 학습 세션 기록은 남는다")
	void delete_keepsSessions() throws Exception {
		Long topicId = testData.insertTopic(memberId, "지울 주제");
		Long sessionId = testData.insertSession(testData.insertChild(memberId), topicId);

		mockMvc.perform(delete("/api/topics/{id}", topicId).header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/topics/{id}", topicId).header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isNotFound());
		Integer sessions = testData.jdbc().sql("SELECT COUNT(*) FROM learning_sessions WHERE session_id = :id")
				.param("id", sessionId).query(Integer.class).single();
		assertThat(sessions).isEqualTo(1);
	}
}
