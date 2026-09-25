package org.example.accesscontrol.service;

import org.example.accesscontrol.exception.BusinessException;
import org.example.accesscontrol.exception.EntityNotFoundException;
import org.example.accesscontrol.model.Zone;
import org.example.accesscontrol.repository.ZoneRepository;
import org.example.accesscontrol.util.SqlErrors;

import java.sql.SQLException;
import java.util.List;

public class ZoneService {

    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_TYPE_LENGTH = 50;

    private final ZoneRepository zoneRepository;

    public ZoneService(ZoneRepository zoneRepository) {
        this.zoneRepository = zoneRepository;
    }

    public Zone findById(int id) throws SQLException {
        Zone zone = zoneRepository.findById(id);
        if (zone == null) {
            throw new EntityNotFoundException("Zone with id " + id + " not found");
        }
        return zone;
    }

    public List<Zone> findAll() throws SQLException {
        return zoneRepository.findAll();
    }

    public List<Zone> findByType(String type) throws SQLException {
        String normalizedType = requireType(type);
        return zoneRepository.findByType(normalizedType);
    }

    public Zone create(String name, String type) throws SQLException {
        String normalizedName = requireName(name);
        String normalizedType = requireType(type);
        return zoneRepository.save(normalizedName, normalizedType);
    }

    public Zone update(int id, String name, String type) throws SQLException {
        findById(id);
        String normalizedName = requireName(name);
        String normalizedType = requireType(type);
        return zoneRepository.update(id, normalizedName, normalizedType);
    }

    public void delete(int id) throws SQLException {
        findById(id);

        try {
            zoneRepository.deleteById(id);
        } catch (SQLException e) {
            if (SqlErrors.isForeignKeyViolation(e)) {
                throw new BusinessException(
                        "Zone with id " + id + " is still used by roles, requests or access records", e);
            }
            throw e;
        }
    }

    private String requireName(String name) {
        return requireText(name, "Zone name", MAX_NAME_LENGTH);
    }

    private String requireType(String type) {
        return requireText(type, "Zone type", MAX_TYPE_LENGTH);
    }

    private String requireText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(fieldName + " must not be empty");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(fieldName + " must be at most " + maxLength + " characters");
        }
        return normalized;
    }
}
