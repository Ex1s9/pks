package ru.mirea.accesscontrol.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.mirea.accesscontrol.domain.AccessRequest;

public interface AccessRequestRepository
        extends JpaRepository<AccessRequest, UUID>, JpaSpecificationExecutor<AccessRequest> {
    Optional<AccessRequest> findByCode(String code);
    boolean existsByCode(String code);

    @Modifying
    @Query("delete from GrantedAccess access where access.request.id = :id")
    int deleteGrantedAccessByRequestId(@Param("id") UUID id);

    @Modifying
    @Query("update AccessHistory history set history.request = null where history.request.id = :id")
    int detachHistoryByRequestId(@Param("id") UUID id);
}
