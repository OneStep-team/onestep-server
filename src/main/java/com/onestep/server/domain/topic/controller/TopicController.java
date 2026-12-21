package com.onestep.server.domain.topic.controller;

import com.onestep.server.domain.topic.dto.TopicDetailResponse;
import com.onestep.server.domain.topic.dto.TopicDraftResponse;
import com.onestep.server.domain.topic.dto.TopicIdResponse;
import com.onestep.server.domain.topic.dto.TopicRequest;
import com.onestep.server.domain.topic.dto.TopicSummarizeRequest;
import com.onestep.server.domain.topic.model.TopicSummary;
import com.onestep.server.domain.topic.service.TopicService;
import com.onestep.server.global.response.ApiResponse;
import com.onestep.server.global.security.AuthMember;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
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

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<TopicIdResponse> createTopic(@AuthenticationPrincipal AuthMember authMember,
			@Valid @RequestBody TopicRequest request) {
		return ApiResponse.created(topicService.createTopic(authMember.memberId(), request));
	}

	@PostMapping("/summarize")
	public ApiResponse<TopicDraftResponse> summarizeTopic(@AuthenticationPrincipal AuthMember authMember,
			@Valid @RequestBody TopicSummarizeRequest request) {
		return ApiResponse.ok(topicService.summarizeTopic(authMember.memberId(), request));
	}

	@PutMapping("/{topicId}")
	public ApiResponse<TopicDetailResponse> updateTopic(@AuthenticationPrincipal AuthMember authMember,
			@PathVariable Long topicId, @Valid @RequestBody TopicRequest request) {
		return ApiResponse.ok(topicService.updateTopic(authMember.memberId(), topicId, request));
	}

	@DeleteMapping("/{topicId}")
	public ApiResponse<Void> deleteTopic(@AuthenticationPrincipal AuthMember authMember,
			@PathVariable Long topicId) {
		topicService.deleteTopic(authMember.memberId(), topicId);
		return ApiResponse.ok();
	}
}
