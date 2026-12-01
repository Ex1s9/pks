package ru.mirea.accesscontrol.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.accesscontrol.domain.Account;

public interface AccountRepository extends JpaRepository<Account, UUID> {
    @EntityGraph(attributePaths = {"roles", "person"})
    Optional<Account> findByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = {"roles", "person"})
    Optional<Account> findWithRolesById(UUID id);
}
