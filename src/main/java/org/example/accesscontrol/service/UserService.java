package org.example.accesscontrol.service;

import org.example.accesscontrol.exception.BusinessException;
import org.example.accesscontrol.exception.EntityNotFoundException;
import org.example.accesscontrol.model.AppUser;
import org.example.accesscontrol.repository.UserRepository;
import org.example.accesscontrol.util.SqlErrors;

import java.sql.SQLException;
import java.util.List;

public class UserService {

    private static final int MAX_FIO_LENGTH = 50;

    private final UserRepository userRepository;
    private final RoleService roleService;

    public UserService(UserRepository userRepository, RoleService roleService) {
        this.userRepository = userRepository;
        this.roleService = roleService;
    }

    public AppUser findById(int id) throws SQLException {
        AppUser user = userRepository.findById(id);
        if (user == null) {
            throw new EntityNotFoundException("User with id " + id + " not found");
        }
        return user;
    }

    public List<AppUser> findAll() throws SQLException {
        return userRepository.findAll();
    }

    public List<AppUser> findByRoleId(int roleId) throws SQLException {
        roleService.findById(roleId);
        return userRepository.findByRoleId(roleId);
    }

    public AppUser create(int roleId, String fio) throws SQLException {
        roleService.findById(roleId);
        String normalizedFio = requireFio(fio);

        try {
            return userRepository.save(roleId, normalizedFio);
        } catch (SQLException e) {
            if (SqlErrors.isForeignKeyViolation(e)) {
                throw new EntityNotFoundException("Role with id " + roleId + " not found", e);
            }
            throw e;
        }
    }

    public AppUser update(int id, int roleId, String fio) throws SQLException {
        findById(id);
        roleService.findById(roleId);
        String normalizedFio = requireFio(fio);

        try {
            return userRepository.update(id, roleId, normalizedFio);
        } catch (SQLException e) {
            if (SqlErrors.isForeignKeyViolation(e)) {
                throw new EntityNotFoundException("Role with id " + roleId + " not found", e);
            }
            throw e;
        }
    }

    public void delete(int id) throws SQLException {
        findById(id);

        try {
            userRepository.deleteById(id);
        } catch (SQLException e) {
            if (SqlErrors.isForeignKeyViolation(e)) {
                throw new BusinessException(
                        "User with id " + id + " has requests or access records and cannot be deleted", e);
            }
            throw e;
        }
    }

    private String requireFio(String fio) {
        if (fio == null || fio.isBlank()) {
            throw new BusinessException("FIO must not be empty");
        }
        String normalizedFio = fio.trim();
        if (normalizedFio.length() > MAX_FIO_LENGTH) {
            throw new BusinessException("FIO must be at most " + MAX_FIO_LENGTH + " characters");
        }
        return normalizedFio;
    }
}
