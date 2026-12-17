package com.onestep.server.domain.report.dto;

import java.util.List;

public record WeeklyPracticeResponse(int total, List<Integer> days) {
}
