package com.onestep.server.domain.game.service;

import com.onestep.server.domain.game.dto.GamePlaceResponse;
import com.onestep.server.domain.game.dto.GameStartRequest;
import com.onestep.server.domain.game.dto.GameStartResponse;
import com.onestep.server.domain.game.dto.GameTurnResponse;
import com.onestep.server.domain.game.dto.TimingsResponse;
import com.onestep.server.domain.game.mapper.GameMapper;
import com.onestep.server.domain.game.model.CandidateTopic;
import com.onestep.server.domain.game.model.ChatTurn;
import com.onestep.server.domain.game.model.DefaultContent;
import com.onestep.server.domain.game.model.LearningSession;
import com.onestep.server.domain.game.model.PlaceContext;
import com.onestep.server.domain.member.model.ChildProfile;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import com.onestep.server.global.json.JsonConverter;
import com.onestep.server.infra.ai.AiCallException;
import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.infra.ai.dto.AiDialogue;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class GameSessionService {

	private final GameMapper gameMapper;
	private final GameSessionReader sessionReader;
	private final AiContextFactory aiContextFactory;
	private final AiClient aiClient;
	private final JsonConverter jsonConverter;
	private final TransactionTemplate transactionTemplate;

	public List<GamePlaceResponse> getPlaces() {
		return gameMapper.findPlaces().stream()
				.map(GamePlaceResponse::from)
				.toList();
	}

	public GameStartResponse startSession(Long memberId, GameStartRequest request) {
		ChildProfile child = sessionReader.getOwnedChild(memberId, request.childId());
		PlaceContext place = gameMapper.findPlaceContext(request.placeId());
		if (place == null) {
			throw new BusinessException(CommonErrorCode.NOT_FOUND);
		}
		List<CandidateTopic> candidates = gameMapper.findCandidateTopics(place.getPlaceId(), memberId);
		if (candidates.isEmpty()) {
			throw new BusinessException(CommonErrorCode.NOT_FOUND);
		}

		LearningSession session = LearningSession.builder()
				.childId(child.getChildId())
				.topicId(candidates.getFirst().getTopicId())
				.build();
		gameMapper.insertSession(session);

		DialogueStart start = startDialogue(session.getSessionId(), child, place, candidates);

		transactionTemplate.executeWithoutResult(status -> {
			gameMapper.updateSessionStart(session.getSessionId(), start.topic().getTopicId(), start.fallback());
			gameMapper.insertTurn(toChatTurn(session.getSessionId(), start.firstTurn()));
		});

		return new GameStartResponse(
				session.getSessionId(),
				start.topic().getTitle(),
				start.topic().getNpcEmotion(),
				GameTurnResponse.from(start.firstTurn()),
				start.timings(),
				start.fallback());
	}

	private DialogueStart startDialogue(Long sessionId, ChildProfile child, PlaceContext place,
			List<CandidateTopic> candidates) {
		try {
			AiDialogue.DraftResponse draft = aiClient.createDraft(new AiDialogue.DraftRequest(
					sessionId,
					place.getCode(),
					place.getNpcName(),
					place.getNpcPersonality(),
					null,
					candidates.stream().map(topic -> toCandidate(topic, place.getCode())).toList(),
					aiContextFactory.childProfile(child.getChildId(), child.getNickname(), child.getBirthDate(),
							child.getCommLevel(), child.getInterests()),
					aiContextFactory.ragDocuments(place.getPlaceId()),
					place.getDefaultContent()));
			if (draft == null || draft.firstTurn() == null) {
				throw new AiCallException();
			}
			CandidateTopic topic = candidates.stream()
					.filter(candidate -> candidate.getTopicId().equals(draft.selectedTopicId()))
					.findFirst()
					.orElse(candidates.getFirst());
			return new DialogueStart(topic, draft.firstTurn(), draft.isFallback(),
					TimingsResponse.of(draft.recommendedTimings(), child.getCommLevel()));
		} catch (AiCallException e) {
			DefaultContent content = jsonConverter.read(place.getDefaultContent(), DefaultContent.class);
			CandidateTopic topic = candidates.stream()
					.filter(candidate -> candidate.getIsDefault() && candidate.getNpcEmotion().equals(content.topicEmotion()))
					.findFirst()
					.orElse(candidates.getFirst());
			return new DialogueStart(topic, content.turn(1), true, TimingsResponse.of(child.getCommLevel()));
		}
	}

	private ChatTurn toChatTurn(Long sessionId, AiDialogue.Turn turn) {
		return ChatTurn.builder()
				.sessionId(sessionId)
				.turnNo(turn.turnNo())
				.turnRole(turn.turnRole())
				.npcLine(turn.npcLine())
				.choices(jsonConverter.write(turn.choices()))
				.hint(turn.hint())
				.build();
	}

	private static AiDialogue.TopicCandidate toCandidate(CandidateTopic topic, String placeCode) {
		return new AiDialogue.TopicCandidate(topic.getTopicId(), placeCode, topic.getTitle(), topic.getNpcEmotion(),
				topic.getSituation(), topic.getTargetSkill(), topic.getDifficulty(), topic.getIsDefault());
	}

	private record DialogueStart(CandidateTopic topic, AiDialogue.Turn firstTurn, boolean fallback,
			TimingsResponse timings) {
	}
}
