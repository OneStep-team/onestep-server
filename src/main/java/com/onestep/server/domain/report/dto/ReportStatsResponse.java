package com.onestep.server.domain.report.dto;

import com.onestep.server.domain.report.model.EmotionConfusion;
import com.onestep.server.domain.report.model.EmotionRate;
import java.util.List;

public record ReportStatsResponse(
		List<EmotionRate> emotionSuccessRates,
		List<EmotionConfusion> confusions,
		double eyeContactAvg,
		TurnAccuracy turnAccuracy,
		int unknownCount) {

	public record TurnAccuracy(double emotion, double situation, double reaction) {
	}
}
