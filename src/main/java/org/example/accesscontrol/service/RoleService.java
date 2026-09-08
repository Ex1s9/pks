package org.example.accesscontrol.service;

import org.example.accesscontrol.model.Role;
import org.example.accesscontrol.repository.RoleRepository;

import java.sql.SQLException;

public class RoleService {

    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public Role findById(int id) throws SQLException {
        return roleRepository.findById(id);
    }
}
