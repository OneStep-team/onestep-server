package com.onestep.server.domain.auth.error;

import com.onestep.server.global.error.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum AuthErrorCode implements ErrorCode {

	LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."),
	LOGIN_LOCKED(HttpStatus.LOCKED, "비밀번호를 5회 틀려 1분 뒤에 다시 시도해야 합니다."),
	PIN_MISMATCH(HttpStatus.UNAUTHORIZED, "PIN이 올바르지 않습니다."),
	PIN_LOCKED(HttpStatus.LOCKED, "PIN을 5회 틀려 잠시 후 다시 시도해야 합니다.");

	private final HttpStatus status;
	private final String message;

	@Override
	public String getCode() {
		return name();
	}
}
