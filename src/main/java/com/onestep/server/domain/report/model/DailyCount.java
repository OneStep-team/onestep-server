package com.onestep.server.domain.report.model;

import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class DailyCount {

	private LocalDate practiceDate;
	private int count;
}
