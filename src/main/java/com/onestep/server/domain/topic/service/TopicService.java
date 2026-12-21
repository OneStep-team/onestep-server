package com.onestep.server.domain.topic.service;

import com.onestep.server.domain.game.service.AiContextFactory;
import com.onestep.server.domain.member.mapper.ChildProfileMapper;
import com.onestep.server.domain.member.mapper.MemberMapper;
import com.onestep.server.domain.member.model.ChildProfile;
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
import com.onestep.server.infra.ai.dto.AiDialogue;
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
	private final MemberMapper memberMapper;
	private final ChildProfileMapper childProfileMapper;
	private final AiContextFactory aiContextFactory;
	private final AiClient aiClient;

	@Transactional(readOnly = true)
	public List<TopicSummary> getTopics(Long memberId) {
		requireActiveMember(memberId);
		return topicMapper.findVisible(memberId);
	}

	@Transactional(readOnly = true)
	public TopicDetailResponse getTopic(Long memberId, Long topicId) {
		requireActiveMember(memberId);
		TopicDetail topic = topicMapper.findVisibleById(topicId, memberId);
		if (topic == null) {
			throw new BusinessException(CommonErrorCode.NOT_FOUND);
		}
		return TopicDetailResponse.of(topic, memberId);
	}

	public TopicDraftResponse summarizeTopic(Long memberId, TopicSummarizeRequest request) {
		requireActiveMember(memberId);
		String placeCode = placeMapper.findCodeById(request.placeId());
		if (placeCode == null) {
			throw new BusinessException(CommonErrorCode.INVALID_INPUT);
		}
		List<ChildProfile> children = childProfileMapper.findActiveByMemberId(memberId);
		AiDialogue.ChildProfile childProfile = null;
		if (!children.isEmpty()) {
			ChildProfile c = children.get(0);
			childProfile = aiContextFactory.childProfile(c.getChildId(), c.getNickname(), c.getBirthDate(),
					c.getCommLevel(), c.getInterests());
		}
		List<String> recentTitles = topicMapper.findVisible(memberId).stream()
				.map(TopicSummary::getTitle)
				.limit(10)
				.toList();
		List<String> excludeTitles = request.excludeTitles() == null ? List.of() : request.excludeTitles();

		AiTopic.SummarizeResponse response = aiClient.summarizeTopic(new AiTopic.SummarizeRequest(
				placeCode,
				request.rawGuardianPrompt() != null ? request.rawGuardianPrompt() : "",
				request.preferredEmotion() != null ? request.preferredEmotion().name() : null,
				request.titleHint(),
				request.preferredSkill(),
				request.preferredDifficulty(),
				childProfile,
				recentTitles,
				excludeTitles));
		if (response == null) {
			throw new AiCallException();
		}
		return TopicDraftResponse.from(response);
	}

	@Transactional
	public TopicIdResponse createTopic(Long memberId, TopicRequest request) {
		requireActiveMember(memberId);
		validatePlace(request.placeId());
		PracticeTopic topic = toTopic(null, memberId, request);
		topicMapper.insert(topic);
		return new TopicIdResponse(topic.getTopicId());
	}

	@Transactional
	public TopicDetailResponse updateTopic(Long memberId, Long topicId, TopicRequest request) {
		requireActiveMember(memberId);
		getEditableTopic(memberId, topicId);
		validatePlace(request.placeId());
		topicMapper.update(toTopic(topicId, memberId, request));
		return getTopic(memberId, topicId);
	}

	@Transactional
	public void deleteTopic(Long memberId, Long topicId) {
		requireActiveMember(memberId);
		getEditableTopic(memberId, topicId);
		topicMapper.softDelete(topicId);
	}

	private void requireActiveMember(Long memberId) {
		if (memberMapper.findActiveById(memberId) == null) {
			throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
		}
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
