package ru.mirea.accesscontrol.service;

import ru.mirea.accesscontrol.model.Access;
import ru.mirea.accesscontrol.model.Request;
import ru.mirea.accesscontrol.model.RequestStatus;

import java.sql.SQLException;
import java.util.List;

public class StatisticsService {

    private final UserService userService;
    private final ZoneService zoneService;
    private final RequestService requestService;
    private final AccessService accessService;

    public StatisticsService(
            UserService userService,
            ZoneService zoneService,
            RequestService requestService,
            AccessService accessService
    ) {
        this.userService = userService;
        this.zoneService = zoneService;
        this.requestService = requestService;
        this.accessService = accessService;
    }

    public Snapshot collect() throws SQLException {
        List<Request> requests = requestService.findAll();
        List<Access> accesses = accessService.findAll();
        long approved = count(requests, RequestStatus.APPROVED);
        int requestCount = requests.size();
        double approvedShare = requestCount == 0 ? 0 : (approved * 100.0) / requestCount;

        return new Snapshot(
                userService.findAll().size(),
                zoneService.findAll().size(),
                requestCount,
                count(requests, RequestStatus.NEW),
                count(requests, RequestStatus.IN_PROGRESS),
                approved,
                count(requests, RequestStatus.REJECTED),
                count(requests, RequestStatus.CANCELLED),
                accesses.size(),
                accesses.stream().filter(Access::isActive).count(),
                approvedShare
        );
    }

    private long count(List<Request> requests, RequestStatus status) {
        return requests.stream().filter(request -> request.getStatus() == status).count();
    }

    public record Snapshot(
            int users,
            int zones,
            int requests,
            long newRequests,
            long inProgress,
            long approved,
            long rejected,
            long cancelled,
            int accesses,
            long activeAccesses,
            double approvedShare
    ) {
    }
}
