package com.onestep.server.domain.report.service;

import com.onestep.server.domain.report.dto.ReportDetailResponse;
import com.onestep.server.domain.report.dto.WeeklyPracticeResponse;
import com.onestep.server.domain.report.error.ReportErrorCode;
import com.onestep.server.domain.report.event.ReportRequestedEvent;
import com.onestep.server.domain.report.mapper.ReportMapper;
import com.onestep.server.domain.report.model.DailyCount;
import com.onestep.server.domain.report.model.ReportRow;
import com.onestep.server.domain.report.model.ReportSummary;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportService {

	private final ReportMapper reportMapper;
	private final Clock clock;
	private final ApplicationEventPublisher eventPublisher;

	@Transactional(readOnly = true)
	public List<ReportSummary> getReports(Long memberId) {
		return reportMapper.findByMemberId(memberId);
	}

	@Transactional(readOnly = true)
	public ReportDetailResponse getReport(Long memberId, Long reportId) {
		return ReportDetailResponse.from(getOwnedReport(memberId, reportId));
	}

	@Transactional
	public void regenerate(Long memberId, Long reportId) {
		ReportRow report = getOwnedReport(memberId, reportId);
		if (!"FAILED".equals(report.getStatus())) {
			throw new BusinessException(ReportErrorCode.INVALID_STATUS);
		}
		reportMapper.updateStatus(reportId, "GENERATING");
		eventPublisher.publishEvent(new ReportRequestedEvent(report.getSessionId()));
	}

	private ReportRow getOwnedReport(Long memberId, Long reportId) {
		ReportRow report = reportMapper.findById(reportId);
		if (report == null) {
			throw new BusinessException(CommonErrorCode.NOT_FOUND);
		}
		if (!report.getOwnerMemberId().equals(memberId)) {
			throw new BusinessException(CommonErrorCode.FORBIDDEN);
		}
		return report;
	}

	@Transactional(readOnly = true)
	public WeeklyPracticeResponse getWeeklyPractice(Long memberId) {
		LocalDate monday = LocalDate.now(clock).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
		List<DailyCount> counts = reportMapper.countDailyByMemberId(
				memberId, monday.atStartOfDay(), monday.plusWeeks(1).atStartOfDay());

		List<Integer> days = new ArrayList<>(List.of(0, 0, 0, 0, 0, 0, 0));
		for (DailyCount daily : counts) {
			days.set(daily.getPracticeDate().getDayOfWeek().getValue() - 1, daily.getCount());
		}
		int total = days.stream().mapToInt(Integer::intValue).sum();
		return new WeeklyPracticeResponse(total, days);
	}
}
