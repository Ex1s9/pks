package ru.mirea.accesscontrol.service;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import ru.mirea.accesscontrol.exception.BusinessException;
import ru.mirea.accesscontrol.exception.EntityNotFoundException;
import ru.mirea.accesscontrol.model.Request;
import ru.mirea.accesscontrol.model.RequestStatus;
import ru.mirea.accesscontrol.model.RequestZone;
import ru.mirea.accesscontrol.repository.RequestRepository;
import ru.mirea.accesscontrol.repository.RequestZoneRepository;
import ru.mirea.accesscontrol.util.SqlErrors;

public class RequestService {

    private final RequestRepository requestRepository;
    private final UserService userService;
    private final RoleService roleService;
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
        this.roleService = roleService;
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

        if (zoneIds == null || zoneIds.isEmpty()) {
            throw new BusinessException("At least one zone is required");
        }

        for (Integer zoneId : zoneIds) {
            zoneService.findById(zoneId);
        }

        Request savedRequest = requestRepository.save(RequestStatus.NEW, recipientId, requesterId);
        for (Integer zoneId : zoneIds) {
            requestZoneRepository.save(zoneId, savedRequest.getId());
        }

        return savedRequest;
    }

    public Request update(Request request) throws SQLException {
        int id = request.getId();

        Request existingRequest = requestRepository.findById(id);
        if (existingRequest == null) {
            throw new EntityNotFoundException("Request with id " + id + " not found");
        }

        requireStatusChange(existingRequest.getStatus(), request.getStatus());

        requestRepository.updateStatus(id, request.getStatus());

        return requestRepository.findById(id);
    }

    public void delete(int id) throws SQLException {
        Request existingRequest = requestRepository.findById(id);
        if (existingRequest == null) {
            throw new EntityNotFoundException("Request with id " + id + " not found");
        }

        requireDeletable(existingRequest.getStatus());
        for (RequestZone link : requestZoneRepository.findByRequestId(id)) {
            requestZoneRepository.delete(link.getZoneId(), id);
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

    private void requireDeletable(RequestStatus status) {
        if (status != RequestStatus.NEW
                && status != RequestStatus.REJECTED
                && status != RequestStatus.CANCELLED) {
            throw new BusinessException("Request with status " + status + " cannot be deleted");
        }
    }

    private void requireStatusChange(RequestStatus current, RequestStatus next) {
        if (current == next) {
            throw new BusinessException("Request status is already " + current);
        }

        boolean allowed = switch (current) {
            case NEW -> next == RequestStatus.IN_PROGRESS || next == RequestStatus.CANCELLED;
            case IN_PROGRESS -> next == RequestStatus.APPROVED
                    || next == RequestStatus.REJECTED
                    || next == RequestStatus.CANCELLED;
            case APPROVED, REJECTED, CANCELLED -> false;
        };

        if (!allowed) {
            throw new BusinessException("Cannot change request status from " + current + " to " + next);
        }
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
        List<Request> requests = new ArrayList<>();
        for (RequestZone link : requestZoneRepository.findByZoneId(zoneId)) {
            requests.add(findById(link.getRequestId()));
        }
        return requests;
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
