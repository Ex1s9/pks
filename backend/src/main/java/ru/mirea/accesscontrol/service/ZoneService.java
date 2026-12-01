package ru.mirea.accesscontrol.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.accesscontrol.domain.Zone;
import ru.mirea.accesscontrol.dto.zone.ZoneDtos.ZoneResponse;
import ru.mirea.accesscontrol.dto.zone.ZoneDtos.ZoneWrite;
import ru.mirea.accesscontrol.error.ApiException;
import ru.mirea.accesscontrol.repository.ZoneRepository;
import ru.mirea.accesscontrol.security.CurrentAccountService;

@Service
public class ZoneService {
    private final ZoneRepository zones;
    private final CurrentAccountService currentAccount;
    private final AuditService audit;

    public ZoneService(ZoneRepository zones, CurrentAccountService currentAccount, AuditService audit) {
        this.zones = zones;
        this.currentAccount = currentAccount;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ZoneResponse> list(boolean includeDisabled, Authentication authentication) {
        boolean admin = authentication.getAuthorities()
                .contains(new SimpleGrantedAuthority("ROLE_ADMINISTRATOR"));
        List<ZoneResponse> result = new ArrayList<>();
        for (Zone zone : zones.findAll(Sort.by("name"))) {
            if (zone.isEnabled() || (includeDisabled && admin)) {
                result.add(response(zone));
            }
        }
        return result;
    }

    @Transactional
    public ZoneResponse create(ZoneWrite body, Authentication authentication) {
        if (zones.findByNameIgnoreCase(body.name().trim()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Zone name already exists");
        }
        Zone zone = new Zone();
        apply(zone, body);
        zone = zones.save(zone);
        audit.write(currentAccount.get(authentication), "ZONE_CREATE", "ZONE", null,
                "Created zone " + zone.getName() + " (#" + zone.getId() + ")");
        return response(zone);
    }

    @Transactional
    public ZoneResponse update(Long id, ZoneWrite body, Authentication authentication) {
        Zone zone = require(id);
        Zone other = zones.findByNameIgnoreCase(body.name().trim()).orElse(null);
        if (other != null && !other.getId().equals(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Zone name already exists");
        }
        apply(zone, body);
        audit.write(currentAccount.get(authentication), "ZONE_UPDATE", "ZONE", null,
                "Updated zone " + zone.getName() + " (#" + id + ")");
        return response(zone);
    }

    @Transactional
    public ZoneResponse setEnabled(Long id, boolean enabled, Authentication authentication) {
        Zone zone = require(id);
        zone.setEnabled(enabled);
        audit.write(currentAccount.get(authentication), enabled ? "ZONE_ENABLE" : "ZONE_DISABLE", "ZONE", null,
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

    private ZoneResponse response(Zone zone) {
        return new ZoneResponse(zone.getId(), zone.getName(), zone.getType(), zone.isEnabled());
    }
}
