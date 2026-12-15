package com.onestep.server.domain.auth.controller;

import com.onestep.server.domain.auth.dto.ProfileResponse;
import com.onestep.server.domain.auth.service.ProfileService;
import com.onestep.server.global.response.ApiResponse;
import com.onestep.server.global.security.AuthMember;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles")
@RequiredArgsConstructor
public class ProfileController {

	private final ProfileService profileService;

	@GetMapping
	public ApiResponse<ProfileResponse> getProfiles(@AuthenticationPrincipal AuthMember authMember) {
		return ApiResponse.ok(profileService.getProfiles(authMember.memberId()));
	}
}
