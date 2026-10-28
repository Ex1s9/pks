package ru.mirea.accesscontrol.fx.service;

import ru.mirea.accesscontrol.fx.Session;
import ru.mirea.accesscontrol.fx.StatusText;
import ru.mirea.accesscontrol.fx.model.RequestRow;
import ru.mirea.accesscontrol.fx.model.RequestScope;
import ru.mirea.accesscontrol.fx.model.RequestSort;
import ru.mirea.accesscontrol.model.AppUser;
import ru.mirea.accesscontrol.model.Request;
import ru.mirea.accesscontrol.model.RequestStatus;
import ru.mirea.accesscontrol.model.Role;
import ru.mirea.accesscontrol.model.Zone;
import ru.mirea.accesscontrol.service.RequestService;
import ru.mirea.accesscontrol.service.RoleService;
import ru.mirea.accesscontrol.service.UserService;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RequestViewService {

    private final RequestService requestService;
    private final UserService userService;
    private final RoleService roleService;

    public RequestViewService(RequestService requestService, UserService userService, RoleService roleService) {
        this.requestService = requestService;
        this.userService = userService;
        this.roleService = roleService;
    }

    public List<RequestRow> load(Session session) throws SQLException {
        Map<Integer, AppUser> users = new HashMap<>();
        for (AppUser user : userService.findAll()) {
            users.put(user.getId(), user);
        }
        Role adminRole = roleService.findAdminRole();
        Map<Integer, List<Zone>> zonesByRequest = requestService.zonesByRequest();

        List<RequestRow> rows = new ArrayList<>();
        for (Request request : requestService.findAll()) {
            if (!session.admin()
                    && request.getRequesterId() != session.userId()
                    && request.getRecipientId() != session.userId()) {
                continue;
            }
            List<Zone> zones = zonesByRequest.getOrDefault(request.getId(), List.of());
            AppUser recipient = users.get(request.getRecipientId());
            rows.add(new RequestRow(
                    request.getId(),
                    request.getStatus(),
                    StatusText.of(request.getStatus()),
                    userName(users, request.getRequesterId()),
                    userName(users, request.getRecipientId()),
                    zoneNames(zones),
                    zones.stream().map(Zone::getId).toList(),
                    request.getRequesterId(),
                    request.getRecipientId(),
                    adminRole != null && recipient != null && recipient.getRoleId() == adminRole.getId()
            ));
        }
        return rows;
    }

    public boolean awaitsDecision(RequestRow row, Session session) {
        return session.admin()
                && row.getRecipientId() == session.userId()
                && (row.getStatus() == RequestStatus.NEW || row.getStatus() == RequestStatus.IN_PROGRESS);
    }

    public boolean matches(
            RequestRow row,
            Session session,
            RequestScope scope,
            String query,
            RequestStatus status,
            Integer zoneId
    ) {
        if (scope == RequestScope.AWAITING_ME && !awaitsDecision(row, session)) {
            return false;
        }
        if (scope == RequestScope.MINE && row.getRequesterId() != session.userId()) {
            return false;
        }
        if (status != null && row.getStatus() != status) {
            return false;
        }
        if (zoneId != null && !row.getZoneIds().contains(zoneId)) {
            return false;
        }
        if (query == null || query.isBlank()) {
            return true;
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        String number = needle.startsWith("№") ? needle.substring(1).trim() : needle;
        return Integer.toString(row.getId()).equals(number)
                || contains(row.getRequesterName(), needle)
                || contains(row.getRecipientName(), needle)
                || contains(row.getStatusLabel(), needle)
                || contains(row.getZoneNames(), needle);
    }

    public List<RequestRow> sort(List<RequestRow> rows, RequestSort sort) {
        Map<Integer, RequestRow> byId = new HashMap<>();
        List<Request> requests = new ArrayList<>();
        for (RequestRow row : rows) {
            byId.put(row.getId(), row);
            requests.add(row.toRequest());
        }
        List<Request> sorted = switch (sort) {
            case BY_ID -> requestService.sortById(requests);
            case BY_STATUS -> requestService.sortByStatus(requests);
        };
        List<RequestRow> result = new ArrayList<>();
        for (Request request : sorted) {
            result.add(byId.get(request.getId()));
        }
        return result;
    }

    private String userName(Map<Integer, AppUser> users, int userId) {
        AppUser user = users.get(userId);
        if (user == null) {
            return "пользователь №" + userId;
        }
        return user.getFullName();
    }

    private String zoneNames(List<Zone> zones) {
        if (zones.isEmpty()) {
            return "не указаны";
        }
        List<String> names = new ArrayList<>();
        for (Zone zone : zones) {
            names.add(zone.getName());
        }
        return String.join(", ", names);
    }

    private boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }
}
