package ru.mirea.accesscontrol.ui;

import ru.mirea.accesscontrol.exception.BusinessException;
import ru.mirea.accesscontrol.exception.EntityNotFoundException;
import ru.mirea.accesscontrol.service.AccessService;
import ru.mirea.accesscontrol.service.RequestService;
import ru.mirea.accesscontrol.service.UserService;
import ru.mirea.accesscontrol.service.ZoneService;
import ru.mirea.accesscontrol.util.DatabaseTables;
import ru.mirea.accesscontrol.util.ExcelExporter;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class MainMenu {

    private final UserMenu userMenu;
    private final RequestMenu requestMenu;
    private final SearchMenu searchMenu;
    private final FilterMenu filterMenu;
    private final StatisticsMenu statisticsMenu;
    private final UserService userService;
    private final ZoneService zoneService;
    private final RequestService requestService;
    private final AccessService accessService;
    private final ConsoleInput input;

    public MainMenu(
            UserMenu userMenu,
            RequestMenu requestMenu,
            SearchMenu searchMenu,
            FilterMenu filterMenu,
            StatisticsMenu statisticsMenu,
            UserService userService,
            ZoneService zoneService,
            RequestService requestService,
            AccessService accessService,
            ConsoleInput input
    ) {
        this.userMenu = userMenu;
        this.requestMenu = requestMenu;
        this.searchMenu = searchMenu;
        this.filterMenu = filterMenu;
        this.statisticsMenu = statisticsMenu;
        this.userService = userService;
        this.zoneService = zoneService;
        this.requestService = requestService;
        this.accessService = accessService;
        this.input = input;
    }

    public void run() {
        boolean open = true;
        while (open) {
            printMenu();
            int action = input.readInt("Выберите действие: ");
            try {
                switch (action) {
                    case 1 -> userMenu.run();
                    case 2 -> requestMenu.run();
                    case 3 -> searchMenu.run();
                    case 4 -> filterMenu.run();
                    case 5 -> statisticsMenu.show();
                    case 6 -> export();
                    case 7 -> showTables();
                    case 0 -> open = false;
                    default -> System.out.println("Ошибка: нет такого пункта меню.");
                }
            } catch (BusinessException | EntityNotFoundException e) {
                System.out.println("Ошибка: " + e.getMessage());
            }
        }
        System.out.println("Выход.");
    }

    private void printMenu() {
        System.out.println();
        System.out.println("======================================== СИСТЕМА КОНТРОЛЯ ДОСТУПА ========================================");
        System.out.println("1. Пользователи");
        System.out.println("2. Заявки");
        System.out.println("3. Поиск");
        System.out.println("4. Фильтрация");
        System.out.println("5. Статистика");
        System.out.println("6. Экспорт данных");
        System.out.println("7. Вывести таблицы базы данных");
        System.out.println("0. Выход");
    }

    private void export() {
        MenuSupport.run(() -> {
            try {
                Path file = ExcelExporter.export(
                        Path.of("access-control.xlsx"),
                        userService.findAll(),
                        zoneService.findAll(),
                        requestService.findAll(),
                        accessService.findAll()
                );
                System.out.println("Файл сохранён: " + file);
            } catch (IOException e) {
                System.out.println("Ошибка записи Excel-файла: " + e.getMessage());
            }
        });
    }

    private void showTables() {
        MenuSupport.run(() -> {
            List<String> tables = DatabaseTables.list();
            if (tables.isEmpty()) {
                System.out.println("Таблиц не найдено.");
                return;
            }
            for (String table : tables) {
                System.out.println(table);
            }
        });
    }
}
