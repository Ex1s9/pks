package ru.mirea.accesscontrol.repository;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.mirea.accesscontrol.domain.AuditEvent;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {
    @Query("""
            select event from AuditEvent event
            left join event.account account
            where lower(event.eventType) like :search
               or lower(event.entityType) like :search
               or lower(event.description) like :search
               or lower(event.correlationId) like :search
               or lower(account.email) like :search
            """)
    Page<AuditEvent> search(@Param("search") String search, Pageable pageable);
}
