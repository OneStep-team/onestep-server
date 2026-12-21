package com.onestep.server.domain.report.mapper;

import com.onestep.server.domain.report.model.DailyCount;
import com.onestep.server.domain.report.model.LearningProfileUpsert;
import com.onestep.server.domain.report.model.OverallReviewRow;
import com.onestep.server.domain.report.model.PeriodAlertRow;
import com.onestep.server.domain.report.model.PeriodAttemptRow;
import com.onestep.server.domain.report.model.ReportRow;
import com.onestep.server.domain.report.model.ReportSummary;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ReportMapper {

	List<ReportSummary> findByMemberId(Long memberId);

	List<ReportSummary> findByMemberIdInRange(@Param("memberId") Long memberId, @Param("from") LocalDateTime from,
			@Param("to") LocalDateTime to);

	ReportRow findById(Long reportId);

	List<DailyCount> countDailyByMemberId(@Param("memberId") Long memberId, @Param("from") LocalDateTime from,
			@Param("to") LocalDateTime to);

	List<PeriodAttemptRow> findAttemptsInRange(@Param("childId") Long childId, @Param("from") LocalDateTime from,
			@Param("to") LocalDateTime to);

	List<PeriodAlertRow> findAlertsInRange(@Param("childId") Long childId, @Param("from") LocalDateTime from,
			@Param("to") LocalDateTime to);

	void insertReport(Long sessionId);

	int markRegenerating(Long reportId);

	void updateDone(@Param("sessionId") Long sessionId, @Param("summary") String summary,
			@Param("homeMission") String homeMission, @Param("detail") String detail);

	int updateReview(@Param("reportId") Long reportId, @Param("reviewStatus") String reviewStatus,
			@Param("counselorReview") String counselorReview, @Param("reviewerName") String reviewerName,
			@Param("reviewedAt") LocalDateTime reviewedAt);

	OverallReviewRow findOverallReview(@Param("childId") Long childId, @Param("periodKey") String periodKey);

	void upsertOverallReview(OverallReviewRow review);

	void updateFailed(Long sessionId);

	int failInterrupted();

	void upsertLearningProfile(LearningProfileUpsert profile);
}
