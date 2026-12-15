package com.onestep.server.domain.alert.model;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class AlertSummary {

	private Long alertId;
	private Long sessionId;
	private String source;
	private String category;
	private Boolean isChecked;
	private LocalDateTime createdAt;
}
