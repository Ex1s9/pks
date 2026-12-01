package ru.mirea.accesscontrol.security;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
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

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "Aa1", "Aa1😀😀😀", "weakpass1", "UPPER123", "NoDigitsHere", "Strong123\n",
            "Strong123\r", "Strong123\u0085", "Strong123\u2028", "Strong123\u2029"})
    void passwordPolicyRejectsInvalidPasswords(String password) {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertThat(validator.validate(new AuthDtos.PasswordRequest("old", password)))
                    .isNotEmpty();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"Strong12", "Strong123!", "Abc 1234", "Abc12345Ж"})
    void passwordPolicyAcceptsValidPasswords(String password) {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertThat(validator.validate(new AuthDtos.PasswordRequest("old", password)))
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
