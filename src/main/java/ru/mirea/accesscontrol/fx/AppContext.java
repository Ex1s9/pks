package ru.mirea.accesscontrol.fx;

import ru.mirea.accesscontrol.fx.service.RequestViewService;
import ru.mirea.accesscontrol.repository.AccessHistoryRepository;
import ru.mirea.accesscontrol.repository.AccessRepository;
import ru.mirea.accesscontrol.repository.RequestRepository;
import ru.mirea.accesscontrol.repository.RequestZoneRepository;
import ru.mirea.accesscontrol.repository.RoleRepository;
import ru.mirea.accesscontrol.repository.UserRepository;
import ru.mirea.accesscontrol.repository.ZoneRepository;
import ru.mirea.accesscontrol.service.AccessService;
import ru.mirea.accesscontrol.service.RequestService;
import ru.mirea.accesscontrol.service.RoleService;
import ru.mirea.accesscontrol.service.StatisticsService;
import ru.mirea.accesscontrol.service.UserService;
import ru.mirea.accesscontrol.service.ZoneService;

public final class AppContext {

    private final UserService userService;
    private final ZoneService zoneService;
    private final RoleService roleService;
    private final RequestService requestService;
    private final AccessService accessService;
    private final StatisticsService statisticsService;
    private final RequestViewService requestViewService;

    private AppContext(
            UserService userService,
            ZoneService zoneService,
            RoleService roleService,
            RequestService requestService,
            AccessService accessService,
            StatisticsService statisticsService,
            RequestViewService requestViewService
    ) {
        this.userService = userService;
        this.zoneService = zoneService;
        this.roleService = roleService;
        this.requestService = requestService;
        this.accessService = accessService;
        this.statisticsService = statisticsService;
        this.requestViewService = requestViewService;
    }

    public static AppContext create() {
        RoleService roleService = new RoleService(new RoleRepository());
        UserService userService = new UserService(new UserRepository(), roleService);
        ZoneService zoneService = new ZoneService(new ZoneRepository());
        RequestZoneRepository requestZoneRepository = new RequestZoneRepository();
        RequestService requestService = new RequestService(
                new RequestRepository(),
                userService,
                roleService,
                zoneService,
                requestZoneRepository
        );
        AccessService accessService = new AccessService(
                new AccessRepository(),
                requestService,
                requestZoneRepository,
                new AccessHistoryRepository()
        );
        StatisticsService statisticsService = new StatisticsService(
                userService,
                zoneService,
                requestService,
                accessService
        );
        RequestViewService requestViewService = new RequestViewService(requestService, userService, roleService);
        return new AppContext(
                userService,
                zoneService,
                roleService,
                requestService,
                accessService,
                statisticsService,
                requestViewService
        );
    }

    public UserService userService() {
        return userService;
    }

    public ZoneService zoneService() {
        return zoneService;
    }

    public RoleService roleService() {
        return roleService;
    }

    public RequestService requestService() {
        return requestService;
    }

    public AccessService accessService() {
        return accessService;
    }

    public StatisticsService statisticsService() {
        return statisticsService;
    }

    public RequestViewService requestViewService() {
        return requestViewService;
    }
}
