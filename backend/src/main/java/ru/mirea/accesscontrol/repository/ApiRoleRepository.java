package ru.mirea.accesscontrol.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.accesscontrol.domain.ApiRole;
import ru.mirea.accesscontrol.domain.ApiRoleName;

public interface ApiRoleRepository extends JpaRepository<ApiRole, ApiRoleName> {
}
