package com.onestep.server.domain.game.dto;

import com.onestep.server.infra.ai.dto.AiVideoLetter;

public record FeedbackAudioResponse(String kind, String text, String audioBase64, String mimeType) {

	public static FeedbackAudioResponse from(AiVideoLetter.FeedbackAudio audio) {
		return new FeedbackAudioResponse(audio.kind(), audio.text(), audio.audioBase64(), audio.mimeType());
	}
}
