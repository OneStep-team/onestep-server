package com.onestep.server.domain.topic.service;

import com.onestep.server.domain.place.mapper.PlaceMapper;
import com.onestep.server.domain.topic.dto.TopicDetailResponse;
import com.onestep.server.domain.topic.dto.TopicDraftResponse;
import com.onestep.server.domain.topic.dto.TopicIdResponse;
import com.onestep.server.domain.topic.dto.TopicRequest;
import com.onestep.server.domain.topic.dto.TopicSummarizeRequest;
import com.onestep.server.domain.topic.mapper.TopicMapper;
import com.onestep.server.domain.topic.model.PracticeTopic;
import com.onestep.server.domain.topic.model.TopicDetail;
import com.onestep.server.domain.topic.model.TopicSummary;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import com.onestep.server.infra.ai.AiCallException;
import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.infra.ai.dto.AiTopic;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TopicService {

	private final TopicMapper topicMapper;
	private final PlaceMapper placeMapper;
	private final AiClient aiClient;

	@Transactional(readOnly = true)
	public List<TopicSummary> getTopics(Long memberId) {
		return topicMapper.findVisible(memberId);
	}

	@Transactional(readOnly = true)
	public TopicDetailResponse getTopic(Long memberId, Long topicId) {
		TopicDetail topic = topicMapper.findVisibleById(topicId, memberId);
		if (topic == null) {
			throw new BusinessException(CommonErrorCode.NOT_FOUND);
		}
		return TopicDetailResponse.of(topic, memberId);
	}

	public TopicDraftResponse summarizeTopic(TopicSummarizeRequest request) {
		String placeCode = placeMapper.findCodeById(request.placeId());
		if (placeCode == null) {
			throw new BusinessException(CommonErrorCode.INVALID_INPUT);
		}
		AiTopic.SummarizeResponse response = aiClient.summarizeTopic(new AiTopic.SummarizeRequest(placeCode,
				request.rawGuardianPrompt(),
				request.preferredEmotion() != null ? request.preferredEmotion().name() : null));
		if (response == null) {
			throw new AiCallException();
		}
		return TopicDraftResponse.from(response);
	}

	@Transactional
	public TopicIdResponse createTopic(Long memberId, TopicRequest request) {
		validatePlace(request.placeId());
		PracticeTopic topic = toTopic(null, memberId, request);
		topicMapper.insert(topic);
		return new TopicIdResponse(topic.getTopicId());
	}

	@Transactional
	public TopicDetailResponse updateTopic(Long memberId, Long topicId, TopicRequest request) {
		getEditableTopic(memberId, topicId);
		validatePlace(request.placeId());
		topicMapper.update(toTopic(topicId, memberId, request));
		return getTopic(memberId, topicId);
	}

	@Transactional
	public void deleteTopic(Long memberId, Long topicId) {
		getEditableTopic(memberId, topicId);
		topicMapper.softDelete(topicId);
	}

	private void getEditableTopic(Long memberId, Long topicId) {
		TopicDetail topic = topicMapper.findActiveById(topicId);
		if (topic == null) {
			throw new BusinessException(CommonErrorCode.NOT_FOUND);
		}
		if (topic.getIsDefault() || !memberId.equals(topic.getMemberId())) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
	}

	private void validatePlace(Long placeId) {
		if (!placeMapper.existsById(placeId)) {
			throw new BusinessException(CommonErrorCode.INVALID_INPUT);
		}
	}

	private static PracticeTopic toTopic(Long topicId, Long memberId, TopicRequest request) {
		return PracticeTopic.builder()
				.topicId(topicId)
				.memberId(memberId)
				.placeId(request.placeId())
				.title(request.title())
				.npcEmotion(request.npcEmotion().name())
				.situation(request.situation())
				.targetSkill(request.targetSkill())
				.difficulty(request.difficulty())
				.build();
	}
}
