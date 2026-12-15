package com.onestep.server.domain.topic.service;

import com.onestep.server.domain.topic.dto.TopicDetailResponse;
import com.onestep.server.domain.topic.mapper.TopicMapper;
import com.onestep.server.domain.topic.model.TopicDetail;
import com.onestep.server.domain.topic.model.TopicSummary;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TopicService {

	private final TopicMapper topicMapper;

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
}
