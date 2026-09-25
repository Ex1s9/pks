package org.example.accesscontrol.service;

import org.example.accesscontrol.exception.BusinessException;
import org.example.accesscontrol.exception.EntityNotFoundException;
import org.example.accesscontrol.model.Role;
import org.example.accesscontrol.repository.RoleRepository;
import org.example.accesscontrol.util.SqlErrors;

import java.sql.SQLException;
import java.util.List;

public class RoleService {

    private static final int MAX_NAME_LENGTH = 100;

    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public Role findById(int id) throws SQLException {
        Role role = roleRepository.findById(id);
        if (role == null) {
            throw new EntityNotFoundException("Role with id " + id + " not found");
        }
        return role;
    }

    public List<Role> findAll() throws SQLException {
        return roleRepository.findAll();
    }

    public Role create(String name) throws SQLException {
        String normalizedName = requireName(name);
        requireNameIsFree(normalizedName, null);

        try {
            return roleRepository.save(normalizedName);
        } catch (SQLException e) {
            if (SqlErrors.isUniqueViolation(e)) {
                throw new BusinessException("Role with name '" + normalizedName + "' already exists", e);
            }
            throw e;
        }
    }

    public Role update(int id, String name) throws SQLException {
        findById(id);
        String normalizedName = requireName(name);
        requireNameIsFree(normalizedName, id);

        try {
            return roleRepository.update(id, normalizedName);
        } catch (SQLException e) {
            if (SqlErrors.isUniqueViolation(e)) {
                throw new BusinessException("Role with name '" + normalizedName + "' already exists", e);
            }
            throw e;
        }
    }

    public void delete(int id) throws SQLException {
        findById(id);

        try {
            roleRepository.deleteById(id);
        } catch (SQLException e) {
            if (SqlErrors.isForeignKeyViolation(e)) {
                throw new BusinessException(
                        "Role with id " + id + " is still assigned to users or zones", e);
            }
            throw e;
        }
    }

    private String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessException("Role name must not be empty");
        }
        String normalizedName = name.trim();
        if (normalizedName.length() > MAX_NAME_LENGTH) {
            throw new BusinessException("Role name must be at most " + MAX_NAME_LENGTH + " characters");
        }
        return normalizedName;
    }

    private void requireNameIsFree(String name, Integer currentRoleId) throws SQLException {
        Role existing = roleRepository.findByName(name);
        if (existing != null && (currentRoleId == null || existing.getId() != currentRoleId)) {
            throw new BusinessException("Role with name '" + name + "' already exists");
        }
    }
}
