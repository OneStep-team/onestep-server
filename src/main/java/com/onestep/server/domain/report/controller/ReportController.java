package com.onestep.server.domain.report.controller;

import com.onestep.server.domain.report.dto.ReportDetailResponse;
import com.onestep.server.domain.report.dto.WeeklyPracticeResponse;
import com.onestep.server.domain.report.model.ReportSummary;
import com.onestep.server.domain.report.service.ReportService;
import com.onestep.server.global.response.ApiResponse;
import com.onestep.server.global.security.AuthMember;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

	private final ReportService reportService;

	@GetMapping
	public ApiResponse<List<ReportSummary>> getReports(@AuthenticationPrincipal AuthMember authMember) {
		return ApiResponse.ok(reportService.getReports(authMember.memberId()));
	}

	@GetMapping("/weekly")
	public ApiResponse<WeeklyPracticeResponse> getWeeklyPractice(@AuthenticationPrincipal AuthMember authMember) {
		return ApiResponse.ok(reportService.getWeeklyPractice(authMember.memberId()));
	}

	@GetMapping("/{reportId}")
	public ApiResponse<ReportDetailResponse> getReport(@AuthenticationPrincipal AuthMember authMember,
			@PathVariable Long reportId) {
		return ApiResponse.ok(reportService.getReport(authMember.memberId(), reportId));
	}

	@PostMapping("/{reportId}/regenerate")
	public ApiResponse<Void> regenerate(@AuthenticationPrincipal AuthMember authMember,
			@PathVariable Long reportId) {
		reportService.regenerate(authMember.memberId(), reportId);
		return ApiResponse.ok();
	}
}
