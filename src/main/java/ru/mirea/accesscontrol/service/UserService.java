package ru.mirea.accesscontrol.service;

import ru.mirea.accesscontrol.exception.BusinessException;
import ru.mirea.accesscontrol.exception.EntityNotFoundException;
import ru.mirea.accesscontrol.model.AppUser;
import ru.mirea.accesscontrol.model.Role;
import ru.mirea.accesscontrol.repository.UserRepository;
import ru.mirea.accesscontrol.util.SqlErrors;

import java.sql.SQLException;
import java.util.List;

public class UserService {

    private static final int MAX_NAME_LENGTH = 50;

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

    public boolean isAdmin(int userId) throws SQLException {
        return roleService.isAdminRole(findById(userId).getRoleId());
    }

    public List<AppUser> findAdmins() throws SQLException {
        Role adminRole = roleService.findAdminRole();
        if (adminRole == null) {
            return List.of();
        }
        return userRepository.findByRoleId(adminRole.getId());
    }

    public AppUser changeRole(int userId, int roleId, int actorId) throws SQLException {
        AppUser user = findById(userId);
        roleService.findById(roleId);

        if (!isAdmin(actorId)) {
            throw new BusinessException("Only an administrator can change roles");
        }
        if (userId == actorId) {
            throw new BusinessException("Administrators cannot change their own role");
        }
        if (user.getRoleId() == roleId) {
            throw new BusinessException("User already has this role");
        }
        requireCanChangeRole(user, roleId);

        return userRepository.update(userId, roleId, user.getFirstName(), user.getLastName(), user.getMiddleName());
    }

    public AppUser create(int roleId, String firstName, String lastName, String middleName) throws SQLException {
        roleService.findById(roleId);
        String normalizedFirstName = requireName(firstName, "First name");
        String normalizedLastName = requireName(lastName, "Last name");
        String normalizedMiddleName = requireName(middleName, "Middle name");

        try {
            return userRepository.save(roleId, normalizedFirstName, normalizedLastName, normalizedMiddleName);
        } catch (SQLException e) {
            if (SqlErrors.isForeignKeyViolation(e)) {
                throw new EntityNotFoundException("Role with id " + roleId + " not found", e);
            }
            throw e;
        }
    }

    public AppUser update(int id, int roleId, String firstName, String lastName, String middleName) throws SQLException {
        AppUser user = findById(id);
        roleService.findById(roleId);
        requireCanChangeRole(user, roleId);
        String normalizedFirstName = requireName(firstName, "First name");
        String normalizedLastName = requireName(lastName, "Last name");
        String normalizedMiddleName = requireName(middleName, "Middle name");

        try {
            return userRepository.update(id, roleId, normalizedFirstName, normalizedLastName, normalizedMiddleName);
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

    private void requireCanChangeRole(AppUser user, int newRoleId) throws SQLException {
        if (roleService.isAdminRole(user.getRoleId())
                && !roleService.isAdminRole(newRoleId)
                && userRepository.hasOpenRequestsToApprove(user.getId())) {
            throw new BusinessException("User still has open requests to approve");
        }
    }

    private String requireName(String name, String fieldName) {
        if (name == null || name.isBlank()) {
            throw new BusinessException(fieldName + " must not be empty");
        }
        String normalizedName = name.trim();
        if (normalizedName.length() > MAX_NAME_LENGTH) {
            throw new BusinessException(fieldName + " must be at most " + MAX_NAME_LENGTH + " characters");
        }
        return normalizedName;
    }
}
