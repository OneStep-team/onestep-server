package com.onestep.server.domain.topic.mapper;

import com.onestep.server.domain.topic.model.TopicDetail;
import com.onestep.server.domain.topic.model.TopicSummary;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface TopicMapper {

	List<TopicSummary> findVisible(Long memberId);

	TopicDetail findVisibleById(@Param("topicId") Long topicId, @Param("memberId") Long memberId);
}
