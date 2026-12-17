package com.onestep.server.domain.report.mapper;

import com.onestep.server.domain.report.model.ReportRow;
import com.onestep.server.domain.report.model.ReportSummary;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ReportMapper {

	List<ReportSummary> findByMemberId(Long memberId);

	ReportRow findById(Long reportId);
}
