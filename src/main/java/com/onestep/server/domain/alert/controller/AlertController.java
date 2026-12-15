package com.onestep.server.domain.alert.controller;

import com.onestep.server.domain.alert.dto.AlertListResponse;
import com.onestep.server.domain.alert.service.AlertService;
import com.onestep.server.global.response.ApiResponse;
import com.onestep.server.global.security.AuthMember;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

	private final AlertService alertService;

	@GetMapping
	public ApiResponse<AlertListResponse> getAlerts(@AuthenticationPrincipal AuthMember authMember,
			@RequestParam(required = false) Boolean checked) {
		return ApiResponse.ok(alertService.getAlerts(authMember.memberId(), checked));
	}

	@PatchMapping("/{alertId}/check")
	public ApiResponse<Void> checkAlert(@AuthenticationPrincipal AuthMember authMember, @PathVariable Long alertId) {
		alertService.checkAlert(authMember.memberId(), alertId);
		return ApiResponse.ok();
	}
}
