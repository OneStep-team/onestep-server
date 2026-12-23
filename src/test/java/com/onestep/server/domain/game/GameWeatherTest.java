package com.onestep.server.domain.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.infra.ai.dto.AiDialogue;
import com.onestep.server.infra.weather.Weather;
import com.onestep.server.infra.weather.WeatherCallException;
import com.onestep.server.infra.weather.WeatherClient;
import com.onestep.server.infra.weather.WeatherType;
import com.onestep.server.support.IntegrationTest;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class GameWeatherTest extends IntegrationTest {

	@MockitoBean
	private WeatherClient weatherClient;

	@MockitoBean
	private AiClient aiClient;

	private Long memberId;
	private Long childId;

	@BeforeEach
	void setUp() {
		memberId = testData.insertMember("weather@onestep.com");
		childId = testData.insertChild(memberId);
	}

	@Test
	@DisplayName("동네를 설정하지 않았으면 날씨 API를 부르지 않고 맑음으로 보여준다")
	void noRegion() throws Exception {
		mockMvc.perform(get("/api/game/weather").header(HttpHeaders.AUTHORIZATION, memberToken(memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.weatherType").value("SUNNY"))
				.andExpect(jsonPath("$.result.isDefault").value(true));

		then(weatherClient).should(never()).fetch(any(), any());
	}

	@Test
	@DisplayName("동네의 현재 날씨와 기온을 보여주고, 같은 동네는 잠시 캐시한다")
	void weather() throws Exception {
		setRegion("36.110000", "128.410000");
		given(weatherClient.fetch(any(), any())).willReturn(new Weather(WeatherType.SNOWY, -2.5));

		for (int i = 0; i < 2; i++) {
			mockMvc.perform(get("/api/game/weather").header(HttpHeaders.AUTHORIZATION, memberToken(memberId)))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.result.weatherType").value("SNOWY"))
					.andExpect(jsonPath("$.result.temperature").value(-2.5))
					.andExpect(jsonPath("$.result.regionName").value("구미시 진평동"))
					.andExpect(jsonPath("$.result.isDefault").value(false));
		}

		then(weatherClient).should(times(1)).fetch(any(), any());
	}

	@Test
	@DisplayName("날씨 API가 실패하면 오류 없이 맑음으로 보여주고, 잠시 다시 부르지 않는다")
	void weatherFailed() throws Exception {
		setRegion("36.120000", "128.420000");
		given(weatherClient.fetch(any(), any())).willThrow(new WeatherCallException(new RuntimeException()));

		for (int i = 0; i < 2; i++) {
			mockMvc.perform(get("/api/game/weather").header(HttpHeaders.AUTHORIZATION, memberToken(memberId)))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.result.weatherType").value("SUNNY"))
					.andExpect(jsonPath("$.result.isDefault").value(true));
		}

		then(weatherClient).should(times(1)).fetch(any(), any());
	}

	@Test
	@DisplayName("대화를 시작할 때 동네 날씨를 AI에 함께 보낸다")
	void sendWeatherToAi() throws Exception {
		setRegion("36.130000", "128.430000");
		given(weatherClient.fetch(any(), any())).willReturn(new Weather(WeatherType.RAINY, 7.0));
		given(aiClient.createDraft(any())).willReturn(new AiDialogue.DraftResponse(
				null, 3L, "미끄럼틀 새치기", null, "ANGRY", "함께 화내주기", GameStartTest.firstTurn(), false, null, "요약", null));

		mockMvc.perform(post("/api/game/sessions").header(HttpHeaders.AUTHORIZATION, memberToken(memberId))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"childId\": %d, \"placeId\": 1}".formatted(childId)))
				.andExpect(status().isCreated());

		ArgumentCaptor<AiDialogue.DraftRequest> captor = ArgumentCaptor.forClass(AiDialogue.DraftRequest.class);
		then(aiClient).should().createDraft(captor.capture());
		assertThat(captor.getValue().childProfile().weatherType()).isEqualTo("RAINY");
		assertThat(captor.getValue().childProfile().temperature()).isEqualTo(7.0);
	}

	private void setRegion(String lat, String lon) {
		testData.jdbc().sql("""
						UPDATE members SET region_name = '구미시 진평동', region_lat = :lat, region_lon = :lon
						WHERE member_id = :memberId
						""")
				.param("lat", new BigDecimal(lat))
				.param("lon", new BigDecimal(lon))
				.param("memberId", memberId)
				.update();
	}
}
