package com.onestep.server.global.error;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class GlobalExceptionHandlerTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	@DisplayName("성공 응답은 isSuccess, code, message, result 형식이다")
	void success() throws Exception {
		mockMvc.perform(get("/test/ok"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.isSuccess").value(true))
				.andExpect(jsonPath("$.code").value("OK"))
				.andExpect(jsonPath("$.message").exists())
				.andExpect(jsonPath("$.result.title").value("hello"));
	}

	@Test
	@DisplayName("@Valid 실패는 400과 필드별 오류를 준다")
	void validationFail() throws Exception {
		mockMvc.perform(post("/test/valid").contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.isSuccess").value(false))
				.andExpect(jsonPath("$.code").value("INVALID_INPUT"))
				.andExpect(jsonPath("$.result[0].field").value("title"))
				.andExpect(jsonPath("$.result[0].reason").value("제목은 필수입니다."));
	}

	@Test
	@DisplayName("깨진 JSON은 400이다")
	void brokenJson() throws Exception {
		mockMvc.perform(post("/test/valid").contentType(MediaType.APPLICATION_JSON).content("{\"title\":"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_INPUT"));
	}

	@Test
	@DisplayName("BusinessException은 해당 코드로 응답한다")
	void businessException() throws Exception {
		mockMvc.perform(get("/test/business"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}

	@Test
	@DisplayName("없는 경로는 404다")
	void notFound() throws Exception {
		mockMvc.perform(get("/test/none"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	@DisplayName("지원하지 않는 메서드는 405다")
	void methodNotAllowed() throws Exception {
		mockMvc.perform(post("/test/ok"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
	}
}
