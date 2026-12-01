package ru.mirea.accesscontrol.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.mirea.accesscontrol.domain.AccessRequest;
import ru.mirea.accesscontrol.domain.RequestPriority;
import ru.mirea.accesscontrol.domain.RequestStatus;
import ru.mirea.accesscontrol.domain.Zone;
import ru.mirea.accesscontrol.domain.ZoneType;
import ru.mirea.accesscontrol.repository.AccessRequestRepository;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {
    @Mock
    private AccessRequestRepository requests;

    @Test
    void summaryCountsRequestsAndGroups() {
        Zone laboratory = new Zone();
        laboratory.setName("Laboratory");
        laboratory.setType(ZoneType.LABORATORY);

        AccessRequest active = request(false, true, 10, RequestStatus.NEW,
                RequestPriority.HIGH, laboratory);
        AccessRequest archived = request(true, false, 20, RequestStatus.APPROVED,
                RequestPriority.LOW, laboratory);
        when(requests.findAll()).thenReturn(List.of(active, archived));

        var summary = new AnalyticsService(requests).summary();

        assertThat(summary.total()).isEqualTo(2);
        assertThat(summary.active()).isEqualTo(1);
        assertThat(summary.archived()).isEqualTo(1);
        assertThat(summary.urgent()).isEqualTo(1);
        assertThat(summary.averageAccessDays()).isEqualTo(15);
        assertThat(summary.byZone()).containsEntry("Laboratory", 2L);
        assertThat(summary.byStatus()).containsEntry("NEW", 1L);
        assertThat(summary.byPriority()).containsEntry("HIGH", 1L);
    }

    private AccessRequest request(
            boolean archived, boolean urgent, int days, RequestStatus status,
            RequestPriority priority, Zone zone) {
        AccessRequest request = new AccessRequest();
        request.setArchived(archived);
        request.setUrgent(urgent);
        request.setAccessDays(days);
        request.setStatus(status);
        request.setPriority(priority);
        request.setZones(Set.of(zone));
        return request;
    }
}
