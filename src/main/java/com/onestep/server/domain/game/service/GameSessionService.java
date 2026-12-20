package com.onestep.server.domain.game.service;

import com.onestep.server.domain.game.dto.GamePlaceResponse;
import com.onestep.server.domain.game.dto.GameSessionResponse;
import com.onestep.server.domain.game.dto.GameStartRequest;
import com.onestep.server.domain.game.dto.GameStartResponse;
import com.onestep.server.domain.game.dto.GameTurnResponse;
import com.onestep.server.domain.game.dto.TimingsResponse;
import com.onestep.server.domain.game.mapper.GameMapper;
import com.onestep.server.domain.game.model.CandidateTopic;
import com.onestep.server.domain.game.model.ChatTurn;
import com.onestep.server.domain.game.model.DefaultContent;
import com.onestep.server.domain.game.model.GameTopic;
import com.onestep.server.domain.game.model.LearningSession;
import com.onestep.server.domain.game.model.PlaceContext;
import com.onestep.server.domain.game.model.SessionRow;
import com.onestep.server.domain.game.model.SessionTopic;
import com.onestep.server.domain.member.model.ChildProfile;
import com.onestep.server.global.error.BusinessException;
import com.onestep.server.global.error.CommonErrorCode;
import com.onestep.server.global.json.JsonConverter;
import com.onestep.server.infra.ai.AiCallException;
import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.infra.ai.dto.AiDialogue;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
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
	private final ChatTurnConverter chatTurnConverter;
	private final JsonConverter jsonConverter;
	private final TransactionTemplate transactionTemplate;

	public List<GamePlaceResponse> getPlaces(Long memberId) {
		Map<Long, List<GameTopic>> topics = gameMapper.findTopics(memberId).stream()
				.collect(Collectors.groupingBy(GameTopic::getPlaceId));
		return gameMapper.findPlaces().stream()
				.map(place -> GamePlaceResponse.of(place, topics.getOrDefault(place.getPlaceId(), List.of())))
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
		CandidateTopic chosen = request.topicId() == null ? null : findTopic(candidates, request.topicId());

		LearningSession session = LearningSession.builder()
				.childId(child.getChildId())
				.placeId(place.getPlaceId())
				.build();
		gameMapper.insertSession(session);

		DialogueStart start = startDialogue(session.getSessionId(), child, place, candidates, chosen);

		transactionTemplate.executeWithoutResult(status -> {
			gameMapper.updateSessionStart(session.getSessionId(), start.topic(), start.fallback());
			gameMapper.insertTurn(chatTurnConverter.toChatTurn(session.getSessionId(), start.firstTurn()));
		});

		return new GameStartResponse(
				session.getSessionId(),
				start.topic().title(),
				start.topic().npcEmotion(),
				child.getCommLevel(),
				GameTurnResponse.from(start.firstTurn()),
				start.timings(),
				start.fallback());
	}

	public GameSessionResponse getSession(Long memberId, Long sessionId) {
		SessionRow session = sessionReader.getOwnedSession(memberId, sessionId);
		List<ChatTurn> turns = gameMapper.findTurns(sessionId);
		GameTurnResponse turn = turns.isEmpty() ? null
				: GameTurnResponse.of(turns.getLast(), chatTurnConverter.readChoices(turns.getLast()));
		return GameSessionResponse.of(session, turn, gameMapper.findAttempts(sessionId));
	}

	private DialogueStart startDialogue(Long sessionId, ChildProfile child, PlaceContext place,
			List<CandidateTopic> candidates, CandidateTopic chosen) {
		try {
			AiDialogue.DraftResponse draft = aiClient.createDraft(new AiDialogue.DraftRequest(
					sessionId,
					place.getCode(),
					place.getNpcName(),
					place.getNpcPersonality(),
					chosen == null ? null : toCandidate(chosen, place.getCode()),
					chosen == null,
					candidates.stream().map(topic -> toCandidate(topic, place.getCode())).toList(),
					aiContextFactory.recentTopics(child.getChildId()),
					aiContextFactory.childProfile(child.getChildId(), child.getNickname(), child.getBirthDate(),
							child.getCommLevel(), child.getInterests()),
					aiContextFactory.ragDocuments(place.getPlaceId()),
					place.getDefaultContent()));
			if (draft == null || draft.firstTurn() == null) {
				throw new AiCallException();
			}
			SessionTopic topic = draft.isFallback() ? defaultTopic(place, candidates)
					: chosen != null ? SessionTopic.from(chosen) : selectedTopic(candidates, draft);
			return new DialogueStart(topic, draft.firstTurn(), draft.isFallback(),
					TimingsResponse.of(draft.recommendedTimings(), child.getCommLevel()));
		} catch (AiCallException e) {
			DefaultContent content = jsonConverter.read(place.getDefaultContent(), DefaultContent.class);
			return new DialogueStart(defaultTopic(place, candidates), content.turn(1), true,
					TimingsResponse.of(child.getCommLevel()));
		}
	}

	private SessionTopic defaultTopic(PlaceContext place, List<CandidateTopic> candidates) {
		DefaultContent content = jsonConverter.read(place.getDefaultContent(), DefaultContent.class);
		return candidates.stream()
				.filter(candidate -> candidate.getIsDefault() && candidate.getNpcEmotion().equals(content.topicEmotion()))
				.findFirst()
				.map(SessionTopic::from)
				.orElseGet(() -> SessionTopic.from(candidates.getFirst()));
	}

	private static SessionTopic selectedTopic(List<CandidateTopic> candidates, AiDialogue.DraftResponse draft) {
		return candidates.stream()
				.filter(candidate -> candidate.getTopicId().equals(draft.selectedTopicId()))
				.findFirst()
				.map(SessionTopic::from)
				.orElseGet(() -> generatedTopic(draft));
	}

	private static SessionTopic generatedTopic(AiDialogue.DraftResponse draft) {
		SessionTopic topic = SessionTopic.generated(draft);
		if (!topic.isValid()) {
			throw new AiCallException();
		}
		return topic;
	}

	private static CandidateTopic findTopic(List<CandidateTopic> candidates, Long topicId) {
		return candidates.stream()
				.filter(candidate -> candidate.getTopicId().equals(topicId))
				.findFirst()
				.orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
	}

	private static AiDialogue.TopicCandidate toCandidate(CandidateTopic topic, String placeCode) {
		return new AiDialogue.TopicCandidate(topic.getTopicId(), placeCode, topic.getTitle(), topic.getNpcEmotion(),
				topic.getSituation(), topic.getTargetSkill(), topic.getDifficulty(), topic.getIsDefault());
	}

	private record DialogueStart(SessionTopic topic, AiDialogue.Turn firstTurn, boolean fallback,
			TimingsResponse timings) {
	}
}
