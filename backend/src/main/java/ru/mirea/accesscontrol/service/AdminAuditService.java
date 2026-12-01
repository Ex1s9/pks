package ru.mirea.accesscontrol.service;

import java.util.Locale;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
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
        PageRequest pagination = PageRequest.of(page, size, parseSort(sort));
        Page<AuditEvent> result;
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
            result = events.search(pattern, pagination);
        } else {
            result = events.findAll(pagination);
        }
        return result.map(this::response);
    }

    private Sort parseSort(String value) {
        String[] parts = StringUtils.delimitedListToStringArray(
                value == null ? "occurredAt,desc" : value, ",");
        if (parts.length == 0 || parts.length > 2 || !SORT_FIELDS.contains(parts[0])) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported audit sort field");
        }
        Sort.Direction direction = Sort.Direction.ASC;
        if (parts.length == 2) {
            try {
                direction = Sort.Direction.fromString(parts[1]);
            } catch (IllegalArgumentException ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Sort direction must be asc or desc");
            }
        }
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
