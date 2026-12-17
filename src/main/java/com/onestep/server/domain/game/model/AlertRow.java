package com.onestep.server.domain.game.model;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class AlertRow {

	private String source;
	private String category;
	private LocalDateTime createdAt;
}
