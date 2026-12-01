package ru.mirea.accesscontrol.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {
    @Test
    void createsAndValidatesAccessToken() {
        String secret = Base64.getEncoder().encodeToString(
                "a-test-secret-with-at-least-32-bytes".getBytes(StandardCharsets.UTF_8));
        JwtService service = new JwtService(secret, "test-issuer", 15);
        UUID accountId = UUID.randomUUID();
        AccountPrincipal principal = new AccountPrincipal(
                accountId, "user@example.org", "hash", true, false, List.of());

        String token = service.createAccessToken(principal);

        assertThat(service.parseAccountId(token)).isEqualTo(accountId);
        assertThat(service.accessLifetimeSeconds()).isEqualTo(900);
    }
}
