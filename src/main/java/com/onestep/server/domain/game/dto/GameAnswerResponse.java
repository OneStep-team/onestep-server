package com.onestep.server.domain.game.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.onestep.server.domain.game.model.AnswerResult;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record GameAnswerResponse(
		AnswerResult result,
		String npcReaction,
		Boolean highlightCorrectChoice,
		GameTurnResponse nextTurn,
		Integer transitionDelayMs,
		String stabilizingMessage) {

	public static GameAnswerResponse correct(String npcReaction, GameTurnResponse nextTurn, int transitionDelayMs) {
		return new GameAnswerResponse(AnswerResult.CORRECT, npcReaction, null, nextTurn, transitionDelayMs, null);
	}

	public static GameAnswerResponse retry(AnswerResult result, String npcReaction, boolean highlightCorrectChoice) {
		return new GameAnswerResponse(result, npcReaction, highlightCorrectChoice, null, null, null);
	}

	public static GameAnswerResponse blocked(String stabilizingMessage) {
		return new GameAnswerResponse(AnswerResult.BLOCKED, null, null, null, null, stabilizingMessage);
	}
}
