package org.example.accesscontrol.service;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.example.accesscontrol.exception.BusinessException;
import org.example.accesscontrol.exception.EntityNotFoundException;
import org.example.accesscontrol.model.Request;
import org.example.accesscontrol.model.RequestStatus;
import org.example.accesscontrol.model.RequestZone;
import org.example.accesscontrol.repository.RequestRepository;
import org.example.accesscontrol.repository.RequestZonRepository;
import org.example.accesscontrol.util.SqlErrors;

public class RequestService {

    private final RequestRepository requestRepository;
    private final UserService userService;
    private final RoleService roleService;
    private final ZoneService zoneService;
    private final RequestZonRepository requestZonRepository;

    public RequestService(
            RequestRepository requestRepository,
            UserService userService,
            RoleService roleService,
            ZoneService zoneService,
            RequestZonRepository requestZonRepository) {
        this.requestRepository = requestRepository;
        this.userService = userService;
        this.roleService = roleService;
        this.zoneService = zoneService;
        this.requestZonRepository = requestZonRepository;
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
        int fromWho = request.getFrom_who();
        int toWho = request.getTo_who();

        userService.findById(fromWho);
        userService.findById(toWho);

        if (fromWho == toWho) {
            throw new BusinessException("From and to cannot be the same");
        }

        if (zoneIds == null || zoneIds.isEmpty()) {
            throw new BusinessException("At least one zone is required");
        }

        for (Integer zoneId : zoneIds) {
            zoneService.findById(zoneId);
        }

        Request savedRequest = requestRepository.save(RequestStatus.NEW, fromWho, toWho);
        for (Integer zoneId : zoneIds) {
            requestZonRepository.save(zoneId, savedRequest.getId());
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
        for (RequestZone link : requestZonRepository.findByRequestId(id)) {
            requestZonRepository.delete(link.getZoneId(), id);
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

    public List<Request> findByFromWho(int fromWho) throws SQLException {
        userService.findById(fromWho);
        return requestRepository.findByFromWho(fromWho);
    }

    public List<Request> findByToWho(int toWho) throws SQLException {
        userService.findById(toWho);
        return requestRepository.findByToWho(toWho);
    }

    public List<Request> findByStatus(RequestStatus status) throws SQLException {
        return requestRepository.findByStatus(status);
    }

    public List<Request> findByZoneId(int zoneId) throws SQLException {
        zoneService.findById(zoneId);
        List<Request> requests = new ArrayList<>();
        for (RequestZone link : requestZonRepository.findByZoneId(zoneId)) {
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
