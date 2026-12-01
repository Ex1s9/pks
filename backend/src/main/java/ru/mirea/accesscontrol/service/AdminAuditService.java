package ru.mirea.accesscontrol.service;

import jakarta.persistence.criteria.JoinType;
import java.util.Locale;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.accesscontrol.domain.AuditEvent;
import ru.mirea.accesscontrol.dto.admin.AdminDtos.AuditResponse;
import ru.mirea.accesscontrol.error.ApiException;
import ru.mirea.accesscontrol.repository.AuditEventRepository;

@Service
public class AdminAuditService {
    private static final Set<String> SORT_FIELDS =
            Set.of("occurredAt", "eventType", "entityType", "correlationId");
    private final AuditEventRepository events;

    public AdminAuditService(AuditEventRepository events) {
        this.events = events;
    }

    @Transactional(readOnly = true)
    public Page<AuditResponse> list(String search, int page, int size, String sort) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Page must be >= 0 and size between 1 and 100");
        }
        Specification<AuditEvent> specification = (root, query, cb) -> cb.conjunction();
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
            specification = specification.and((root, query, cb) -> {
                var account = root.join("account", JoinType.LEFT);
                return cb.or(
                        cb.like(cb.lower(root.get("eventType")), pattern),
                        cb.like(cb.lower(root.get("entityType")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(root.get("correlationId")), pattern),
                        cb.like(cb.lower(account.get("email")), pattern));
            });
        }
        return events.findAll(specification, PageRequest.of(page, size, parseSort(sort)))
                .map(this::response);
    }

    private Sort parseSort(String value) {
        String[] parts = (value == null ? "occurredAt,desc" : value).split(",", 2);
        if (!SORT_FIELDS.contains(parts[0])) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported audit sort field");
        }
        Sort.Direction direction = parts.length == 2
                ? Sort.Direction.fromOptionalString(parts[1]).orElseThrow(() ->
                    new ApiException(HttpStatus.BAD_REQUEST, "Sort direction must be asc or desc"))
                : Sort.Direction.ASC;
        return Sort.by(direction, parts[0]);
    }

    private AuditResponse response(AuditEvent event) {
        return new AuditResponse(event.getId(),
                event.getAccount() == null ? null : event.getAccount().getId(),
                event.getAccount() == null ? null : event.getAccount().getEmail(),
                event.getEventType(), event.getEntityType(), event.getEntityId(),
                event.getOccurredAt(), event.getDescription(), event.getCorrelationId());
    }
}
