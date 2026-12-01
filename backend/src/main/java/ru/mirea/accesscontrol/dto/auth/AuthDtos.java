package ru.mirea.accesscontrol.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.Set;
import java.util.UUID;
import ru.mirea.accesscontrol.validation.ValidPassword;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }

    public record LogoutRequest(@NotBlank String refreshToken) {
    }

    public record PasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @ValidPassword String newPassword) {
    }

    public record TokenResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresInSeconds,
            boolean passwordChangeRequired,
            UserResponse user) {
    }

    public record UserResponse(
            UUID id,
            String email,
            String name,
            Set<String> roles,
            boolean passwordChangeRequired) {
    }
}
