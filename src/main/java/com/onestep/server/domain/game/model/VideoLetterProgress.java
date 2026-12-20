package com.onestep.server.domain.game.model;

import java.util.List;
import java.util.stream.Stream;

public record VideoLetterProgress(List<VideoLetterAttempt> attempts) {

	private static final int MAX_CHANCES = 3;
	private static final int MODEL_ANSWER_CHANCE = 2;

	public VideoLetterProgress with(VideoLetterAttempt attempt) {
		return new VideoLetterProgress(Stream.concat(attempts.stream(), Stream.of(attempt)).toList());
	}

	public int nextAttemptNo() {
		return attempts.size() + 1;
	}

	public int nextChanceNo() {
		return usedChances() + 1;
	}

	public int remainingChances() {
		return Math.max(0, MAX_CHANCES - usedChances());
	}

	public boolean isFinished() {
		return remainingChances() == 0
				|| attempts.stream().anyMatch(attempt -> attempt.getIsSuccess() || attempt.getIsBlocked());
	}

	public boolean isModelAnswerShown() {
		return usedChances() >= MODEL_ANSWER_CHANCE || (!attempts.isEmpty()
				&& VideoLetterException.NO_RESPONSE.name().equals(attempts.getLast().getExceptionType()));
	}

	private int usedChances() {
		return (int) attempts.stream().filter(attempt -> attempt.getExceptionType() == null).count();
	}
}
