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

	public String writeTurns(List<AiDialogue.Turn> turns) {
		return turns == null || turns.isEmpty() ? null : jsonConverter.write(turns);
	}

	/** 저장해 둔 예비 대사에서 한 턴을 꺼낸다. 없으면 null */
	public AiDialogue.Turn readTurn(String turns, int turnNo) {
		if (turns == null) {
			return null;
		}
		return jsonConverter.readList(turns, AiDialogue.Turn[].class).stream()
				.filter(turn -> turn.turnNo() == turnNo)
				.findFirst()
				.orElse(null);
	}

	public List<AiDialogue.Choice> readChoices(ChatTurn turn) {
		return jsonConverter.readList(turn.getChoices(), AiDialogue.Choice[].class);
	}
}
