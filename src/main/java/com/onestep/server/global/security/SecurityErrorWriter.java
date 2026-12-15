package com.onestep.server.global.security;

import com.onestep.server.global.error.ErrorCode;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.MediaType;

final class SecurityErrorWriter {

	private SecurityErrorWriter() {
	}

	static void write(HttpServletResponse response, ErrorCode errorCode) throws IOException {
		response.setStatus(errorCode.getStatus().value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.getWriter().write("{\"isSuccess\":false,\"code\":\"%s\",\"message\":\"%s\"}"
				.formatted(errorCode.getCode(), errorCode.getMessage()));
	}
}
