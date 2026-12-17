package com.onestep.server.domain.game.service;

import com.onestep.server.domain.game.model.ChatTurn;
import com.onestep.server.global.json.JsonConverter;
import com.onestep.server.infra.ai.dto.AiDialogue;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatTurnConverter {

	private final JsonConverter jsonConverter;

	public ChatTurn toChatTurn(Long sessionId, AiDialogue.Turn turn) {
		return ChatTurn.builder()
				.sessionId(sessionId)
				.turnNo(turn.turnNo())
				.turnRole(turn.turnRole())
				.npcLine(turn.npcLine())
				.choices(jsonConverter.write(turn.choices()))
				.hint(turn.hint())
				.build();
	}

	public List<AiDialogue.Choice> readChoices(ChatTurn turn) {
		return jsonConverter.readList(turn.getChoices(), AiDialogue.Choice[].class);
	}
}
