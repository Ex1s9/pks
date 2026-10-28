package ru.mirea.accesscontrol.service;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import ru.mirea.accesscontrol.exception.BusinessException;
import ru.mirea.accesscontrol.exception.EntityNotFoundException;
import ru.mirea.accesscontrol.model.Request;
import ru.mirea.accesscontrol.model.RequestStatus;
import ru.mirea.accesscontrol.model.RequestZone;
import ru.mirea.accesscontrol.model.Zone;
import ru.mirea.accesscontrol.repository.RequestRepository;
import ru.mirea.accesscontrol.repository.RequestZoneRepository;
import ru.mirea.accesscontrol.util.SqlErrors;

public class RequestService {

    private final RequestRepository requestRepository;
    private final UserService userService;
    private final ZoneService zoneService;
    private final RequestZoneRepository requestZoneRepository;

    public RequestService(
            RequestRepository requestRepository,
            UserService userService,
            RoleService roleService,
            ZoneService zoneService,
            RequestZoneRepository requestZoneRepository) {
        this.requestRepository = requestRepository;
        this.userService = userService;
        this.zoneService = zoneService;
        this.requestZoneRepository = requestZoneRepository;
    }

    public Request findById(int id) throws SQLException {
        Request request = requestRepository.findById(id);

        if (request == null) {
            throw new EntityNotFoundException("Request with id " + id + " not found");
        }

        return request;
    }

    public List<Request> findAll() throws SQLException {
        List<Request> requests = requestRepository.findAll();
        return requests;
    }

    public Request create(Request request, List<Integer> zoneIds) throws SQLException {
        int requesterId = request.getRequesterId();
        int recipientId = request.getRecipientId();

        userService.findById(requesterId);
        userService.findById(recipientId);

        if (requesterId == recipientId) {
            throw new BusinessException("Requester and recipient cannot be the same");
        }

        if (!userService.isAdmin(recipientId)) {
            throw new BusinessException("Recipient must be an administrator");
        }

        if (zoneIds == null || zoneIds.isEmpty()) {
            throw new BusinessException("At least one zone is required");
        }

        List<Integer> uniqueZoneIds = new ArrayList<>(new LinkedHashSet<>(zoneIds));
        for (Integer zoneId : uniqueZoneIds) {
            zoneService.findById(zoneId);
        }

        Request savedRequest = requestRepository.save(RequestStatus.NEW, recipientId, requesterId);
        for (Integer zoneId : uniqueZoneIds) {
            requestZoneRepository.save(zoneId, savedRequest.getId());
        }

        return savedRequest;
    }

    public Request changeStatus(int id, RequestStatus next, int actorId) throws SQLException {
        Request existingRequest = findById(id);
        userService.findById(actorId);

        requireStatusChange(existingRequest.getStatus(), next);

        String denied = permissionError(existingRequest, next, actorId, userService.isAdmin(actorId));
        if (denied != null) {
            throw new BusinessException(denied);
        }

        requestRepository.updateStatus(id, next);

        return findById(id);
    }

    public List<RequestStatus> allowedTransitions(Request request, int actorId, boolean actorIsAdmin) {
        List<RequestStatus> allowed = new ArrayList<>();
        for (RequestStatus next : nextStatuses(request.getStatus())) {
            if (permissionError(request, next, actorId, actorIsAdmin) == null) {
                allowed.add(next);
            }
        }
        return allowed;
    }

    public boolean canDelete(Request request, int actorId, boolean actorIsAdmin) {
        return isDeletableStatus(request.getStatus())
                && (actorIsAdmin || request.getRequesterId() == actorId);
    }

    public void delete(int id, int actorId) throws SQLException {
        Request existingRequest = findById(id);
        userService.findById(actorId);

        requireDeletable(existingRequest.getStatus());

        if (existingRequest.getRequesterId() != actorId && !userService.isAdmin(actorId)) {
            throw new BusinessException("Only the requester or an administrator can delete the request");
        }

        try {
            requestRepository.deleteById(id);
        } catch (SQLException e) {
            if (SqlErrors.isForeignKeyViolation(e)) {
                throw new BusinessException(
                        "Request with id " + id + " already has issued access and cannot be deleted", e);
            }

            throw e;
        }
    }

    private static boolean isDeletableStatus(RequestStatus status) {
        return status == RequestStatus.NEW
                || status == RequestStatus.REJECTED
                || status == RequestStatus.CANCELLED;
    }

    private void requireDeletable(RequestStatus status) {
        if (!isDeletableStatus(status)) {
            throw new BusinessException("Request with status " + status + " cannot be deleted");
        }
    }

    private static List<RequestStatus> nextStatuses(RequestStatus current) {
        return switch (current) {
            case NEW -> List.of(RequestStatus.IN_PROGRESS, RequestStatus.CANCELLED);
            case IN_PROGRESS -> List.of(RequestStatus.APPROVED, RequestStatus.REJECTED, RequestStatus.CANCELLED);
            case APPROVED, REJECTED, CANCELLED -> List.of();
        };
    }

    private void requireStatusChange(RequestStatus current, RequestStatus next) {
        if (current == next) {
            throw new BusinessException("Request status is already " + current);
        }

        if (!nextStatuses(current).contains(next)) {
            throw new BusinessException("Cannot change request status from " + current + " to " + next);
        }
    }

    private String permissionError(Request request, RequestStatus next, int actorId, boolean actorIsAdmin) {
        if (next == RequestStatus.CANCELLED) {
            return request.getRequesterId() == actorId ? null : "Only the requester can cancel the request";
        }
        if (request.getRecipientId() != actorId) {
            return "Only the assigned approver can change the request status";
        }
        if (!actorIsAdmin) {
            return "Only an administrator can process requests";
        }
        return null;
    }

    public List<Request> findByRequesterId(int requesterId) throws SQLException {
        userService.findById(requesterId);
        return requestRepository.findByRequesterId(requesterId);
    }

    public List<Request> findByRecipientId(int recipientId) throws SQLException {
        userService.findById(recipientId);
        return requestRepository.findByRecipientId(recipientId);
    }

    public List<Request> findByStatus(RequestStatus status) throws SQLException {
        return requestRepository.findByStatus(status);
    }

    public List<Request> findByZoneId(int zoneId) throws SQLException {
        zoneService.findById(zoneId);
        return requestRepository.findByZoneId(zoneId);
    }

    public Map<Integer, List<Zone>> zonesByRequest() throws SQLException {
        Map<Integer, Zone> zones = new HashMap<>();
        for (Zone zone : zoneService.findAll()) {
            zones.put(zone.getId(), zone);
        }

        Map<Integer, List<Zone>> result = new HashMap<>();
        for (RequestZone link : requestZoneRepository.findAll()) {
            Zone zone = zones.get(link.getZoneId());
            if (zone == null) {
                throw new EntityNotFoundException("Zone with id " + link.getZoneId() + " not found");
            }
            result.computeIfAbsent(link.getRequestId(), id -> new ArrayList<>()).add(zone);
        }
        return result;
    }

    public List<Request> sortById(List<Request> requests) {
        return requests.stream()
                .sorted(Comparator.comparingInt(Request::getId))
                .toList();
    }

    public List<Request> sortByStatus(List<Request> requests) {
        return requests.stream()
                .sorted(Comparator.comparing(Request::getStatus))
                .toList();
    }
}
