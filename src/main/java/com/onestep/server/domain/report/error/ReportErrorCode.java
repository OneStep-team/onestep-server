package com.onestep.server.domain.report.error;

import com.onestep.server.global.error.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ReportErrorCode implements ErrorCode {

	INVALID_STATUS(HttpStatus.CONFLICT, "생성에 실패한 리포트만 다시 만들 수 있습니다."),
	REVIEW_NOT_READY(HttpStatus.CONFLICT, "완료된 리포트만 검토·수정할 수 있습니다.");

	private final HttpStatus status;
	private final String message;

	@Override
	public String getCode() {
		return name();
	}
}
