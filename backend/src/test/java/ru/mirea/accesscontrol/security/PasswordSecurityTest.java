package ru.mirea.accesscontrol.security;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import ru.mirea.accesscontrol.dto.auth.AuthDtos;

class PasswordSecurityTest {
    @Test
    void passwordPolicyRequiresLengthAndCharacterGroups() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertThat(validator.validate(new AuthDtos.PasswordRequest("old", "weakpass")))
                    .isNotEmpty();
            assertThat(validator.validate(new AuthDtos.PasswordRequest("old", "Strong123")))
                    .isEmpty();
        }
    }

    @Test
    void bcryptDoesNotStorePlainPassword() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hash = encoder.encode("Strong123");
        assertThat(hash).isNotEqualTo("Strong123");
        assertThat(encoder.matches("Strong123", hash)).isTrue();
    }
}
