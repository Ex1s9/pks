package ru.mirea.accesscontrol.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.mirea.accesscontrol.domain.RefreshSession;

public interface RefreshSessionRepository extends JpaRepository<RefreshSession, UUID> {
    Optional<RefreshSession> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update RefreshSession session set session.revokedAt = :now "
            + "where session.account.id = :accountId and session.revokedAt is null")
    int revokeAllByAccountId(@Param("accountId") UUID accountId, @Param("now") Instant now);
}
