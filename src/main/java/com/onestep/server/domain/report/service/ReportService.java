package com.onestep.server.domain.report.service;

import com.onestep.server.domain.report.dto.ReportDetailResponse;
import com.onestep.server.domain.report.mapper.ReportMapper;
import com.onestep.server.domain.report.model.ReportRow;
import com.onestep.server.domain.report.model.ReportSummary;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportService {

	private final ReportMapper reportMapper;

	@Transactional(readOnly = true)
	public List<ReportSummary> getReports(Long memberId) {
		return reportMapper.findByMemberId(memberId);
	}

	@Transactional(readOnly = true)
	public ReportDetailResponse getReport(Long memberId, Long reportId) {
		ReportRow report = reportMapper.findById(reportId);
		if (report == null) {
			throw new BusinessException(CommonErrorCode.NOT_FOUND);
		}
		if (!report.getOwnerMemberId().equals(memberId)) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
		return ReportDetailResponse.of(
				report,
				reportMapper.findTurnResults(report.getSessionId()),
				reportMapper.findAttemptResults(report.getSessionId()));
	}

}
