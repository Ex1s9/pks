package ru.mirea.accesscontrol.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.accesscontrol.domain.RequestNote;

public interface RequestNoteRepository extends JpaRepository<RequestNote, UUID> {
    List<RequestNote> findByRequestIdOrderByCreatedAtAsc(UUID requestId);
    java.util.Optional<RequestNote> findByIdAndRequestId(UUID id, UUID requestId);
}
