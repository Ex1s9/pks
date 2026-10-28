package ru.mirea.accesscontrol.service;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import ru.mirea.accesscontrol.exception.BusinessException;
import ru.mirea.accesscontrol.exception.EntityNotFoundException;
import ru.mirea.accesscontrol.model.Access;
import ru.mirea.accesscontrol.model.Request;
import ru.mirea.accesscontrol.model.RequestStatus;
import ru.mirea.accesscontrol.model.RequestZone;
import ru.mirea.accesscontrol.repository.AccessHistoryRepository;
import ru.mirea.accesscontrol.repository.AccessRepository;
import ru.mirea.accesscontrol.repository.RequestZoneRepository;

public class AccessService {
    private final AccessRepository accessRepository;
    private final RequestService requestService;
    private final RequestZoneRepository requestZoneRepository;
    private final AccessHistoryRepository accessHistoryRepository;

    public AccessService(AccessRepository accessRepository, RequestService requestService,
            RequestZoneRepository requestZoneRepository, AccessHistoryRepository accessHistoryRepository) {
        this.accessRepository = accessRepository;
        this.requestService = requestService;
        this.requestZoneRepository = requestZoneRepository;
        this.accessHistoryRepository = accessHistoryRepository;
    }

    public Access findById(int id) throws SQLException {
        Access access = accessRepository.findById(id);
        if (access == null) {
            throw new EntityNotFoundException("Access with id " + id + " not found");
        }
        return access;
    }

    public List<Access> findAll() throws SQLException {
        return accessRepository.findAll();
    }

    public List<Access> findByUserId(int userId) throws SQLException {
        return accessRepository.findByUserId(userId);
    }

    public List<Access> findByRequestId(int requestId) throws SQLException {
        requestService.findById(requestId);
        return accessRepository.findByRequestId(requestId);
    }

    public List<Integer> approveRequest(int requestId, int actorId, LocalDate expiresAt) throws SQLException {
        requireNotPast(expiresAt);
        Request request = requestService.changeStatus(requestId, RequestStatus.APPROVED, actorId);

        List<Integer> alreadyActiveZoneIds = new ArrayList<>();
        for (RequestZone link : requestZoneRepository.findByRequestId(request.getId())) {
            if (existsActiveAccess(request.getRequesterId(), link.getZoneId())) {
                alreadyActiveZoneIds.add(link.getZoneId());
                continue;
            }
            grant(request, link.getZoneId(), expiresAt);
        }
        return alreadyActiveZoneIds;
    }

    public Access create(Access access, LocalDate expiresAt) throws SQLException {
        Request request = requestService.findById(access.getRequestId());

        if (request.getStatus() != RequestStatus.APPROVED) {
            throw new BusinessException("Access can be granted only for an approved request");
        }

        requireNotPast(expiresAt);

        boolean zoneInRequest = false;
        for (RequestZone link : requestZoneRepository.findByRequestId(request.getId())) {
            if (link.getZoneId() == access.getZoneId()) {
                zoneInRequest = true;
                break;
            }
        }
        if (!zoneInRequest) {
            throw new BusinessException("Access zone must be in the request");
        }

        if (existsActiveAccess(request.getRequesterId(), access.getZoneId())) {
            throw new BusinessException(
                    "Active access already exists for user " + request.getRequesterId() + " and zone " + access.getZoneId());
        }

        return grant(request, access.getZoneId(), expiresAt);
    }

    public Access updateExpiresAt(int id, LocalDate expiresAt) throws SQLException {
        findById(id);
        requireNotPast(expiresAt);

        return accessRepository.updateExpiresAt(id, expiresAt);
    }

    private Access grant(Request request, int zoneId, LocalDate expiresAt) throws SQLException {
        Access saved = accessRepository.save(zoneId, request.getId(), expiresAt);
        accessHistoryRepository.save(
                request.getRequesterId(),
                saved.getZoneId(),
                LocalDate.now(),
                saved.getExpiresAt(),
                null);
        return saved;
    }

    private void requireNotPast(LocalDate expiresAt) {
        if (expiresAt != null && expiresAt.isBefore(LocalDate.now())) {
            throw new BusinessException("Expires at date is in the past");
        }
    }

    public boolean existsActiveAccess(int userId, int zoneId) throws SQLException {
        return accessRepository.existsActiveAccess(userId, zoneId);
    }

    public boolean deleteById(int id) throws SQLException {
        Access access = findById(id);
        Request request = requestService.findById(access.getRequestId());
        boolean revoked = accessHistoryRepository.revokeOpen(
                request.getRequesterId(),
                access.getZoneId(),
                LocalDate.now());
        if (!revoked) {
            throw new BusinessException("Open access history was not found");
        }

        return accessRepository.deleteById(id);
    }
}
