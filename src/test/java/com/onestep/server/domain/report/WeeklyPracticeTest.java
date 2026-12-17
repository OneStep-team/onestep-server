package com.onestep.server.domain.report;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.support.IntegrationTest;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class WeeklyPracticeTest extends IntegrationTest {

	private final LocalDate monday = LocalDate.now(ZoneId.of("Asia/Seoul"))
			.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

	@Test
	@DisplayName("이번 주 리포트 개수를 월요일부터 요일별로 센다")
	void weekly() throws Exception {
		Long memberId = testData.insertMember("weekly@onestep.com");
		Long childId = testData.insertChild(memberId);
		testData.insertReportAt(testData.insertSession(childId, 1L), monday.atTime(9, 0));
		testData.insertReportAt(testData.insertSession(childId, 1L), monday.atTime(20, 30));
		testData.insertReportAt(testData.insertSession(childId, 1L), monday.plusDays(2).atTime(15, 0));
		testData.insertReportAt(testData.insertSession(childId, 1L), monday.minusDays(1).atTime(23, 59));

		Long otherChildId = testData.insertChild(testData.insertMember("weekly-other@onestep.com"));
		testData.insertReportAt(testData.insertSession(otherChildId, 1L), monday.atTime(10, 0));

		mockMvc.perform(get("/api/reports/weekly").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.total").value(3))
				.andExpect(jsonPath("$.result.days.length()").value(7))
				.andExpect(jsonPath("$.result.days[0]").value(2))
				.andExpect(jsonPath("$.result.days[1]").value(0))
				.andExpect(jsonPath("$.result.days[2]").value(1))
				.andExpect(jsonPath("$.result.days[6]").value(0));
	}

	@Test
	@DisplayName("이번 주 기록이 없으면 0으로 채운 7칸을 준다")
	void empty() throws Exception {
		Long memberId = testData.insertMember("weekly-empty@onestep.com");
		testData.insertChild(memberId);

		mockMvc.perform(get("/api/reports/weekly").header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.total").value(0))
				.andExpect(jsonPath("$.result.days.length()").value(7))
				.andExpect(jsonPath("$.result.days[3]").value(0));
	}
}
