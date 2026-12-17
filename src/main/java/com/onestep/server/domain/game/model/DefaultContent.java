package com.onestep.server.domain.game.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.onestep.server.infra.ai.dto.AiDialogue;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DefaultContent(String placeCode, String topicEmotion, List<AiDialogue.Turn> turns) {

	public AiDialogue.Turn turn(int turnNo) {
		return turns.stream()
				.filter(turn -> turn.turnNo() == turnNo)
				.findFirst()
				.orElseThrow();
	}
}
