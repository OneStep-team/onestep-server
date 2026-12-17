package com.onestep.server.domain.game.error;

import com.onestep.server.global.error.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum GameErrorCode implements ErrorCode {

	INVALID_STATUS(HttpStatus.CONFLICT, "학습 세션 단계가 맞지 않습니다.");

	private final HttpStatus status;
	private final String message;

	@Override
	public String getCode() {
		return name();
	}
}
