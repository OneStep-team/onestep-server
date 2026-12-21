package com.onestep.server.infra.weather;

import com.onestep.server.infra.weather.dto.OpenMeteoResponse;
import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class WeatherClient {

	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);

	private final RestClient restClient;

	public WeatherClient(WeatherProperties properties) {
		HttpClient httpClient = HttpClient.newBuilder()
				.version(HttpClient.Version.HTTP_1_1)
				.connectTimeout(CONNECT_TIMEOUT)
				.build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(properties.timeout());
		this.restClient = RestClient.builder()
				.baseUrl(properties.baseUrl())
				.requestFactory(requestFactory)
				.build();
	}

	public Weather fetch(BigDecimal lat, BigDecimal lon) {
		try {
			OpenMeteoResponse response = restClient.get()
					.uri(uri -> uri.path("/forecast")
							.queryParam("latitude", lat)
							.queryParam("longitude", lon)
							.queryParam("current", "temperature_2m,weather_code,is_day")
							.queryParam("timezone", "Asia/Seoul")
							.build())
					.retrieve()
					.body(OpenMeteoResponse.class);
			if (response == null || response.current() == null || response.current().weatherCode() == null) {
				throw new IllegalStateException("날씨 응답이 비어 있습니다.");
			}
			Boolean isDay = response.current().isDay() != null ? response.current().isDay() == 1 : null;
			return new Weather(WeatherType.fromWmoCode(response.current().weatherCode()),
					response.current().temperature(), isDay);
		} catch (RuntimeException e) {
			throw new WeatherCallException(e);
		}
	}
}
