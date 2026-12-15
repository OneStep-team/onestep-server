package com.onestep.server.domain.member.controller;

import com.onestep.server.domain.member.dto.ChildRequest;
import com.onestep.server.domain.member.dto.ChildResponse;
import com.onestep.server.domain.member.dto.MemberResponse;
import com.onestep.server.domain.member.dto.MemberUpdateRequest;
import com.onestep.server.domain.member.dto.PasswordChangeRequest;
import com.onestep.server.domain.member.dto.PinChangeRequest;
import com.onestep.server.domain.member.dto.SignupRequest;
import com.onestep.server.domain.member.dto.SignupResponse;
import com.onestep.server.domain.member.dto.WithdrawRequest;
import com.onestep.server.domain.member.service.MemberService;
import com.onestep.server.global.response.ApiResponse;
import com.onestep.server.global.security.AuthMember;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

	private final MemberService memberService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<SignupResponse> signup(@Valid @RequestBody SignupRequest request) {
		return ApiResponse.created(memberService.signup(request));
	}

	@GetMapping("/me")
	public ApiResponse<MemberResponse> getMe(@AuthenticationPrincipal AuthMember authMember) {
		return ApiResponse.ok(memberService.getMe(authMember.memberId()));
	}

	@PutMapping("/me")
	public ApiResponse<MemberResponse> updateMe(@AuthenticationPrincipal AuthMember authMember,
			@Valid @RequestBody MemberUpdateRequest request) {
		return ApiResponse.ok(memberService.updateMe(authMember.memberId(), request));
	}

	@PutMapping("/me/children/{childId}")
	public ApiResponse<ChildResponse> updateChild(@AuthenticationPrincipal AuthMember authMember,
			@PathVariable Long childId, @Valid @RequestBody ChildRequest request) {
		return ApiResponse.ok(memberService.updateChild(authMember.memberId(), childId, request));
	}

	@PatchMapping("/me/password")
	public ApiResponse<Void> changePassword(@AuthenticationPrincipal AuthMember authMember,
			@Valid @RequestBody PasswordChangeRequest request) {
		memberService.changePassword(authMember.memberId(), request);
		return ApiResponse.ok();
	}

	@PatchMapping("/me/pin")
	public ApiResponse<Void> changePin(@AuthenticationPrincipal AuthMember authMember,
			@Valid @RequestBody PinChangeRequest request) {
		memberService.changePin(authMember.memberId(), request);
		return ApiResponse.ok();
	}

	@DeleteMapping("/me")
	public ApiResponse<Void> withdraw(@AuthenticationPrincipal AuthMember authMember,
			@Valid @RequestBody WithdrawRequest request) {
		memberService.withdraw(authMember.memberId(), request.password());
		return ApiResponse.ok();
	}
}
