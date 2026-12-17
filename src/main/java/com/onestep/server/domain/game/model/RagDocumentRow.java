package com.onestep.server.domain.game.model;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class RagDocumentRow {

	private Long docId;
	private String placeCode;
	private String targetSkill;
	private String title;
	private String content;
	private String source;
}
