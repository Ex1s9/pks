package ru.mirea.accesscontrol.ui;

import ru.mirea.accesscontrol.model.Request;
import ru.mirea.accesscontrol.service.RequestService;

import java.sql.SQLException;
import java.util.List;

public class SearchMenu {

    private final RequestService requestService;
    private final ConsoleInput input;

    public SearchMenu(RequestService requestService, ConsoleInput input) {
        this.requestService = requestService;
        this.input = input;
    }

    public void run() {
        boolean open = true;
        while (open) {
            System.out.println();
            System.out.println("Поиск заявок");
            System.out.println("1. По заявителю");
            System.out.println("2. По согласующему");
            System.out.println("0. Назад");
            int action = input.readInt("Выберите действие: ");

            switch (action) {
                case 1 -> MenuSupport.run(this::byRequester);
                case 2 -> MenuSupport.run(this::byRecipient);
                case 0 -> open = false;
                default -> System.out.println("Ошибка: нет такого пункта меню.");
            }
        }
    }

    private void byRequester() throws SQLException {
        int userId = input.readInt("Введите ID заявителя: ");
        printRequests(requestService.findByRequesterId(userId));
    }

    private void byRecipient() throws SQLException {
        int userId = input.readInt("Введите ID согласующего: ");
        printRequests(requestService.findByRecipientId(userId));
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
