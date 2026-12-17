package com.onestep.server.domain.report.mapper;

import com.onestep.server.domain.report.model.DailyCount;
import com.onestep.server.domain.report.model.ReportRow;
import com.onestep.server.domain.report.model.ReportSummary;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ReportMapper {

	List<ReportSummary> findByMemberId(Long memberId);

	ReportRow findById(Long reportId);

	List<DailyCount> countDailyByMemberId(@Param("memberId") Long memberId, @Param("from") LocalDateTime from,
			@Param("to") LocalDateTime to);
}
