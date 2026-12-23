package com.onestep.server.domain.game.service;

import com.onestep.server.domain.game.dto.FeedbackAudioResponse;
import com.onestep.server.domain.game.dto.VideoLetterRequest;
import com.onestep.server.domain.game.dto.VideoLetterResponse;
import com.onestep.server.domain.game.error.GameErrorCode;
import com.onestep.server.domain.game.mapper.GameMapper;
import com.onestep.server.domain.game.model.SessionRow;
import com.onestep.server.domain.game.model.VideoLetterAttempt;
import com.onestep.server.domain.game.model.VideoLetterProgress;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import com.onestep.server.infra.ai.AiCallException;
import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.infra.ai.dto.AiVideoLetter;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class GameVideoLetterService {

	private static final String DEFAULT_AUDIO_TYPE = "audio/webm";
	private static final Set<String> ALERT_CATEGORIES = Set.of("SELF_HARM", "VIOLENCE", "ANXIETY");

	private final GameMapper gameMapper;
	private final GameSessionReader sessionReader;
	private final AiClient aiClient;
	private final SessionCompleter sessionCompleter;
	private final TransactionTemplate transactionTemplate;

	private final Map<String, List<FeedbackAudioResponse>> coachingPacks = new ConcurrentHashMap<>();

	public List<FeedbackAudioResponse> getCoachingPack(Long memberId, Long sessionId) {
		SessionRow session = sessionReader.getOwnedSession(memberId, sessionId);
		List<FeedbackAudioResponse> cached = coachingPacks.get(session.getPlaceCode());
		if (cached != null) {
			return cached;
		}
		List<AiVideoLetter.FeedbackAudio> clips = aiClient.getCoachingPack(session.getNpcName());
		if (clips == null || clips.isEmpty()) {
			throw new AiCallException();
		}
		cached = clips.stream().map(FeedbackAudioResponse::from).toList();
		if (cached.stream().allMatch(clip -> clip.audioBase64() != null && !clip.audioBase64().isBlank())) {
			coachingPacks.put(session.getPlaceCode(), cached);
		}
		return cached;
	}

	public VideoLetterResponse submit(Long memberId, Long sessionId, VideoLetterRequest request, MultipartFile audio) {
		SessionRow session = sessionReader.getOwnedSession(memberId, sessionId);
		if (!"READY".equals(session.getStatus()) && !"CALL".equals(session.getStatus())) {
			throw new BusinessException(GameErrorCode.INVALID_STATUS);
		}
		VideoLetterProgress progress = new VideoLetterProgress(gameMapper.findAttempts(sessionId));
		if (progress.isFinished()) {
			throw new BusinessException(GameErrorCode.INVALID_STATUS);
		}
		boolean guided = progress.isModelAnswerShown();

		AiVideoLetter.EvaluateResponse result = evaluate(session, progress.nextChanceNo(), guided, request, audio);
		if (result == null) {
			throw new AiCallException();
		}

		VideoLetterAttempt attempt = VideoLetterAttempt.builder()
				.sessionId(sessionId)
				.attemptNo(progress.nextAttemptNo())
				.isGuided(guided)
				.targetEmotion(session.getNpcEmotion())
				.detectedEmotion(result.detectedEmotion() != null ? result.detectedEmotion() : name(request.detectedEmotion()))
				.confidence(result.confidence() != null ? result.confidence() : request.confidence())
				.eyeContactRatio(result.eyeContactRatio() != null ? result.eyeContactRatio() : request.eyeContactRatio())
				.speechText(result.speechText())
				.speechStartLatencyMs(request.speechStartLatencyMs())
				.isLowVolume(request.lowVolumeDetected())
				.isExpressionOk(result.isExpressionOk())
				.isSpeechOk(result.isSpeechOk())
				.isSuccess(result.isSuccess())
				.exceptionType(result.exceptionType())
				.isBlocked(result.isBlocked())
				.build();

		VideoLetterProgress updatedProgress = transactionTemplate.execute(status -> {
			gameMapper.lockSession(sessionId);
			SessionRow latest = gameMapper.findSession(sessionId);
			if (latest == null || (!"READY".equals(latest.getStatus()) && !"CALL".equals(latest.getStatus()))) {
				throw new BusinessException(GameErrorCode.INVALID_STATUS);
			}
			VideoLetterProgress latestProgress = new VideoLetterProgress(gameMapper.findAttempts(sessionId));
			if (latestProgress.isFinished() || latestProgress.nextAttemptNo() != attempt.getAttemptNo()) {
				throw new BusinessException(GameErrorCode.INVALID_STATUS);
			}
			if ("READY".equals(latest.getStatus())) {
				gameMapper.updateSessionStatus(sessionId, "CALL", null, false);
			}
			gameMapper.insertAttempt(attempt);
			if (result.isBlocked() && result.alertCategory() != null && ALERT_CATEGORIES.contains(result.alertCategory())) {
				gameMapper.insertAlert(sessionId, "VIDEO_LETTER", result.alertCategory());
			}
			VideoLetterProgress progressAfter = latestProgress.with(attempt);
			if (progressAfter.isFinished()) {
				// 웹이 종료 요청을 못 보내고 닫혀도 리포트가 만들어지게 여기서 끝낸다.
				sessionCompleter.complete(sessionId, null);
			}
			return progressAfter;
		});

		return VideoLetterResponse.of(attempt.getAttemptNo(), result, updatedProgress);
	}

	private AiVideoLetter.EvaluateResponse evaluate(SessionRow session, int chanceNo, boolean guided,
			VideoLetterRequest request, MultipartFile audio) {
		boolean hasAudio = audio != null && !audio.isEmpty();
		String filename = hasAudio && audio.getOriginalFilename() != null ? audio.getOriginalFilename() : "speech.webm";
		String contentType = hasAudio && audio.getContentType() != null ? audio.getContentType() : DEFAULT_AUDIO_TYPE;

		AiVideoLetter.EvaluateRequest metadata = new AiVideoLetter.EvaluateRequest(
				session.getSessionId(), chanceNo, guided, session.getNpcName(), session.getPlaceCode(),
				session.getCommLevel(), session.getNpcEmotion(), session.getTopicTitle(), session.getTopicSituation(),
				session.getTargetSkill(), name(request.detectedEmotion()), request.confidence(),
				request.peakConfidence(), request.targetMatchRatio(), request.eyeContactRatio(),
				request.isExpressionOk(), request.expressionCue(),
				request.exceptionType() != null ? request.exceptionType().name() : null,
				null, hasAudio ? filename : null, hasAudio ? contentType : null, true,
				request.speechStartLatencyMs(), request.speechDurationMs(), request.targetMatchedDurationMs(),
				request.facePresenceRatio(), request.lowVolumeDetected(), request.emotionScores());

		if (!hasAudio) {
			return aiClient.evaluateVideoLetter(metadata);
		}
		try {
			return aiClient.evaluateVideoLetterAudio(metadata, audio.getBytes(), filename, contentType);
		} catch (IOException e) {
			throw new BusinessException(CommonErrorCode.INVALID_INPUT);
		}
	}

	private static String name(Enum<?> value) {
		return value == null ? null : value.name();
	}
}
