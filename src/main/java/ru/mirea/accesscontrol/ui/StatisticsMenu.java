package ru.mirea.accesscontrol.ui;

import ru.mirea.accesscontrol.model.Access;
import ru.mirea.accesscontrol.model.Request;
import ru.mirea.accesscontrol.model.RequestStatus;
import ru.mirea.accesscontrol.service.AccessService;
import ru.mirea.accesscontrol.service.RequestService;
import ru.mirea.accesscontrol.service.UserService;
import ru.mirea.accesscontrol.service.ZoneService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class StatisticsMenu {

    private final UserService userService;
    private final ZoneService zoneService;
    private final RequestService requestService;
    private final AccessService accessService;

    public StatisticsMenu(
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

    public void show() {
        MenuSupport.run(this::print);
    }

    private void print() throws SQLException {
        List<Request> requests = requestService.findAll();
        List<Access> accesses = accessService.findAll();
        long inProgress = count(requests, RequestStatus.IN_PROGRESS);
        long approved = count(requests, RequestStatus.APPROVED);
        long rejected = count(requests, RequestStatus.REJECTED);
        long cancelled = count(requests, RequestStatus.CANCELLED);
        long activeAccesses = accesses.stream()
                .filter(access -> access.getExpiresAt() == null || !access.getExpiresAt().isBefore(LocalDate.now()))
                .count();

        System.out.println("Всего пользователей: " + userService.findAll().size());
        System.out.println("Всего зон: " + zoneService.findAll().size());
        System.out.println("Всего заявок: " + requests.size());
        System.out.println("В работе: " + inProgress);
        System.out.println("Согласованных: " + approved);
        System.out.println("Отклонённых: " + rejected);
        System.out.println("Отменённых: " + cancelled);
        System.out.println("Выданных доступов: " + accesses.size());
        System.out.println("Активных доступов: " + activeAccesses);
    }

    private long count(List<Request> requests, RequestStatus status) {
        return requests.stream().filter(request -> request.getStatus() == status).count();
    }
}
