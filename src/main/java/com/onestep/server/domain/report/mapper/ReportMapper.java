package com.onestep.server.domain.report.mapper;

import com.onestep.server.domain.report.model.AttemptResult;
import com.onestep.server.domain.report.model.ReportRow;
import com.onestep.server.domain.report.model.ReportSummary;
import com.onestep.server.domain.report.model.TurnResult;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ReportMapper {

	List<ReportSummary> findByMemberId(Long memberId);

	ReportRow findById(Long reportId);

	List<TurnResult> findTurnResults(Long sessionId);

	List<AttemptResult> findAttemptResults(Long sessionId);

}
