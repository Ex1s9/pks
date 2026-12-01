package ru.mirea.accesscontrol.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.accesscontrol.domain.GrantedAccess;

public interface GrantedAccessRepository extends JpaRepository<GrantedAccess, Long> {
}
