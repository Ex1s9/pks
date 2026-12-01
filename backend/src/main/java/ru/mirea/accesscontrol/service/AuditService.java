package ru.mirea.accesscontrol.service;

import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import ru.mirea.accesscontrol.domain.Account;
import ru.mirea.accesscontrol.domain.AuditEvent;
import ru.mirea.accesscontrol.repository.AuditEventRepository;

@Service
public class AuditService {
    private final AuditEventRepository events;

    public AuditService(AuditEventRepository events) {
        this.events = events;
    }

    @Transactional
    public void write(Account account, String type, String description) {
        write(account, type, "ACCOUNT", account == null ? null : account.getId(), description);
    }

    @Transactional
    public void write(
            Account account, String type, String entityType, UUID entityId, String description) {
        AuditEvent event = new AuditEvent();
        event.setAccount(account);
        event.setEventType(type);
        event.setEntityType(entityType);
        event.setEntityId(entityId);
        event.setDescription(description);
        event.setCorrelationId(correlationId());
        events.save(event);
    }

    private String correlationId() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            Object value = request.getAttribute("correlationId");
            if (value != null) return value.toString();
        }
        return "system";
    }
}
