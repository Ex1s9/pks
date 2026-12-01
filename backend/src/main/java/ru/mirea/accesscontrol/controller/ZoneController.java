package ru.mirea.accesscontrol.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.mirea.accesscontrol.dto.zone.ZoneDtos.ZoneResponse;
import ru.mirea.accesscontrol.dto.zone.ZoneDtos.ZoneWrite;
import ru.mirea.accesscontrol.service.ZoneService;

@RestController
@RequestMapping("/api/zones")
public class ZoneController {
    private final ZoneService zones;

    public ZoneController(ZoneService zones) {
        this.zones = zones;
    }

    @GetMapping
    public List<ZoneResponse> list(
            @RequestParam(defaultValue = "false") boolean includeDisabled,
            Authentication authentication) {
        return zones.list(includeDisabled, authentication);
    }

    @PostMapping
    public ResponseEntity<ZoneResponse> create(
            @Valid @RequestBody ZoneWrite body, Authentication authentication) {
        return ResponseEntity.status(201).body(zones.create(body, authentication));
    }

    @PutMapping("/{id}")
    public ZoneResponse update(
            @PathVariable Long id, @Valid @RequestBody ZoneWrite body,
            Authentication authentication) {
        return zones.update(id, body, authentication);
    }

    @PostMapping("/{id}/enable")
    public ZoneResponse enable(@PathVariable Long id, Authentication authentication) {
        return zones.setEnabled(id, true, authentication);
    }

    @PostMapping("/{id}/disable")
    public ZoneResponse disable(@PathVariable Long id, Authentication authentication) {
        return zones.setEnabled(id, false, authentication);
    }
}
