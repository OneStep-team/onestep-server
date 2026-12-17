package com.onestep.server.domain.game.controller;

import com.onestep.server.domain.game.dto.GameAnswerRequest;
import com.onestep.server.domain.game.dto.GameAnswerResponse;
import com.onestep.server.domain.game.dto.GamePlaceResponse;
import com.onestep.server.domain.game.dto.GameStartRequest;
import com.onestep.server.domain.game.dto.GameStartResponse;
import com.onestep.server.domain.game.service.GameAnswerService;
import com.onestep.server.domain.game.service.GameSessionService;
import com.onestep.server.global.response.ApiResponse;
import com.onestep.server.global.security.AuthMember;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/game")
@RequiredArgsConstructor
public class GameController {

	private final GameSessionService gameSessionService;
	private final GameAnswerService gameAnswerService;

	@GetMapping("/places")
	public ApiResponse<List<GamePlaceResponse>> getPlaces() {
		return ApiResponse.ok(gameSessionService.getPlaces());
	}

	@PostMapping("/sessions")
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<GameStartResponse> startSession(@AuthenticationPrincipal AuthMember authMember,
			@Valid @RequestBody GameStartRequest request) {
		return ApiResponse.created(gameSessionService.startSession(authMember.memberId(), request));
	}

	@PostMapping("/sessions/{sessionId}/answers")
	public ApiResponse<GameAnswerResponse> answer(@AuthenticationPrincipal AuthMember authMember,
			@PathVariable Long sessionId, @Valid @RequestBody GameAnswerRequest request) {
		return ApiResponse.ok(gameAnswerService.answer(authMember.memberId(), sessionId, request));
	}
}
