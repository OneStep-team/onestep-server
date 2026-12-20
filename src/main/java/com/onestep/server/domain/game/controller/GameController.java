package com.onestep.server.domain.game.controller;

import com.onestep.server.domain.game.dto.FeedbackAudioResponse;
import com.onestep.server.domain.game.dto.GameAnswerRequest;
import com.onestep.server.domain.game.dto.GameAnswerResponse;
import com.onestep.server.domain.game.dto.GameClosingRequest;
import com.onestep.server.domain.game.dto.GameClosingResponse;
import com.onestep.server.domain.game.dto.GamePlaceResponse;
import com.onestep.server.domain.game.dto.GameSessionResponse;
import com.onestep.server.domain.game.dto.GameStartRequest;
import com.onestep.server.domain.game.dto.GameStartResponse;
import com.onestep.server.domain.game.dto.VideoLetterRequest;
import com.onestep.server.domain.game.dto.VideoLetterResponse;
import com.onestep.server.domain.game.service.GameAnswerService;
import com.onestep.server.domain.game.service.GameClosingService;
import com.onestep.server.domain.game.service.GameSessionService;
import com.onestep.server.domain.game.service.GameVideoLetterService;
import com.onestep.server.global.response.ApiResponse;
import com.onestep.server.global.security.AuthMember;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/game")
@RequiredArgsConstructor
public class GameController {

	private final GameSessionService gameSessionService;
	private final GameAnswerService gameAnswerService;
	private final GameClosingService gameClosingService;
	private final GameVideoLetterService gameVideoLetterService;

	@GetMapping("/places")
	public ApiResponse<List<GamePlaceResponse>> getPlaces(@AuthenticationPrincipal AuthMember authMember) {
		return ApiResponse.ok(gameSessionService.getPlaces(authMember.memberId()));
	}

	@PostMapping("/sessions")
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<GameStartResponse> startSession(@AuthenticationPrincipal AuthMember authMember,
			@Valid @RequestBody GameStartRequest request) {
		return ApiResponse.created(gameSessionService.startSession(authMember.memberId(), request));
	}

	@GetMapping("/sessions/{sessionId}")
	public ApiResponse<GameSessionResponse> getSession(@AuthenticationPrincipal AuthMember authMember,
			@PathVariable Long sessionId) {
		return ApiResponse.ok(gameSessionService.getSession(authMember.memberId(), sessionId));
	}

	@PostMapping("/sessions/{sessionId}/answers")
	public ApiResponse<GameAnswerResponse> answer(@AuthenticationPrincipal AuthMember authMember,
			@PathVariable Long sessionId, @Valid @RequestBody GameAnswerRequest request) {
		return ApiResponse.ok(gameAnswerService.answer(authMember.memberId(), sessionId, request));
	}

	@PostMapping("/sessions/{sessionId}/closing")
	public ApiResponse<GameClosingResponse> close(@AuthenticationPrincipal AuthMember authMember,
			@PathVariable Long sessionId, @Valid @RequestBody GameClosingRequest request) {
		return ApiResponse.ok(gameClosingService.close(authMember.memberId(), sessionId, request));
	}

	@GetMapping("/sessions/{sessionId}/coaching-pack")
	public ApiResponse<List<FeedbackAudioResponse>> getCoachingPack(@AuthenticationPrincipal AuthMember authMember,
			@PathVariable Long sessionId) {
		return ApiResponse.ok(gameVideoLetterService.getCoachingPack(authMember.memberId(), sessionId));
	}

	@PostMapping(value = "/sessions/{sessionId}/video-letters", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ApiResponse<VideoLetterResponse> submitVideoLetter(@AuthenticationPrincipal AuthMember authMember,
			@PathVariable Long sessionId, @Valid @RequestPart("metadata") VideoLetterRequest metadata,
			@RequestPart(value = "audio", required = false) MultipartFile audio) {
		return ApiResponse.ok(gameVideoLetterService.submit(authMember.memberId(), sessionId, metadata, audio));
	}

	@PostMapping("/sessions/{sessionId}/finish")
	public ApiResponse<GameClosingResponse> finish(@AuthenticationPrincipal AuthMember authMember,
			@PathVariable Long sessionId) {
		return ApiResponse.ok(gameClosingService.finish(authMember.memberId(), sessionId));
	}
}
