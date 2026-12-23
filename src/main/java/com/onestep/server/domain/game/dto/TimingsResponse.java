package com.onestep.server.domain.game.dto;

import com.onestep.server.infra.ai.dto.AiDialogue;

public record TimingsResponse(
		int dialogueTransitionDelayMs,
		int vadSilenceEndMs,
		int noResponseThresholdMs,
		int preSpeechBufferMs,
		int minSpeechMs) {

	private static final int PRE_SPEECH_BUFFER_MS = 2000;
	private static final int MIN_SPEECH_MS = 200;

	public static TimingsResponse of(int commLevel) {
		return switch (commLevel) {
			case 1 -> new TimingsResponse(3500, 4500, 15000, PRE_SPEECH_BUFFER_MS, MIN_SPEECH_MS);
			case 3 -> new TimingsResponse(2000, 3000, 10000, PRE_SPEECH_BUFFER_MS, MIN_SPEECH_MS);
			default -> new TimingsResponse(2500, 3500, 12000, PRE_SPEECH_BUFFER_MS, MIN_SPEECH_MS);
		};
	}

	public static TimingsResponse of(AiDialogue.Timings timings, int commLevel) {
		TimingsResponse base = of(commLevel);
		if (timings == null) {
			return base;
		}
		return new TimingsResponse(
				orDefault(timings.dialogueTransitionDelayMs(), base.dialogueTransitionDelayMs()),
				orDefault(timings.vadSilenceEndMs(), base.vadSilenceEndMs()),
				orDefault(timings.noResponseThresholdMs(), base.noResponseThresholdMs()),
				orDefault(timings.preSpeechBufferMs(), base.preSpeechBufferMs()),
				orDefault(timings.minSpeechMs(), base.minSpeechMs()));
	}

	private static int orDefault(Integer value, int defaultValue) {
		return value == null ? defaultValue : value;
	}
}
