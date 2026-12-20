package com.onestep.server.domain.game.service;

import com.onestep.server.domain.game.dto.FeedbackAudioResponse;
import com.onestep.server.domain.game.dto.VideoLetterRequest;
import com.onestep.server.domain.game.dto.VideoLetterResponse;
import com.onestep.server.domain.game.error.GameErrorCode;
import com.onestep.server.domain.game.mapper.GameMapper;
import com.onestep.server.domain.game.model.SessionRow;
import com.onestep.server.domain.game.model.VideoLetterAttempt;
import com.onestep.server.domain.game.model.VideoLetterException;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import com.onestep.server.infra.ai.AiCallException;
import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.infra.ai.dto.AiVideoLetter;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class GameVideoLetterService {

	private static final int MAX_ATTEMPTS = 3;
	private static final String DEFAULT_AUDIO_TYPE = "audio/webm";
	private static final Set<String> ALERT_CATEGORIES = Set.of("SELF_HARM", "VIOLENCE", "ANXIETY");

	private final GameMapper gameMapper;
	private final GameSessionReader sessionReader;
	private final AiClient aiClient;
	private final TransactionTemplate transactionTemplate;

	private volatile List<FeedbackAudioResponse> coachingPack;

	public List<FeedbackAudioResponse> getCoachingPack() {
		List<FeedbackAudioResponse> cached = coachingPack;
		if (cached != null) {
			return cached;
		}
		List<AiVideoLetter.FeedbackAudio> clips = aiClient.getCoachingPack();
		if (clips == null || clips.isEmpty()) {
			throw new AiCallException();
		}
		cached = clips.stream().map(FeedbackAudioResponse::from).toList();
		if (cached.stream().allMatch(clip -> clip.audioBase64() != null && !clip.audioBase64().isBlank())) {
			coachingPack = cached;
		}
		return cached;
	}

	public VideoLetterResponse submit(Long memberId, Long sessionId, VideoLetterRequest request, MultipartFile audio) {
		SessionRow session = sessionReader.getOwnedSession(memberId, sessionId);
		if (!"READY".equals(session.getStatus()) && !"CALL".equals(session.getStatus())) {
			throw new BusinessException(GameErrorCode.INVALID_STATUS);
		}
		List<VideoLetterAttempt> attempts = gameMapper.findAttempts(sessionId);
		if (attempts.size() >= MAX_ATTEMPTS || attempts.stream().anyMatch(VideoLetterAttempt::getIsSuccess)) {
			throw new BusinessException(GameErrorCode.INVALID_STATUS);
		}
		int attemptNo = attempts.size() + 1;
		boolean guided = !attempts.isEmpty() && isModelAnswerShown(attempts.getLast());

		AiVideoLetter.EvaluateResponse result = evaluate(session, attemptNo, guided, request, audio);
		if (result == null) {
			throw new AiCallException();
		}

		VideoLetterAttempt attempt = VideoLetterAttempt.builder()
				.sessionId(sessionId)
				.attemptNo(attemptNo)
				.isGuided(guided)
				.targetEmotion(session.getNpcEmotion())
				.detectedEmotion(result.detectedEmotion() != null ? result.detectedEmotion() : name(request.detectedEmotion()))
				.confidence(result.confidence() != null ? result.confidence() : request.confidence())
				.eyeContactRatio(result.eyeContactRatio() != null ? result.eyeContactRatio() : request.eyeContactRatio())
				.speechText(result.speechText())
				.isExpressionOk(result.isExpressionOk())
				.isSpeechOk(result.isSpeechOk())
				.isSuccess(result.isSuccess())
				.exceptionType(request.exceptionType() != null ? request.exceptionType().name() : result.exceptionType())
				.isBlocked(result.isBlocked())
				.build();

		transactionTemplate.executeWithoutResult(status -> {
			if ("READY".equals(session.getStatus())) {
				gameMapper.updateSessionStatus(sessionId, "CALL", null, false);
			}
			gameMapper.insertAttempt(attempt);
			if (result.isBlocked() && result.alertCategory() != null && ALERT_CATEGORIES.contains(result.alertCategory())) {
				gameMapper.insertAlert(sessionId, "VIDEO_LETTER", result.alertCategory());
			}
		});

		boolean finished = result.isSuccess() || attemptNo >= MAX_ATTEMPTS;
		return VideoLetterResponse.of(attemptNo, result, finished);
	}

	private AiVideoLetter.EvaluateResponse evaluate(SessionRow session, int attemptNo, boolean guided,
			VideoLetterRequest request, MultipartFile audio) {
		boolean hasAudio = audio != null && !audio.isEmpty();
		String filename = hasAudio && audio.getOriginalFilename() != null ? audio.getOriginalFilename() : "speech.webm";
		String contentType = hasAudio && audio.getContentType() != null ? audio.getContentType() : DEFAULT_AUDIO_TYPE;

		AiVideoLetter.EvaluateRequest metadata = new AiVideoLetter.EvaluateRequest(
				session.getSessionId(), attemptNo, guided, session.getNpcName(), session.getPlaceCode(),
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

	private static boolean isModelAnswerShown(VideoLetterAttempt last) {
		if (VideoLetterException.NO_RESPONSE.name().equals(last.getExceptionType())) {
			return true;
		}
		return last.getAttemptNo() == 2 && !VideoLetterException.NO_FACE.name().equals(last.getExceptionType());
	}

	private static String name(Enum<?> value) {
		return value == null ? null : value.name();
	}
}
