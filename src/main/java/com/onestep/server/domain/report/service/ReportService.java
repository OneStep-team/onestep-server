package com.onestep.server.domain.report.service;

import com.onestep.server.domain.game.mapper.GameMapper;
import com.onestep.server.domain.game.model.AlertRow;
import com.onestep.server.domain.game.model.AnswerRow;
import com.onestep.server.domain.game.model.ChatTurn;
import com.onestep.server.domain.game.model.LearningProfileRow;
import com.onestep.server.domain.game.model.VideoLetterAttempt;
import com.onestep.server.domain.member.mapper.ChildProfileMapper;
import com.onestep.server.domain.member.mapper.MemberMapper;
import com.onestep.server.domain.member.model.ChildProfile;
import com.onestep.server.domain.report.dto.OverallReviewRequest;
import com.onestep.server.domain.report.dto.ReportDetailResponse;
import com.onestep.server.domain.report.dto.ReportDetailResponse.AlertMetric;
import com.onestep.server.domain.report.dto.ReportDetailResponse.AttemptMetric;
import com.onestep.server.domain.report.dto.ReportDetailResponse.ClinicalMetricsDto;
import com.onestep.server.domain.report.dto.ReportDetailResponse.TurnMetric;
import com.onestep.server.domain.report.dto.ReportOverviewResponse;
import com.onestep.server.domain.report.dto.ReportOverviewResponse.ChildInfo;
import com.onestep.server.domain.report.dto.ReportOverviewResponse.EmotionStatRow;
import com.onestep.server.domain.report.dto.ReportOverviewResponse.LatestHomeMission;
import com.onestep.server.domain.report.dto.ReportOverviewResponse.OverallReview;
import com.onestep.server.domain.report.dto.ReportOverviewResponse.SafetyAlertItem;
import com.onestep.server.domain.report.dto.ReportReviewRequest;
import com.onestep.server.domain.report.dto.WeeklyPracticeResponse;
import com.onestep.server.domain.report.error.ReportErrorCode;
import com.onestep.server.domain.report.event.ReportRequestedEvent;
import com.onestep.server.domain.report.mapper.ReportMapper;
import com.onestep.server.domain.report.model.DailyCount;
import com.onestep.server.domain.report.model.OverallReviewRow;
import com.onestep.server.domain.report.model.PeriodAlertRow;
import com.onestep.server.domain.report.model.PeriodAttemptRow;
import com.onestep.server.domain.report.model.ReportRow;
import com.onestep.server.domain.report.model.ReportSummary;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import com.onestep.server.global.json.JsonConverter;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportService {

	private static final List<String> EMOTION_ORDER = List.of("HAPPY", "NEUTRAL", "SURPRISED", "ANGRY", "SAD");
	private static final Map<String, String> EMOTION_KO = Map.of(
			"HAPPY", "기쁨",
			"SAD", "슬픔",
			"ANGRY", "화남",
			"SURPRISED", "놀람",
			"NEUTRAL", "차분함");

	private final ReportMapper reportMapper;
	private final MemberMapper memberMapper;
	private final ChildProfileMapper childProfileMapper;
	private final GameMapper gameMapper;
	private final JsonConverter jsonConverter;
	private final Clock clock;
	private final ApplicationEventPublisher eventPublisher;

	@Transactional(readOnly = true)
	public List<ReportSummary> getReports(Long memberId) {
		requireActiveMember(memberId);
		return reportMapper.findByMemberId(memberId);
	}

	@Transactional(readOnly = true)
	public ReportDetailResponse getReport(Long memberId, Long reportId) {
		requireActiveMember(memberId);
		ReportRow report = getOwnedReport(memberId, reportId);
		return ReportDetailResponse.from(report, buildClinicalMetrics(report));
	}

	@Transactional
	public ReportDetailResponse saveReportReview(Long memberId, Long reportId, ReportReviewRequest request) {
		requireActiveMember(memberId);
		ReportRow report = getOwnedReport(memberId, reportId);
		if (!"DONE".equals(report.getStatus())) {
			throw new BusinessException(ReportErrorCode.REVIEW_NOT_READY);
		}
		String reviewJson = jsonConverter.write(request);
		String reviewerName = normalizeBlank(request.reviewerName());
		LocalDateTime reviewedAt = "APPROVED".equals(request.reviewStatus())
				? LocalDateTime.now(clock)
				: report.getReviewedAt();
		int updated = reportMapper.updateReview(reportId, request.reviewStatus(), reviewJson, reviewerName, reviewedAt);
		if (updated == 0) {
			throw new BusinessException(ReportErrorCode.REVIEW_NOT_READY);
		}
		ReportRow refreshed = reportMapper.findById(reportId);
		return ReportDetailResponse.from(refreshed, buildClinicalMetrics(refreshed));
	}

	@Transactional(readOnly = true)
	public ReportOverviewResponse getOverview(Long memberId, String rawPeriod) {
		requireActiveMember(memberId);
		String periodKey = "4W".equalsIgnoreCase(rawPeriod) ? "4W" : "1W";
		int days = "4W".equals(periodKey) ? 28 : 7;

		LocalDate today = LocalDate.now(clock);
		LocalDate fromDate = today.minusDays(days - 1L);
		LocalDateTime from = fromDate.atStartOfDay();
		LocalDateTime to = today.plusDays(1L).atStartOfDay();
		LocalDateTime prevFrom = fromDate.minusDays(days).atStartOfDay();

		WeeklyPracticeResponse weekly = getWeeklyPractice(memberId);
		List<ReportSummary> periodReports = reportMapper.findByMemberIdInRange(memberId, from, to);
		List<ReportSummary> prevReports = reportMapper.findByMemberIdInRange(memberId, prevFrom, from);
		List<ReportSummary> allRecent = reportMapper.findByMemberId(memberId);
		List<ReportSummary> recentSessions = allRecent.size() <= 6 ? allRecent : allRecent.subList(0, 6);

		ChildProfile child = firstActiveChild(memberId);
		ChildInfo childInfo = child == null ? null : new ChildInfo(
				child.getChildId(),
				child.getNickname(),
				Period.between(child.getBirthDate(), today).getYears(),
				child.getCommLevel());

		List<PeriodAttemptRow> attempts = child == null ? List.of() : reportMapper.findAttemptsInRange(child.getChildId(), from, to);
		List<PeriodAttemptRow> prevAttempts = child == null ? List.of() : reportMapper.findAttemptsInRange(child.getChildId(), prevFrom, from);
		List<PeriodAlertRow> periodAlerts = child == null ? List.of() : reportMapper.findAlertsInRange(child.getChildId(), from, to);

		int totalSeconds = periodReports.stream()
				.map(ReportSummary::getDurationSeconds)
				.filter(Objects::nonNull)
				.mapToInt(Integer::intValue)
				.sum();
		int totalMinutes = totalSeconds == 0 ? 0 : Math.max(1, Math.round(totalSeconds / 60f));

		Double avgFirstTry = averageDouble(periodReports.stream()
				.map(ReportSummary::getFirstTryAccuracy)
				.filter(Objects::nonNull)
				.toList());
		Double avgEye = averageDouble(attempts.stream()
				.map(PeriodAttemptRow::getEyeContactRatio)
				.filter(Objects::nonNull)
				.toList());
		if (avgEye == null) {
			avgEye = averageDouble(periodReports.stream()
					.map(ReportSummary::getAvgEyeContactRatio)
					.filter(Objects::nonNull)
					.toList());
		}
		Double prevAvgEye = averageDouble(prevAttempts.stream()
				.map(PeriodAttemptRow::getEyeContactRatio)
				.filter(Objects::nonNull)
				.toList());
		Double eyeDelta = (avgEye != null && prevAvgEye != null) ? round1(avgEye - prevAvgEye) : null;

		Double avgWordCount = averageDouble(attempts.stream()
				.map(PeriodAttemptRow::getSpeechText)
				.filter(s -> s != null && !s.isBlank())
				.map(s -> (double) countWords(s))
				.toList());

		LearningProfileRow learningProfile = child == null ? null : gameMapper.findLearningProfile(child.getChildId());
		List<EmotionStatRow> emotionStats = buildEmotionStats(attempts, learningProfile);
		String topConfusedPair = resolveTopConfusedPair(attempts, learningProfile);

		String latestParentSummary = null;
		LatestHomeMission latestHomeMission = null;
		ReportSummary latestDone = allRecent.stream()
				.filter(r -> "DONE".equals(r.getStatus()))
				.findFirst()
				.orElse(null);
		if (latestDone != null) {
			ReportRow detailRow = reportMapper.findById(latestDone.getReportId());
			if (detailRow != null) {
				Map<?, ?> detailMap = safeReadMap(detailRow.getDetail());
				if (detailMap != null) {
					Object ps = detailMap.get("parentStrengthSummary");
					if (ps instanceof String str && !str.isBlank()) {
						latestParentSummary = str.trim();
					}
					Object missionsObj = detailMap.get("homeMissions");
					if (missionsObj instanceof List<?> missions && !missions.isEmpty() && missions.get(0) instanceof Map<?, ?> m) {
						latestHomeMission = new LatestHomeMission(
								detailRow.getReportId(),
								asString(m.get("title"), "가정 연계 활동"),
								asString(m.get("targetSkill"), detailRow.getTargetSkill()),
								asInt(m.get("durationMinutes"), 5),
								asString(m.get("situationAndPrep"), ""));
					}
				}
				if (latestParentSummary == null) {
					latestParentSummary = detailRow.getSummary();
				}
			}
		}

		List<SafetyAlertItem> safetyAlerts = periodAlerts.stream()
				.map(a -> new SafetyAlertItem(
						a.getAlertId(), a.getSessionId(), a.getTopicTitle(), a.getPlaceName(),
						a.getNpcEmotion(), a.getSource(), a.getCategory(), a.getCreatedAt()))
				.toList();

		String aiDraftAssessment = buildDraftAssessment(periodKey, periodReports.size(), avgFirstTry, avgEye, eyeDelta,
				avgWordCount, emotionStats, safetyAlerts.size());
		String aiDraftPlan = buildDraftPlan(emotionStats, topConfusedPair, safetyAlerts.size());

		OverallReviewRow savedReviewRow = child == null ? null : reportMapper.findOverallReview(child.getChildId(), periodKey);
		OverallReview review = savedReviewRow == null ? null : new OverallReview(
				savedReviewRow.getReviewStatus(),
				savedReviewRow.getAssessment(),
				savedReviewRow.getPlan(),
				savedReviewRow.getOrgName(),
				savedReviewRow.getReviewerName(),
				savedReviewRow.getReviewedAt());

		return new ReportOverviewResponse(
				periodKey, fromDate, today, childInfo, weekly,
				periodReports.size(), prevReports.size(), totalMinutes,
				avgFirstTry, avgEye, eyeDelta, avgWordCount,
				emotionStats, topConfusedPair, latestParentSummary, latestHomeMission,
				recentSessions, safetyAlerts, aiDraftAssessment, aiDraftPlan, review);
	}

	@Transactional
	public ReportOverviewResponse saveOverallReview(Long memberId, OverallReviewRequest request) {
		requireActiveMember(memberId);
		ChildProfile child = firstActiveChild(memberId);
		if (child == null) {
			throw new BusinessException(CommonErrorCode.NOT_FOUND);
		}
		String periodKey = "4W".equalsIgnoreCase(request.period()) ? "4W" : "1W";
		OverallReviewRow existing = reportMapper.findOverallReview(child.getChildId(), periodKey);
		LocalDateTime reviewedAt = "APPROVED".equals(request.reviewStatus())
				? LocalDateTime.now(clock)
				: (existing != null ? existing.getReviewedAt() : null);

		reportMapper.upsertOverallReview(OverallReviewRow.builder()
				.childId(child.getChildId())
				.periodKey(periodKey)
				.reviewStatus(request.reviewStatus())
				.assessment(normalizeBlank(request.assessment()))
				.plan(normalizeBlank(request.plan()))
				.orgName(normalizeBlank(request.orgName()))
				.reviewerName(normalizeBlank(request.reviewerName()))
				.reviewedAt(reviewedAt)
				.build());
		return getOverview(memberId, periodKey);
	}

	@Transactional
	public void regenerate(Long memberId, Long reportId) {
		requireActiveMember(memberId);
		ReportRow report = getOwnedReport(memberId, reportId);
		if (!"FAILED".equals(report.getStatus()) || reportMapper.markRegenerating(reportId) == 0) {
			throw new BusinessException(ReportErrorCode.INVALID_STATUS);
		}
		eventPublisher.publishEvent(new ReportRequestedEvent(report.getSessionId()));
	}

	@Transactional(readOnly = true)
	public WeeklyPracticeResponse getWeeklyPractice(Long memberId) {
		requireActiveMember(memberId);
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

	private ClinicalMetricsDto buildClinicalMetrics(ReportRow report) {
		List<ChatTurn> turns = gameMapper.findTurns(report.getSessionId());
		List<AnswerRow> answers = gameMapper.findAnswers(report.getSessionId());
		List<VideoLetterAttempt> videoAttempts = gameMapper.findAttempts(report.getSessionId());
		List<AlertRow> alerts = gameMapper.findAlerts(report.getSessionId());

		List<TurnMetric> turnMetrics = new ArrayList<>();
		long firstOkCount = 0;
		List<String> observedFunctions = new ArrayList<>();

		for (ChatTurn turn : turns) {
			if ("CLOSING".equals(turn.getTurnRole())) {
				continue;
			}
			List<AnswerRow> turnAnswers = answers.stream()
					.filter(a -> Objects.equals(a.getTurnNo(), turn.getTurnNo()))
					.sorted(Comparator.comparingInt(AnswerRow::getAttemptNo))
					.toList();
			boolean firstOk = turnAnswers.stream()
					.anyMatch(a -> a.getAttemptNo() == 1 && Boolean.TRUE.equals(a.getIsCorrect()));
			if (firstOk) {
				firstOkCount++;
				if ("EMOTION".equals(turn.getTurnRole())) {
					observedFunctions.add("감정 명명");
				} else if ("SITUATION".equals(turn.getTurnRole())) {
					observedFunctions.add("원인 추론");
				}
			}
			boolean hasUnknown = turnAnswers.stream().anyMatch(a -> Boolean.TRUE.equals(a.getIsUnknown()));
			int maxAttempt = turnAnswers.stream().mapToInt(AnswerRow::getAttemptNo).max().orElse(0);
			String promptCode = firstOk ? "I"
					: maxAttempt >= 3 ? "Vis"
					: (hasUnknown || maxAttempt >= 2) ? "V"
					: "-";
			Double latency = averageDouble(turnAnswers.stream()
					.map(AnswerRow::getResponseLatencyMs)
					.filter(Objects::nonNull)
					.map(Integer::doubleValue)
					.toList());
			String note = switch (promptCode) {
				case "I" -> "단서 기반 독립 정반응";
				case "Vis" -> "시각적 강조 촉구 후 정반응";
				case "V" -> hasUnknown ? "도움 요청('잘 모르겠어') 후 해결" : "언어적 힌트 제공 후 정반응";
				default -> "기록 없음";
			};
			turnMetrics.add(new TurnMetric(
					turn.getTurnNo(), turn.getTurnRole(), firstOk, turnAnswers.size(), promptCode, latency, note));
		}

		Double firstTryAccuracy = turnMetrics.isEmpty() ? null : round1((firstOkCount * 100.0) / turnMetrics.size());

		Set<String> confused = new LinkedHashSet<>();
		List<AttemptMetric> attemptMetrics = new ArrayList<>();
		List<Double> eyes = new ArrayList<>();
		List<Double> words = new ArrayList<>();
		boolean videoSucceeded = false;

		for (VideoLetterAttempt a : videoAttempts) {
			boolean noFace = "NO_FACE".equals(a.getExceptionType());
			if (!noFace && a.getEyeContactRatio() != null) {
				eyes.add(a.getEyeContactRatio());
			}
			Integer wc = (a.getSpeechText() == null || a.getSpeechText().isBlank()) ? null : countWords(a.getSpeechText());
			if (wc != null && wc > 0) {
				words.add(wc.doubleValue());
			}
			if (Boolean.TRUE.equals(a.getIsSuccess())) {
				videoSucceeded = true;
			}
			if (!noFace && a.getTargetEmotion() != null && a.getDetectedEmotion() != null
					&& !a.getTargetEmotion().equals(a.getDetectedEmotion())) {
				confused.add(emotionKo(a.getTargetEmotion()) + " ↔ " + emotionKo(a.getDetectedEmotion()));
			}
			attemptMetrics.add(new AttemptMetric(
					a.getAttemptNo(),
					Boolean.TRUE.equals(a.getIsGuided()),
					a.getTargetEmotion(),
					a.getDetectedEmotion(),
					a.getConfidence(),
					a.getEyeContactRatio(),
					wc,
					a.getSpeechText(),
					Boolean.TRUE.equals(a.getIsSuccess()),
					Boolean.TRUE.equals(a.getIsBlocked()),
					a.getExceptionType()));
		}

		if (videoSucceeded && report.getTargetSkill() != null && !report.getTargetSkill().isBlank()) {
			observedFunctions.add(report.getTargetSkill() + " 표현");
		}

		String goalStatus;
		String goalDetail;
		boolean receptiveStrong = !turnMetrics.isEmpty() && firstTryAccuracy != null && firstTryAccuracy >= 99.0;
		boolean receptivePartial = !turnMetrics.isEmpty() && firstTryAccuracy != null && firstTryAccuracy >= 50.0;
		if (attemptMetrics.isEmpty()) {
			goalStatus = receptiveStrong ? "달성" : (receptivePartial ? "부분 달성" : "미달성");
			goalDetail = "수용 " + firstOkCount + "/" + turnMetrics.size() + " 독립 (대화 회기)";
		} else if (receptiveStrong && videoSucceeded) {
			goalStatus = "달성";
			goalDetail = "수용 " + firstOkCount + "/" + turnMetrics.size() + " 독립, 표현 충족";
		} else if (receptivePartial || videoSucceeded) {
			goalStatus = "부분 달성";
			goalDetail = "수용 " + firstOkCount + "/" + turnMetrics.size() + " 독립, 표현 "
					+ (videoSucceeded ? "충족" : "추가 연습 필요");
		} else {
			goalStatus = "미달성";
			goalDetail = "수용 " + firstOkCount + "/" + turnMetrics.size() + " 독립, 표현 미충족";
		}

		List<AlertMetric> alertMetrics = alerts.stream()
				.map(a -> new AlertMetric(a.getSource(), a.getCategory(), a.getCreatedAt()))
				.toList();

		return new ClinicalMetricsDto(
				firstTryAccuracy,
				averageDouble(eyes),
				averageDouble(words),
				goalStatus,
				goalDetail,
				observedFunctions,
				List.copyOf(confused),
				turnMetrics,
				attemptMetrics,
				alertMetrics);
	}

	private List<EmotionStatRow> buildEmotionStats(List<PeriodAttemptRow> attempts, LearningProfileRow profile) {
		Map<String, List<PeriodAttemptRow>> byEmotion = new LinkedHashMap<>();
		for (String emo : EMOTION_ORDER) {
			byEmotion.put(emo, new ArrayList<>());
		}
		for (PeriodAttemptRow a : attempts) {
			if (a.getTargetEmotion() != null && byEmotion.containsKey(a.getTargetEmotion())) {
				byEmotion.get(a.getTargetEmotion()).add(a);
			}
		}

		Map<?, ?> profileStats = profile == null ? null : safeReadMap(profile.getEmotionStats());
		Map<?, ?> profileConfused = profile == null ? null : safeReadMap(profile.getConfusedEmotionPairs());

		List<EmotionStatRow> rows = new ArrayList<>();
		for (String emo : EMOTION_ORDER) {
			List<PeriodAttemptRow> list = byEmotion.get(emo);
			int count = list.size();
			Integer successRate = null;
			Double avgEye = null;
			String confusedWith = null;

			if (count > 0) {
				long ok = list.stream().filter(a -> Boolean.TRUE.equals(a.getIsSuccess())).count();
				successRate = (int) Math.round((ok * 100.0) / count);
				avgEye = averageDouble(list.stream()
						.map(PeriodAttemptRow::getEyeContactRatio)
						.filter(Objects::nonNull)
						.toList());
				confusedWith = list.stream()
						.map(PeriodAttemptRow::getDetectedEmotion)
						.filter(d -> d != null && !d.equals(emo))
						.findFirst()
						.orElse(null);
			} else if (profileStats != null && profileStats.get(emo) instanceof Map<?, ?> stat) {
				count = asInt(stat.get("attempts"), 0);
				Object sr = stat.get("successRate");
				if (sr instanceof Number n) {
					double v = n.doubleValue();
					successRate = (int) Math.round(v <= 1.0 && v > 0.0 ? v * 100.0 : v);
				}
			}

			if (confusedWith == null && profileConfused != null && profileConfused.get(emo) instanceof String c) {
				confusedWith = c;
			}
			rows.add(new EmotionStatRow(emo, count, successRate, avgEye, confusedWith));
		}
		return rows;
	}

	private String resolveTopConfusedPair(List<PeriodAttemptRow> attempts, LearningProfileRow profile) {
		Map<String, Integer> pairCounts = new LinkedHashMap<>();
		for (PeriodAttemptRow a : attempts) {
			if (a.getTargetEmotion() != null && a.getDetectedEmotion() != null
					&& !a.getTargetEmotion().equals(a.getDetectedEmotion())) {
				String pair = emotionKo(a.getTargetEmotion()) + " · " + emotionKo(a.getDetectedEmotion());
				pairCounts.merge(pair, 1, Integer::sum);
			}
		}
		if (!pairCounts.isEmpty()) {
			return pairCounts.entrySet().stream()
					.max(Map.Entry.comparingByValue())
					.map(Map.Entry::getKey)
					.orElse(null);
		}
		if (profile != null && profile.getConfusedEmotionPairs() != null) {
			Map<?, ?> map = safeReadMap(profile.getConfusedEmotionPairs());
			if (map != null && !map.isEmpty()) {
				Map.Entry<?, ?> first = map.entrySet().iterator().next();
				if (first.getKey() instanceof String k && first.getValue() instanceof String v) {
					return emotionKo(k) + " · " + emotionKo(v);
				}
			}
		}
		return null;
	}

	private static String buildDraftAssessment(String periodKey, int sessionCount, Double avgFirstTry,
			Double avgEye, Double eyeDelta, Double avgWords, List<EmotionStatRow> emotionStats, int alertCount) {
		if (sessionCount == 0) {
			return "선택 기간 내 완료된 연습 회기가 아직 없습니다. 회기가 누적되면 정량 수행 추이와 감정별 분석이 자동으로 작성됩니다.";
		}
		String label = "4W".equals(periodKey) ? "최근 4주" : "최근 1주";
		StringBuilder sb = new StringBuilder();
		sb.append("%s간 총 %d회기 연습이 진행되었습니다.".formatted(label, sessionCount));
		if (avgFirstTry != null) {
			sb.append(" 평균 대화 1차 정반응률은 %.1f%%로 관찰되었습니다.".formatted(avgFirstTry));
		}
		if (avgEye != null) {
			sb.append(" 평균 눈맞춤 비율은 %.1f%%".formatted(avgEye));
			if (eyeDelta != null) {
				sb.append("(직전 동기간 대비 %+.1f%%p)".formatted(eyeDelta));
			}
			sb.append("입니다.");
		}
		if (avgWords != null) {
			sb.append(" 영상편지 평균 발화길이는 %.1f어절입니다.".formatted(avgWords));
		}
		emotionStats.stream()
				.filter(e -> e.attempts() > 0 && e.successRate() != null)
				.min(Comparator.comparingInt(EmotionStatRow::successRate))
				.ifPresent(weak -> sb.append(" %s 감정(%d%%)에서 추가적인 표정·화용 연습이 권장됩니다."
						.formatted(emotionKo(weak.emotion()), weak.successRate())));
		if (alertCount > 0) {
			sb.append(" 해당 기간 중 안전 관찰 알림이 %d건 기록되어 발화 맥락 확인이 필요합니다.".formatted(alertCount));
		}
		return sb.toString();
	}

	private static String buildDraftPlan(List<EmotionStatRow> emotionStats, String topConfusedPair, int alertCount) {
		String weakEmo = emotionStats.stream()
				.filter(e -> e.attempts() > 0 && e.successRate() != null)
				.min(Comparator.comparingInt(EmotionStatRow::successRate))
				.map(e -> emotionKo(e.emotion()))
				.orElse("슬픔");
		StringBuilder sb = new StringBuilder();
		sb.append("차기 회기에는 %s 감정 변별과 상황 공감 표현을 중심으로 단계적 촉구 소거(V→Vis→I)를 적용하는 것이 적절합니다."
				.formatted(weakEmo));
		if (topConfusedPair != null && !topConfusedPair.isBlank()) {
			sb.append(" 특히 자주 혼동되는 표정(%s)의 입꼬리·눈썹 단서를 비교하는 활동을 병행해 주세요.".formatted(topConfusedPair));
		}
		if (alertCount > 0) {
			sb.append(" 안전 관찰 이력이 있으므로 회기 전 짧은 호흡 대기 신호와 대안 요청 문장 모델링을 선제 적용해 주세요.");
		}
		return sb.toString();
	}

	private ChildProfile firstActiveChild(Long memberId) {
		List<ChildProfile> children = childProfileMapper.findActiveByMemberId(memberId);
		return children.isEmpty() ? null : children.get(0);
	}

	private void requireActiveMember(Long memberId) {
		if (memberMapper.findActiveById(memberId) == null) {
			throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
		}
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

	private Map<?, ?> safeReadMap(String json) {
		if (json == null || json.isBlank()) {
			return null;
		}
		try {
			return jsonConverter.read(json, Map.class);
		} catch (RuntimeException ignored) {
			return null;
		}
	}

	private static String emotionKo(String code) {
		return code == null ? "-" : EMOTION_KO.getOrDefault(code, code);
	}

	private static int countWords(String text) {
		String trimmed = text.trim();
		return trimmed.isEmpty() ? 0 : trimmed.split("\\s+").length;
	}

	private static Double averageDouble(List<Double> values) {
		if (values == null || values.isEmpty()) {
			return null;
		}
		double avg = values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
		return round1(avg);
	}

	private static double round1(double v) {
		return Math.round(v * 10.0) / 10.0;
	}

	private static String normalizeBlank(String s) {
		if (s == null || s.isBlank()) {
			return null;
		}
		return s.trim();
	}

	private static String asString(Object o, String fallback) {
		return o instanceof String s && !s.isBlank() ? s.trim() : fallback;
	}

	private static int asInt(Object o, int fallback) {
		return o instanceof Number n ? n.intValue() : fallback;
	}
}
