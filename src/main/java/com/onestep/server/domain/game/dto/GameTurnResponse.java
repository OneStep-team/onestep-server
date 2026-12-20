package com.onestep.server.domain.game.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.onestep.server.domain.game.model.ChatTurn;
import com.onestep.server.infra.ai.dto.AiDialogue;
import java.util.List;

public record GameTurnResponse(int turnNo, String turnRole, String npcLine, List<Choice> choices) {

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record Choice(int index, String text, String emoji, String closingChoice) {
	}

	public static GameTurnResponse from(AiDialogue.Turn turn) {
		return new GameTurnResponse(turn.turnNo(), turn.turnRole(), turn.npcLine(), toChoices(turn.choices()));
	}

	public static GameTurnResponse of(ChatTurn turn, List<AiDialogue.Choice> choices) {
		return new GameTurnResponse(turn.getTurnNo(), turn.getTurnRole(), turn.getNpcLine(), toChoices(choices));
	}

	private static List<Choice> toChoices(List<AiDialogue.Choice> choices) {
		return choices.stream()
				.map(choice -> new Choice(choice.index(), choice.text(), choice.emoji(), choice.closingChoice()))
				.toList();
	}
}
