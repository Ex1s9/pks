package ru.mirea.accesscontrol.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;
import ru.mirea.accesscontrol.domain.Zone;
import ru.mirea.accesscontrol.repository.AccessRequestRepository;
import ru.mirea.accesscontrol.repository.ZoneRepository;
import ru.mirea.accesscontrol.security.CurrentAccountService;

class RequestCsvServiceTest {
    private RequestCsvService csv;

    @BeforeEach
    void setUp() {
        ZoneRepository zones = mock(ZoneRepository.class);
        Zone zone = new Zone();
        zone.setName("Lab");
        when(zones.findByNameIgnoreCase("Lab")).thenReturn(Optional.of(zone));
        csv = new RequestCsvService(mock(AccessRequestRepository.class), zones,
                mock(RequestService.class), mock(AuditService.class), mock(CurrentAccountService.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "REQ-2026_001", "Abc123"})
    void previewAcceptsEmptyOrSimpleCodes(String code) {
        var result = csv.preview(file(code));

        assertThat(result.validCount()).isEqualTo(1);
        assertThat(result.errors()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"REQ.001", "REQ/001", "Заявка", "REQ 001"})
    void previewRejectsInvalidCodeCharacters(String code) {
        var result = csv.preview(file(code));

        assertThat(result.validCount()).isZero();
        assertThat(result.errors()).hasSize(1);
        assertThat(result.errors().getFirst().message()).isEqualTo("Invalid code");
    }

    private MockMultipartFile file(String code) {
        String content = "code,justification,status,accessDays,urgent,zones,tags\n"
                + code + ",Research,NEW,10,false,| Lab ||Lab|,| first ||SECOND|first|\n";
        return new MockMultipartFile("file", "requests.csv", "text/csv",
                content.getBytes(StandardCharsets.UTF_8));
    }
}
