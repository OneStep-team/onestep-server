package com.onestep.server.domain.game.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class SessionRow {

	private Long sessionId;
	private Long childId;
	private Long memberId;
	private Long topicId;
	private String status;
	private String closingChoice;
	private Boolean isFallback;
	private LocalDateTime startedAt;
	private LocalDateTime endedAt;
	private Long placeId;
	private String placeCode;
	private String defaultContent;
	private String backupTurns;
	private String npcName;
	private String topicTitle;
	private String topicSituation;
	private String npcEmotion;
	private String targetSkill;
	private String childNickname;
	private Integer commLevel;
	private LocalDate birthDate;
	private String interests;
}
