package ru.mirea.accesscontrol.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.accesscontrol.domain.OrganizationalRole;
import java.util.Optional;

public interface OrganizationalRoleRepository extends JpaRepository<OrganizationalRole, Long> {
    Optional<OrganizationalRole> findByNameIgnoreCase(String name);
}
