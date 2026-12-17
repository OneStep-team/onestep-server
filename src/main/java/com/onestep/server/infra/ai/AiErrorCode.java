package com.onestep.server.infra.ai;

import com.onestep.server.global.error.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum AiErrorCode implements ErrorCode {

	AI_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "AI 서버가 응답하지 않습니다. 잠시 후 다시 시도해 주세요.");

	private final HttpStatus status;
	private final String message;

	@Override
	public String getCode() {
		return name();
	}
}
