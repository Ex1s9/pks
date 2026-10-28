package ru.mirea.accesscontrol.service;

import ru.mirea.accesscontrol.exception.BusinessException;
import ru.mirea.accesscontrol.exception.EntityNotFoundException;
import ru.mirea.accesscontrol.model.Role;
import ru.mirea.accesscontrol.repository.RoleRepository;
import ru.mirea.accesscontrol.util.SqlErrors;

import java.sql.SQLException;
import java.util.List;

public class RoleService {

    public static final String ADMIN_ROLE_NAME = "Администратор";

    private static final int MAX_NAME_LENGTH = 100;

    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public Role findAdminRole() throws SQLException {
        return roleRepository.findByName(ADMIN_ROLE_NAME);
    }

    public boolean isAdminRole(int roleId) throws SQLException {
        return ADMIN_ROLE_NAME.equals(findById(roleId).getName());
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
