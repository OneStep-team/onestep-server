package com.onestep.server.domain.topic;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class TopicReadTest extends IntegrationTest {

	private Long memberId;
	private Long otherMemberId;

	@BeforeEach
	void setUp() {
		memberId = testData.insertMember("topic@onestep.com");
		otherMemberId = testData.insertMember("other-topic@onestep.com");
	}

	@Test
	@DisplayName("장소 목록에 NPC 이름이 함께 나온다")
	void places() throws Exception {
		mockMvc.perform(get("/api/places").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result[0].code").value("PLAYGROUND"))
				.andExpect(jsonPath("$.result[0].npcName").value("민수"));
	}

	@Test
	@DisplayName("목록에는 기본 주제와 내 커스텀만 나오고, 남의 커스텀과 삭제된 주제는 없다")
	void list() throws Exception {
		testData.insertTopic(memberId, "내 주제");
		testData.insertTopic(otherMemberId, "남의 주제");
		Long deletedId = testData.insertTopic(memberId, "지운 주제");
		testData.deleteTopic(deletedId);

		mockMvc.perform(get("/api/topics").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result[*].title").value(hasItem("생일 케이크 사는 날")))
				.andExpect(jsonPath("$.result[*].title").value(hasItem("내 주제")))
				.andExpect(jsonPath("$.result[*].title").value(not(hasItem("남의 주제"))))
				.andExpect(jsonPath("$.result[*].title").value(not(hasItem("지운 주제"))));
	}

	@Test
	@DisplayName("기본 주제는 editable false, 내 주제는 editable true다")
	void editable() throws Exception {
		Long myTopicId = testData.insertTopic(memberId, "내 주제");

		mockMvc.perform(get("/api/topics/1").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.isDefault").value(true))
				.andExpect(jsonPath("$.result.editable").value(false));
		mockMvc.perform(get("/api/topics/{id}", myTopicId).header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.place.name").value("빵집"))
				.andExpect(jsonPath("$.result.authorName").value("김보호"))
				.andExpect(jsonPath("$.result.editable").value(true));
	}

	@Test
	@DisplayName("삭제된 주제와 남의 주제 상세는 404다")
	void notFound() throws Exception {
		Long deletedId = testData.insertTopic(memberId, "지운 주제");
		testData.deleteTopic(deletedId);
		Long otherTopicId = testData.insertTopic(otherMemberId, "남의 주제");

		mockMvc.perform(get("/api/topics/{id}", deletedId).header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/topics/{id}", otherTopicId).header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isNotFound());
	}
}
