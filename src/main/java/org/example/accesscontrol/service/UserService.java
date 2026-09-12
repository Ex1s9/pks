package org.example.accesscontrol.service;

import org.example.accesscontrol.model.AppUser;
import org.example.accesscontrol.model.Role;
import org.example.accesscontrol.repository.RoleRepository;

import java.sql.SQLException;
import java.util.List;

public class UserService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public UserService(UserRepository userRepository, RoleRepository roleRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    public AppUser findById(int id) throws SQLException {
        return requireUser(id);
    }

    public List<AppUser> getAllUsers() throws SQLException {
        return userRepository.getAllUsers();
    }

    public AppUser createUser(int roleId, String fio) throws SQLException {
        requireRole(roleId);
        requireFio(fio);
        return userRepository.createUser(roleId, fio);
    }

    public AppUser updateUser(int id, int roleId, String fio) throws SQLException {
        requireUser(id);
        requireRole(roleId);
        requireFio(fio);
        return userRepository.updateUser(id, roleId, fio);
    }

    public void deleteUser(int id) throws SQLException {
        requireUser(id);
        userRepository.deleteUser(id);
    }

    private AppUser requireUser(int id) throws SQLException {
        AppUser user = userRepository.findById(id);
        if (user == null) {
            throw new IllegalArgumentException("User with id " + id + " not found");
        }
        return user;
    }

    private void requireRole(int roleId) throws SQLException {
        Role role = roleRepository.findById(roleId);
        if (role == null) {
            throw new IllegalArgumentException("Role with id " + roleId + " not found");
        }
    }

    private void requireFio(String fio) {
        if (fio == null || fio.isBlank()) {
            throw new IllegalArgumentException("FIO must not be empty");
        }
        if (fio.length() > 50) {
            throw new IllegalArgumentException("FIO must be at most 50 characters");
        }
    }
}
