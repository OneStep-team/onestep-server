package com.onestep.server.domain.topic.controller;

import com.onestep.server.domain.topic.dto.TopicDetailResponse;
import com.onestep.server.domain.topic.model.TopicSummary;
import com.onestep.server.domain.topic.service.TopicService;
import com.onestep.server.global.response.ApiResponse;
import com.onestep.server.global.security.AuthMember;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/topics")
@RequiredArgsConstructor
public class TopicController {

	private final TopicService topicService;

	@GetMapping
	public ApiResponse<List<TopicSummary>> getTopics(@AuthenticationPrincipal AuthMember authMember) {
		return ApiResponse.ok(topicService.getTopics(authMember.memberId()));
	}

	@GetMapping("/{topicId}")
	public ApiResponse<TopicDetailResponse> getTopic(@AuthenticationPrincipal AuthMember authMember,
			@PathVariable Long topicId) {
		return ApiResponse.ok(topicService.getTopic(authMember.memberId(), topicId));
	}
}
