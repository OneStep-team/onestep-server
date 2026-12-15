package com.onestep.server.domain.report;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.support.IntegrationTest;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class ReportStatsTest extends IntegrationTest {

	@Test
	@DisplayName("통계 숫자가 손으로 계산한 값과 같다")
	void stats() throws Exception {
		Long memberId = testData.insertMember("stats@onestep.com");
		Long childId = testData.insertChild(memberId);
		Long first = testData.insertSession(childId, 1L);
		Long second = testData.insertSession(childId, 2L);

		testData.insertAttempt(first, 1, "HAPPY", "NEUTRAL", new BigDecimal("40.00"), false);
		testData.insertAttempt(first, 2, "HAPPY", "HAPPY", new BigDecimal("60.00"), true);
		testData.insertAttempt(second, 1, "SAD", "NEUTRAL", new BigDecimal("80.00"), false);

		Long emotion1 = testData.insertTurn(first, 1, "EMOTION");
		testData.insertAnswer(emotion1, 1, true, false);
		Long emotion2 = testData.insertTurn(second, 1, "EMOTION");
		testData.insertAnswer(emotion2, 1, false, false);
		testData.insertAnswer(emotion2, 2, true, false);
		Long situation = testData.insertTurn(first, 2, "SITUATION");
		testData.insertAnswer(situation, 1, false, true);

		mockMvc.perform(get("/api/reports/stats").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.emotionSuccessRates[0].emotion").value("HAPPY"))
				.andExpect(jsonPath("$.result.emotionSuccessRates[0].rate").value(50.0))
				.andExpect(jsonPath("$.result.emotionSuccessRates[1].emotion").value("SAD"))
				.andExpect(jsonPath("$.result.emotionSuccessRates[1].rate").value(0.0))
				.andExpect(jsonPath("$.result.confusions[0].detected").value("NEUTRAL"))
				.andExpect(jsonPath("$.result.confusions[0].count").value(1))
				.andExpect(jsonPath("$.result.confusions.length()").value(2))
				.andExpect(jsonPath("$.result.eyeContactAvg").value(60.0))
				.andExpect(jsonPath("$.result.turnAccuracy.emotion").value(50.0))
				.andExpect(jsonPath("$.result.turnAccuracy.situation").value(0.0))
				.andExpect(jsonPath("$.result.turnAccuracy.reaction").value(0.0))
				.andExpect(jsonPath("$.result.unknownCount").value(1));
	}

	@Test
	@DisplayName("학습 기록이 없으면 빈 배열과 0을 준다")
	void empty() throws Exception {
		Long memberId = testData.insertMember("empty@onestep.com");
		testData.insertChild(memberId);

		mockMvc.perform(get("/api/reports/stats").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.emotionSuccessRates").isEmpty())
				.andExpect(jsonPath("$.result.confusions").isEmpty())
				.andExpect(jsonPath("$.result.eyeContactAvg").value(0.0))
				.andExpect(jsonPath("$.result.unknownCount").value(0));
	}
}
