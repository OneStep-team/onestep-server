package com.onestep.server.domain.alert.mapper;

import com.onestep.server.domain.alert.model.AlertSummary;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AlertMapper {

	List<AlertSummary> findByMemberId(@Param("memberId") Long memberId, @Param("checked") Boolean checked);

	int countUnchecked(Long memberId);

	Long findOwnerMemberId(Long alertId);

	void check(Long alertId);
}
