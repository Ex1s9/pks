package ru.mirea.accesscontrol.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import ru.mirea.accesscontrol.domain.RequestPriority;
import ru.mirea.accesscontrol.domain.RequestStatus;

public final class RequestDtos {
    private RequestDtos() {}

    public record RequestWrite(
            @NotBlank @Size(max = 2000) String justification,
            @NotNull RequestStatus status,
            @Min(1) @Max(3650) int accessDays,
            boolean urgent,
            @NotNull Long requesterId,
            @NotNull Long recipientId,
            Long approverId,
            @NotEmpty Set<Long> zoneIds,
            @Size(max = 50) Set<@NotBlank @Size(max = 64) String> tags) {}

    public record RequestUpdate(
            @NotNull Long version,
            @NotBlank @Size(max = 2000) String justification,
            @NotNull RequestStatus status,
            @Min(1) @Max(3650) int accessDays,
            boolean urgent,
            @NotNull Long requesterId,
            @NotNull Long recipientId,
            Long approverId,
            @NotEmpty Set<Long> zoneIds,
            @Size(max = 50) Set<@NotBlank @Size(max = 64) String> tags) {}

    public record PersonRef(Long id, String displayName) {}
    public record ZoneRef(Long id, String name, String type) {}

    public record RequestResponse(
            UUID id, String code, String justification, RequestStatus status, int accessDays,
            boolean urgent, RequestPriority priority, PersonRef requester, PersonRef recipient,
            PersonRef approver, Set<ZoneRef> zones, Set<String> tags, Instant createdAt,
            Instant updatedAt, long version, boolean archived) {}

    public enum BulkOperation { ARCHIVE, RESTORE, CHANGE_STATUS, ADD_TAG, REMOVE_TAG }

    public record BulkRequest(
            @NotNull BulkOperation operation,
            @NotEmpty @Size(max = 1000) List<@NotNull UUID> ids,
            RequestStatus status,
            @Size(max = 64) String tag) {}

    public record BulkError(UUID id, String error) {}
    public record BulkResponse(List<UUID> successes, List<BulkError> errors) {}

    public record NoteWrite(
            @NotBlank @Size(max = 2000) String content,
            boolean pinned) {}

    public record NoteResponse(
            UUID id, UUID requestId, UUID authorAccountId, String author,
            String content, boolean pinned, Instant createdAt, Instant updatedAt) {}

    public enum ImportMode { CREATE_ONLY, UPSERT_BY_CODE }
    public record ImportApply(@NotBlank String token, @NotNull ImportMode mode) {}
    public record ImportRowError(long row, String message) {}
    public record ImportPreview(
            String token, int validCount, int errorCount, List<ImportRowError> errors) {}
    public record ImportResult(int created, int updated, List<ImportRowError> errors) {}
}
