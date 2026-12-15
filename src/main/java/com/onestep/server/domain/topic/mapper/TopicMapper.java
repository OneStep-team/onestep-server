package com.onestep.server.domain.topic.mapper;

import com.onestep.server.domain.topic.model.PracticeTopic;
import com.onestep.server.domain.topic.model.TopicDetail;
import com.onestep.server.domain.topic.model.TopicSummary;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface TopicMapper {

	List<TopicSummary> findVisible(Long memberId);

	TopicDetail findVisibleById(@Param("topicId") Long topicId, @Param("memberId") Long memberId);

	TopicDetail findActiveById(Long topicId);

	void insert(PracticeTopic topic);

	void update(PracticeTopic topic);

	void softDelete(Long topicId);
}
