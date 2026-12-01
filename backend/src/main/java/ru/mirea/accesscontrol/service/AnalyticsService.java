package ru.mirea.accesscontrol.service;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.accesscontrol.domain.AccessRequest;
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
        var all = requests.findAll();
        long archived = all.stream().filter(AccessRequest::isArchived).count();
        long urgent = all.stream().filter(AccessRequest::isUrgent).count();
        double average = all.stream().mapToInt(AccessRequest::getAccessDays).average().orElse(0);
        Map<String, Long> byZone = new LinkedHashMap<>();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        Map<String, Long> byPriority = new LinkedHashMap<>();
        all.forEach(request -> {
            byStatus.merge(request.getStatus().name(), 1L, Long::sum);
            byPriority.merge(request.getPriority().name(), 1L, Long::sum);
            request.getZones().forEach(zone -> byZone.merge(zone.getName(), 1L, Long::sum));
        });
        return new SummaryResponse(all.size(), all.size() - archived, archived, urgent, average,
                byZone, byStatus, byPriority);
    }
}
