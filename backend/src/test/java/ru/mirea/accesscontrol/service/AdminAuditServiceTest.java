package ru.mirea.accesscontrol.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import ru.mirea.accesscontrol.domain.AuditEvent;
import ru.mirea.accesscontrol.repository.AuditEventRepository;

@DataJpaTest
@ActiveProfiles("test")
class AdminAuditServiceTest {
    @Autowired AuditEventRepository events;

    @Test
    void searchFindsEventsWithoutAnAccountAndIgnoresCase() {
        saveEvent("LOGIN_FAILURE", "Unknown user");
        saveEvent("SYSTEM_START", "Application started");
        AdminAuditService service = new AdminAuditService(events);

        var result = service.list("  unknown  ", 0, 20, "occurredAt,desc");

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().eventType()).isEqualTo("LOGIN_FAILURE");
        assertThat(result.getContent().getFirst().accountId()).isNull();
        assertThat(service.list(null, 0, 20, "occurredAt,desc").getTotalElements()).isEqualTo(2);
    }

    private void saveEvent(String type, String description) {
        AuditEvent event = new AuditEvent();
        event.setEventType(type);
        event.setDescription(description);
        event.setCorrelationId("test");
        events.saveAndFlush(event);
    }
}
