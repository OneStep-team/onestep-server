package com.onestep.server.global.error;

import com.onestep.server.global.response.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/test")
class TestController {

	@GetMapping("/ok")
	ApiResponse<TestBody> ok() {
		return ApiResponse.ok(new TestBody("hello"));
	}

	@PostMapping("/valid")
	@ResponseStatus(HttpStatus.CREATED)
	ApiResponse<TestBody> valid(@Valid @RequestBody TestBody body) {
		return ApiResponse.created(body);
	}

	@GetMapping("/business")
	ApiResponse<Void> business() {
		throw new BusinessException(CommonErrorCode.FORBIDDEN);
	}

	record TestBody(@NotBlank(message = "제목은 필수입니다.") String title) {
	}
}
