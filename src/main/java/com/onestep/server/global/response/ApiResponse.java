package com.onestep.server.global.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.onestep.server.global.error.ErrorCode;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
		@JsonProperty("isSuccess") boolean isSuccess,
		String code,
		String message,
		T result) {

	public static ApiResponse<Void> ok() {
		return success(SuccessCode.OK, null);
	}

	public static <T> ApiResponse<T> ok(T result) {
		return success(SuccessCode.OK, result);
	}

	public static <T> ApiResponse<T> created(T result) {
		return success(SuccessCode.CREATED, result);
	}

	public static ApiResponse<Void> fail(ErrorCode errorCode) {
		return fail(errorCode, null);
	}

	public static <T> ApiResponse<T> fail(ErrorCode errorCode, T result) {
		return new ApiResponse<>(false, errorCode.getCode(), errorCode.getMessage(), result);
	}

	private static <T> ApiResponse<T> success(SuccessCode successCode, T result) {
		return new ApiResponse<>(true, successCode.getCode(), successCode.getMessage(), result);
	}
}
