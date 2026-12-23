package com.onestep.server.domain.game.service;

import com.onestep.server.domain.game.mapper.GameMapper;
import com.onestep.server.domain.game.model.LearningProfileRow;
import com.onestep.server.domain.weather.service.WeatherService;
import com.onestep.server.global.json.JsonConverter;
import com.onestep.server.infra.ai.dto.AiDialogue;
import com.onestep.server.infra.weather.Weather;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AiContextFactory {

	private final GameMapper gameMapper;
	private final JsonConverter jsonConverter;
	private final WeatherService weatherService;
	private final Clock clock;

	public AiDialogue.ChildProfile childProfile(Long childId, String nickname, LocalDate birthDate, int commLevel,
			String interests) {
		LearningProfileRow profile = gameMapper.findLearningProfile(childId);
		int age = Period.between(birthDate, LocalDate.now(clock)).getYears();
		Weather weather = weatherService.getForChild(childId);
		String weakestTargetSkill = gameMapper.findWeakestTargetSkill(childId);
		String weatherType = weather.type().name();
		if (profile == null) {
			return new AiDialogue.ChildProfile(childId, nickname, age, commLevel, interests, weatherType,
					weather.temperature(),
					0, null, null, null, null, null, null, null, weakestTargetSkill);
		}
		return new AiDialogue.ChildProfile(childId, nickname, age, commLevel, interests, weatherType,
				weather.temperature(),
				profile.getCompletedSessionCount(),
				jsonConverter.readTree(profile.getRecentTopicIds()),
				jsonConverter.readTree(profile.getConfusedEmotionPairs()),
				profile.getWeakTurnRole(),
				jsonConverter.readTree(profile.getRecentClosingChoices()),
				profile.getLastHomeMission(),
				jsonConverter.readTree(profile.getRecentEpisodeSummaries()),
				jsonConverter.readTree(profile.getEmotionStats()),
				weakestTargetSkill);
	}

	public List<AiDialogue.RecentTopic> recentTopics(Long childId) {
		return gameMapper.findRecentTopics(childId).stream()
				.map(topic -> new AiDialogue.RecentTopic(topic.getTitle(), topic.getNpcEmotion(),
						topic.getTargetSkill()))
				.toList();
	}

	public List<AiDialogue.RagDocument> ragDocuments(Long placeId) {
		return gameMapper.findRagDocuments(placeId).stream()
				.map(doc -> new AiDialogue.RagDocument(doc.getDocId(), doc.getPlaceCode(), doc.getTargetSkill(),
						doc.getTitle(), doc.getContent(), doc.getSource()))
				.toList();
	}
}
