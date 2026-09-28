package ru.mirea.accesscontrol.ui;

import ru.mirea.accesscontrol.exception.BusinessException;
import ru.mirea.accesscontrol.exception.EntityNotFoundException;
import ru.mirea.accesscontrol.model.AppUser;
import ru.mirea.accesscontrol.model.Role;
import ru.mirea.accesscontrol.service.RoleService;
import ru.mirea.accesscontrol.service.UserService;

import java.sql.SQLException;
import java.util.List;

public class UserMenu {

    private final UserService userService;
    private final RoleService roleService;
    private final ConsoleInput input;

    public UserMenu(UserService userService, RoleService roleService, ConsoleInput input) {
        this.userService = userService;
        this.roleService = roleService;
        this.input = input;
    }

    public void run() {
        boolean open = true;
        while (open) {
            System.out.println();
            System.out.println("Пользователи");
            System.out.println("1. Показать всех");
            System.out.println("2. Найти по ID");
            System.out.println("3. Создать");
            System.out.println("4. Изменить");
            System.out.println("5. Удалить");
            System.out.println("0. Назад");
            int action = input.readInt("Выберите действие: ");

            switch (action) {
                case 1 -> runSafely(this::showAll);
                case 2 -> runSafely(this::showById);
                case 3 -> runSafely(this::create);
                case 4 -> runSafely(this::update);
                case 5 -> runSafely(this::delete);
                case 0 -> open = false;
                default -> System.out.println("Ошибка: нет такого пункта меню.");
            }
        }
    }

    private void showAll() throws SQLException {
        List<AppUser> users = userService.findAll();
        if (users.isEmpty()) {
            System.out.println("Пользователей нет.");
            return;
        }
        for (AppUser user : users) {
            printUser(user);
        }
    }

    private void showById() throws SQLException {
        int id = input.readInt("Введите ID: ");
        printUser(userService.findById(id));
    }

    private void create() throws SQLException {
        printRoles();
        int roleId = input.readInt("Введите ID роли: ");
        String fullName = input.readLine("Введите ФИО: ");
        AppUser user = userService.create(roleId, fullName);
        System.out.println("Пользователь создан.");
        printUser(user);
    }

    private void update() throws SQLException {
        int id = input.readInt("Введите ID пользователя: ");
        printRoles();
        int roleId = input.readInt("Введите ID роли: ");
        String fullName = input.readLine("Введите ФИО: ");
        AppUser user = userService.update(id, roleId, fullName);
        System.out.println("Пользователь изменён.");
        printUser(user);
    }

    private void delete() throws SQLException {
        int id = input.readInt("Введите ID пользователя: ");
        userService.delete(id);
        System.out.println("Пользователь удалён.");
    }

    private void printRoles() throws SQLException {
        System.out.println("Роли:");
        for (Role role : roleService.findAll()) {
            System.out.println(role.getId() + ". " + role.getName());
        }
    }

    private void printUser(AppUser user) {
        System.out.println(user.getId() + ". " + user.getFullName() + ", роль " + user.getRoleId());
    }

    private void runSafely(SqlAction action) {
        try {
            action.run();
        } catch (BusinessException | EntityNotFoundException e) {
            System.out.println("Ошибка: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("Ошибка выполнения SQL-запроса: " + e.getMessage());
        }
    }

    @FunctionalInterface
    private interface SqlAction {
        void run() throws SQLException;
    }
}
