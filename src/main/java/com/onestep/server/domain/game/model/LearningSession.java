package com.onestep.server.domain.game.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LearningSession {

	private Long sessionId;
	private Long childId;
	private Long placeId;
}
