package ru.mirea.accesscontrol.ui;

import ru.mirea.accesscontrol.service.AccessService;
import ru.mirea.accesscontrol.service.RequestService;
import ru.mirea.accesscontrol.service.StatisticsService;
import ru.mirea.accesscontrol.service.UserService;
import ru.mirea.accesscontrol.service.ZoneService;

import java.sql.SQLException;

public class StatisticsMenu {

    private final StatisticsService statisticsService;

    public StatisticsMenu(
            UserService userService,
            ZoneService zoneService,
            RequestService requestService,
            AccessService accessService
    ) {
        this.statisticsService = new StatisticsService(userService, zoneService, requestService, accessService);
    }

    public void show() {
        MenuSupport.run(this::print);
    }

    private void print() throws SQLException {
        StatisticsService.Snapshot stats = statisticsService.collect();
        System.out.println("Всего пользователей: " + stats.users());
        System.out.println("Всего зон: " + stats.zones());
        System.out.println("Всего заявок: " + stats.requests());
        System.out.println("В работе: " + stats.inProgress());
        System.out.println("Согласованных: " + stats.approved());
        System.out.println("Отклонённых: " + stats.rejected());
        System.out.println("Отменённых: " + stats.cancelled());
        System.out.println("Выданных доступов: " + stats.accesses());
        System.out.println("Активных доступов: " + stats.activeAccesses());
    }
}
