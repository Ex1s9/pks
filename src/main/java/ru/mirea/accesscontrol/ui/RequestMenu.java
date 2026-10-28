package ru.mirea.accesscontrol.ui;

import ru.mirea.accesscontrol.model.Access;
import ru.mirea.accesscontrol.model.Request;
import ru.mirea.accesscontrol.model.RequestStatus;
import ru.mirea.accesscontrol.model.Zone;
import ru.mirea.accesscontrol.service.AccessService;
import ru.mirea.accesscontrol.service.RequestService;
import ru.mirea.accesscontrol.service.ZoneService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class RequestMenu {

    private final RequestService requestService;
    private final ZoneService zoneService;
    private final AccessService accessService;
    private final ConsoleInput input;

    public RequestMenu(
            RequestService requestService,
            ZoneService zoneService,
            AccessService accessService,
            ConsoleInput input
    ) {
        this.requestService = requestService;
        this.zoneService = zoneService;
        this.accessService = accessService;
        this.input = input;
    }

    public void run() {
        boolean open = true;
        while (open) {
            System.out.println();
            System.out.println("Заявки и доступы");
            System.out.println("1. Показать заявки");
            System.out.println("2. Найти заявку по ID");
            System.out.println("3. Создать заявку");
            System.out.println("4. Изменить статус");
            System.out.println("5. Удалить заявку");
            System.out.println("6. Сортировать по ID");
            System.out.println("7. Сортировать по статусу");
            System.out.println("8. Показать зоны");
            System.out.println("9. Создать зону");
            System.out.println("10. Выдать доступ");
            System.out.println("11. Показать доступы");
            System.out.println("12. Изменить срок доступа");
            System.out.println("13. Отозвать доступ");
            System.out.println("0. Назад");
            int action = input.readInt("Выберите действие: ");

            switch (action) {
                case 1 -> MenuSupport.run(this::showAll);
                case 2 -> MenuSupport.run(this::showById);
                case 3 -> MenuSupport.run(this::create);
                case 4 -> MenuSupport.run(this::updateStatus);
                case 5 -> MenuSupport.run(this::delete);
                case 6 -> MenuSupport.run(this::sortById);
                case 7 -> MenuSupport.run(this::sortByStatus);
                case 8 -> MenuSupport.run(this::showZones);
                case 9 -> MenuSupport.run(this::createZone);
                case 10 -> MenuSupport.run(this::grantAccess);
                case 11 -> MenuSupport.run(this::showAccesses);
                case 12 -> MenuSupport.run(this::updateAccessExpiry);
                case 13 -> MenuSupport.run(this::revokeAccess);
                case 0 -> open = false;
                default -> System.out.println("Ошибка: нет такого пункта меню.");
            }
        }
    }

    private void showAll() throws SQLException {
        printRequests(requestService.findAll());
    }

    private void showById() throws SQLException {
        int id = input.readInt("Введите ID заявки: ");
        printRequest(requestService.findById(id));
    }

    private void create() throws SQLException {
        showZones();
        int requesterId = input.readInt("Введите ID заявителя: ");
        int recipientId = input.readInt("Введите ID согласующего (администратора): ");
        List<Integer> zoneIds = readZoneIds();
        Request request = requestService.create(new Request(0, RequestStatus.NEW, recipientId, requesterId), zoneIds);
        System.out.println("Заявка создана.");
        printRequest(request);
    }

    private void updateStatus() throws SQLException {
        int id = input.readInt("Введите ID заявки: ");
        int actorId = input.readInt("Введите свой ID (кто меняет статус): ");
        RequestStatus status = readStatus();
        if (status == RequestStatus.APPROVED) {
            LocalDate expiresAt = input.readOptionalDate("Доступ до (ГГГГ-ММ-ДД) или пустая строка для бессрочного: ");
            List<Integer> alreadyActive = accessService.approveRequest(id, actorId, expiresAt);
            System.out.println("Заявка согласована, доступ выдан.");
            if (!alreadyActive.isEmpty()) {
                System.out.println("В зоны " + alreadyActive + " у заявителя уже был действующий доступ.");
            }
            printRequest(requestService.findById(id));
            return;
        }
        Request updated = requestService.changeStatus(id, status, actorId);
        System.out.println("Статус изменён.");
        printRequest(updated);
    }

    private void delete() throws SQLException {
        int id = input.readInt("Введите ID заявки: ");
        int actorId = input.readInt("Введите свой ID (кто удаляет): ");
        requestService.delete(id, actorId);
        System.out.println("Заявка удалена.");
    }

    private void sortById() throws SQLException {
        printRequests(requestService.sortById(requestService.findAll()));
    }

    private void sortByStatus() throws SQLException {
        printRequests(requestService.sortByStatus(requestService.findAll()));
    }

    private void showZones() throws SQLException {
        List<Zone> zones = zoneService.findAll();
        if (zones.isEmpty()) {
            System.out.println("Зон нет.");
            return;
        }
        for (Zone zone : zones) {
            System.out.println(zone.getId() + ". " + zone.getName() + ", тип " + zone.getType());
        }
    }

    private void createZone() throws SQLException {
        String name = input.readLine("Введите название зоны: ");
        String type = input.readLine("Введите тип зоны: ");
        Zone zone = zoneService.create(name, type);
        System.out.println("Зона создана: " + zone.getId() + ". " + zone.getName());
    }

    private void grantAccess() throws SQLException {
        int zoneId = input.readInt("Введите ID зоны: ");
        int requestId = input.readInt("Введите ID заявки: ");
        LocalDate expiresAt = input.readOptionalDate("Срок (ГГГГ-ММ-ДД) или пустая строка: ");
        Access access = accessService.create(new Access(0, zoneId, requestId, expiresAt), expiresAt);
        System.out.println("Доступ выдан.");
        printAccess(access);
    }

    private void showAccesses() throws SQLException {
        List<Access> accesses = accessService.findAll();
        if (accesses.isEmpty()) {
            System.out.println("Доступов нет.");
            return;
        }
        for (Access access : accesses) {
            printAccess(access);
        }
    }

    private void updateAccessExpiry() throws SQLException {
        int id = input.readInt("Введите ID доступа: ");
        LocalDate expiresAt = input.readOptionalDate("Новый срок (ГГГГ-ММ-ДД) или пустая строка: ");
        Access access = accessService.updateExpiresAt(id, expiresAt);
        System.out.println("Срок изменён.");
        printAccess(access);
    }

    private void revokeAccess() throws SQLException {
        int id = input.readInt("Введите ID доступа: ");
        accessService.deleteById(id);
        System.out.println("Доступ отозван.");
    }

    private void printRequests(List<Request> requests) {
        if (requests.isEmpty()) {
            System.out.println("Заявок нет.");
            return;
        }
        for (Request request : requests) {
            printRequest(request);
        }
    }

    private void printRequest(Request request) {
        System.out.println(request.getId()
                + ". статус " + request.getStatus()
                + ", заявитель " + request.getRequesterId()
                + ", согласующий " + request.getRecipientId());
    }

    private void printAccess(Access access) {
        String expires = access.getExpiresAt() == null ? "бессрочно" : access.getExpiresAt().toString();
        System.out.println(access.getId()
                + ". зона " + access.getZoneId()
                + ", заявка " + access.getRequestId()
                + ", до " + expires);
    }

    private RequestStatus readStatus() {
        System.out.print("Статусы:");
        for (RequestStatus status : RequestStatus.values()) {
            System.out.print(" " + status);
        }
        System.out.println();
        while (true) {
            String value = input.readLine("Введите статус: ").trim();
            try {
                return RequestStatus.valueOf(value);
            } catch (IllegalArgumentException e) {
                System.out.println("Ошибка: нет такого статуса.");
            }
        }
    }

    private List<Integer> readZoneIds() {
        while (true) {
            String line = input.readLine("Введите ID зон через запятую: ");
            String[] parts = line.split(",");
            List<Integer> zoneIds = new ArrayList<>();
            boolean valid = true;
            for (String part : parts) {
                if (part.isBlank()) {
                    valid = false;
                    break;
                }
                try {
                    zoneIds.add(Integer.parseInt(part.trim()));
                } catch (NumberFormatException e) {
                    valid = false;
                    break;
                }
            }
            if (valid && !zoneIds.isEmpty()) {
                return zoneIds;
            }
            System.out.println("Ошибка: нужен список целых чисел через запятую.");
        }
    }
}
