package ru.mirea.accesscontrol;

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
import ru.mirea.accesscontrol.service.UserService;
import ru.mirea.accesscontrol.service.ZoneService;
import ru.mirea.accesscontrol.ui.ConsoleInput;
import ru.mirea.accesscontrol.ui.FilterMenu;
import ru.mirea.accesscontrol.ui.MainMenu;
import ru.mirea.accesscontrol.ui.RequestMenu;
import ru.mirea.accesscontrol.ui.SearchMenu;
import ru.mirea.accesscontrol.ui.StatisticsMenu;
import ru.mirea.accesscontrol.ui.UserMenu;

public class Main {
    public static void main(String[] args) {
        ConsoleInput input = new ConsoleInput();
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

        MainMenu mainMenu = new MainMenu(
                new UserMenu(userService, roleService, input),
                new RequestMenu(requestService, zoneService, accessService, input),
                new SearchMenu(requestService, input),
                new FilterMenu(requestService, input),
                new StatisticsMenu(userService, zoneService, requestService, accessService),
                userService,
                zoneService,
                requestService,
                accessService,
                input
        );
        mainMenu.run();
    }
}
