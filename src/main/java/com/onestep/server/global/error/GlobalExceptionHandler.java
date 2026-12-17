package com.onestep.server.global.error;

import com.onestep.server.global.response.ApiResponse;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ApiResponse<Object>> handleBusiness(BusinessException e) {
		return toResponse(e.getErrorCode(), e.getResult());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiResponse<Object>> handleNotValid(MethodArgumentNotValidException e) {
		List<FieldErrorResponse> errors = e.getBindingResult().getFieldErrors().stream()
				.map(error -> new FieldErrorResponse(error.getField(), error.getDefaultMessage()))
				.toList();
		return toResponse(CommonErrorCode.INVALID_INPUT, errors);
	}

	@ExceptionHandler({
			HttpMessageNotReadableException.class,
			MethodArgumentTypeMismatchException.class,
			MissingServletRequestParameterException.class,
			MissingServletRequestPartException.class,
			HandlerMethodValidationException.class
	})
	public ResponseEntity<ApiResponse<Object>> handleBadRequest(Exception e) {
		return toResponse(CommonErrorCode.INVALID_INPUT, null);
	}

	@ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
	public ResponseEntity<ApiResponse<Object>> handleNotFound(Exception e) {
		return toResponse(CommonErrorCode.NOT_FOUND, null);
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ApiResponse<Object>> handlePayloadTooLarge(MaxUploadSizeExceededException e) {
		return toResponse(CommonErrorCode.PAYLOAD_TOO_LARGE, null);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ApiResponse<Object>> handleMethodNotAllowed(HttpRequestMethodNotSupportedException e) {
		return toResponse(CommonErrorCode.METHOD_NOT_ALLOWED, null);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Object>> handleException(Exception e) {
		log.error("Unhandled exception", e);
		return toResponse(CommonErrorCode.INTERNAL_ERROR, null);
	}

	private ResponseEntity<ApiResponse<Object>> toResponse(ErrorCode errorCode, Object result) {
		return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.fail(errorCode, result));
	}
}
