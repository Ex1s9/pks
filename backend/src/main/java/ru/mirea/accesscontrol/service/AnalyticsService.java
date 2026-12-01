package ru.mirea.accesscontrol.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.accesscontrol.domain.AccessRequest;
import ru.mirea.accesscontrol.domain.Zone;
import ru.mirea.accesscontrol.dto.analytics.AnalyticsDtos.SummaryResponse;
import ru.mirea.accesscontrol.repository.AccessRequestRepository;

@Service
public class AnalyticsService {
    private final AccessRequestRepository requests;

    public AnalyticsService(AccessRequestRepository requests) {
        this.requests = requests;
    }

    @Transactional(readOnly = true)
    public SummaryResponse summary() {
        List<AccessRequest> all = requests.findAll();
        long archived = 0;
        long urgent = 0;
        long totalDays = 0;
        Map<String, Long> byZone = new LinkedHashMap<>();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        Map<String, Long> byPriority = new LinkedHashMap<>();
        for (AccessRequest request : all) {
            if (request.isArchived()) {
                archived++;
            }
            if (request.isUrgent()) {
                urgent++;
            }
            totalDays += request.getAccessDays();
            increment(byStatus, request.getStatus().name());
            increment(byPriority, request.getPriority().name());
            for (Zone zone : request.getZones()) {
                increment(byZone, zone.getName());
            }
        }
        double average = 0;
        if (!all.isEmpty()) {
            average = (double) totalDays / all.size();
        }
        return new SummaryResponse(all.size(), all.size() - archived, archived, urgent, average,
                byZone, byStatus, byPriority);
    }

    private void increment(Map<String, Long> counts, String key) {
        counts.put(key, counts.getOrDefault(key, 0L) + 1);
    }
}
