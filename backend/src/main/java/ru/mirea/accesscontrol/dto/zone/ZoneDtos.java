package ru.mirea.accesscontrol.dto.zone;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.mirea.accesscontrol.domain.ZoneType;

public final class ZoneDtos {
    private ZoneDtos() {}

    public record ZoneWrite(
            @NotBlank @Size(max = 150) String name,
            @NotNull ZoneType type) {}

    public record ZoneResponse(Long id, String name, ZoneType type, boolean enabled) {}
}
