package com.onestep.server.global.response;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum SuccessCode {

	OK(HttpStatus.OK, "요청에 성공했습니다."),
	CREATED(HttpStatus.CREATED, "생성에 성공했습니다.");

	private final HttpStatus status;
	private final String message;

	public String getCode() {
		return name();
	}
}
