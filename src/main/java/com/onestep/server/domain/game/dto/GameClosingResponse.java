package com.onestep.server.domain.game.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.onestep.server.infra.ai.dto.AiVideoLetter;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record GameClosingResponse(
		String status,
		String greetingText,
		String greetingAudioBase64,
		String speechHintText,
		String successText,
		String audioMimeType) {

	public static GameClosingResponse done() {
		return new GameClosingResponse("DONE", null, null, null, null, null);
	}

	public static GameClosingResponse ready(AiVideoLetter.PrepareResponse prepare) {
		return new GameClosingResponse("READY", prepare.greetingText(), prepare.greetingAudioBase64(),
				prepare.speechHintText(), prepare.successText(), prepare.audioMimeType());
	}
}
