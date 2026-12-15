package com.onestep.server.domain.alert.dto;

import com.onestep.server.domain.alert.model.AlertSummary;
import java.util.List;

public record AlertListResponse(int uncheckedCount, List<AlertSummary> alerts) {
}
