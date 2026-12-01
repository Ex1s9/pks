package ru.mirea.accesscontrol.service;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.accesscontrol.domain.Account;
import ru.mirea.accesscontrol.domain.Zone;
import ru.mirea.accesscontrol.dto.zone.ZoneDtos.ZoneResponse;
import ru.mirea.accesscontrol.dto.zone.ZoneDtos.ZoneWrite;
import ru.mirea.accesscontrol.error.ApiException;
import ru.mirea.accesscontrol.repository.AccountRepository;
import ru.mirea.accesscontrol.repository.ZoneRepository;
import ru.mirea.accesscontrol.security.AccountPrincipal;

@Service
public class ZoneService {
    private final ZoneRepository zones;
    private final AccountRepository accounts;
    private final AuditService audit;

    public ZoneService(ZoneRepository zones, AccountRepository accounts, AuditService audit) {
        this.zones = zones;
        this.accounts = accounts;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ZoneResponse> list(boolean includeDisabled, Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMINISTRATOR"));
        return zones.findAll(Sort.by("name")).stream()
                .filter(zone -> zone.isEnabled() || (includeDisabled && admin))
                .map(this::response).toList();
    }

    @Transactional
    public ZoneResponse create(ZoneWrite body, Authentication authentication) {
        if (zones.findByNameIgnoreCase(body.name().trim()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Zone name already exists");
        }
        Zone zone = new Zone();
        apply(zone, body);
        zone = zones.save(zone);
        audit.write(actor(authentication), "ZONE_CREATE", "ZONE", null,
                "Created zone " + zone.getName() + " (#" + zone.getId() + ")");
        return response(zone);
    }

    @Transactional
    public ZoneResponse update(Long id, ZoneWrite body, Authentication authentication) {
        Zone zone = require(id);
        zones.findByNameIgnoreCase(body.name().trim())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> { throw new ApiException(HttpStatus.CONFLICT, "Zone name already exists"); });
        apply(zone, body);
        audit.write(actor(authentication), "ZONE_UPDATE", "ZONE", null,
                "Updated zone " + zone.getName() + " (#" + id + ")");
        return response(zone);
    }

    @Transactional
    public ZoneResponse setEnabled(Long id, boolean enabled, Authentication authentication) {
        Zone zone = require(id);
        zone.setEnabled(enabled);
        audit.write(actor(authentication), enabled ? "ZONE_ENABLE" : "ZONE_DISABLE", "ZONE", null,
                (enabled ? "Enabled zone " : "Disabled zone ") + zone.getName() + " (#" + id + ")");
        return response(zone);
    }

    private void apply(Zone zone, ZoneWrite body) {
        zone.setName(body.name().trim());
        zone.setType(body.type());
    }

    private Zone require(Long id) {
        return zones.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Zone not found"));
    }

    private Account actor(Authentication authentication) {
        if (!(authentication.getPrincipal() instanceof AccountPrincipal principal)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return accounts.findById(principal.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account not found"));
    }

    private ZoneResponse response(Zone zone) {
        return new ZoneResponse(zone.getId(), zone.getName(), zone.getType(), zone.isEnabled());
    }
}
