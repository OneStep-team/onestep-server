package com.onestep.server.global.error;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {

	private final ErrorCode errorCode;
	private final Object result;

	public BusinessException(ErrorCode errorCode) {
		this(errorCode, null);
	}

	public BusinessException(ErrorCode errorCode, Object result) {
		super(errorCode.getMessage());
		this.errorCode = errorCode;
		this.result = result;
	}
}
