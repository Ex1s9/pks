package ru.mirea.accesscontrol.dto.analytics;

import java.util.Map;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record SummaryResponse(
            long total,
            long active,
            long archived,
            long urgent,
            double averageAccessDays,
            Map<String, Long> byZone,
            Map<String, Long> byStatus,
            Map<String, Long> byPriority) {}
}
