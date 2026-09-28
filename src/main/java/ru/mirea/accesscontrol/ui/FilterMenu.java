package ru.mirea.accesscontrol.ui;

import ru.mirea.accesscontrol.model.Request;
import ru.mirea.accesscontrol.model.RequestStatus;
import ru.mirea.accesscontrol.service.RequestService;

import java.sql.SQLException;
import java.util.List;

public class FilterMenu {

    private final RequestService requestService;
    private final ConsoleInput input;

    public FilterMenu(RequestService requestService, ConsoleInput input) {
        this.requestService = requestService;
        this.input = input;
    }

    public void run() {
        boolean open = true;
        while (open) {
            System.out.println();
            System.out.println("Фильтрация заявок");
            System.out.println("1. По статусу");
            System.out.println("2. По зоне");
            System.out.println("0. Назад");
            int action = input.readInt("Выберите действие: ");

            switch (action) {
                case 1 -> MenuSupport.run(this::byStatus);
                case 2 -> MenuSupport.run(this::byZone);
                case 0 -> open = false;
                default -> System.out.println("Ошибка: нет такого пункта меню.");
            }
        }
    }

    private void byStatus() throws SQLException {
        System.out.print("Статусы:");
        for (RequestStatus status : RequestStatus.values()) {
            System.out.print(" " + status);
        }
        System.out.println();
        RequestStatus status = readStatus();
        printRequests(requestService.findByStatus(status));
    }

    private void byZone() throws SQLException {
        int zoneId = input.readInt("Введите ID зоны: ");
        printRequests(requestService.findByZoneId(zoneId));
    }

    private RequestStatus readStatus() {
        while (true) {
            String value = input.readLine("Введите статус: ").trim();
            try {
                return RequestStatus.valueOf(value);
            } catch (IllegalArgumentException e) {
                System.out.println("Ошибка: нет такого статуса.");
            }
        }
    }

    private void printRequests(List<Request> requests) {
        if (requests.isEmpty()) {
            System.out.println("Заявок не найдено.");
            return;
        }
        for (Request request : requests) {
            System.out.println(request.getId()
                    + ". статус " + request.getStatus()
                    + ", заявитель " + request.getRequesterId()
                    + ", согласующий " + request.getRecipientId());
        }
    }
}
