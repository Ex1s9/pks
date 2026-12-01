package ru.mirea.accesscontrol.dto.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import ru.mirea.accesscontrol.domain.ApiRoleName;

public final class AdminDtos {
    private AdminDtos() {}

    public record UserCreate(
            @NotBlank @Size(max = 50) String firstName,
            @NotBlank @Size(max = 50) String lastName,
            @Size(max = 50) String middleName,
            Long organizationalRoleId,
            @Size(max = 100) String organizationalRoleName,
            @NotBlank @Email @Size(max = 254) String email,
            @NotEmpty Set<@NotNull ApiRoleName> roles,
            boolean enabled,
            @Size(min = 8, max = 100) String temporaryPassword) {}

    public record UserUpdate(
            @NotBlank @Size(max = 50) String firstName,
            @NotBlank @Size(max = 50) String lastName,
            @Size(max = 50) String middleName,
            @NotBlank @Email @Size(max = 254) String email,
            @NotEmpty Set<@NotNull ApiRoleName> roles,
            boolean enabled) {}

    public record UserResponse(
            UUID id, Long personId, String firstName, String lastName, String middleName,
            Long organizationalRoleId, String organizationalRoleName, String email,
            Set<ApiRoleName> roles, boolean enabled, boolean passwordChangeRequired,
            Instant createdAt, Instant updatedAt) {}

    public record TemporaryPasswordResponse(UserResponse user, String temporaryPassword) {}

    public record AuditResponse(
            UUID id, UUID accountId, String accountEmail, String eventType, String entityType,
            UUID entityId, Instant occurredAt, String description, String correlationId) {}
}
