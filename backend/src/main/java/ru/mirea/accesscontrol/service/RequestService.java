package ru.mirea.accesscontrol.service;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.SetJoin;
import java.time.Year;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import ru.mirea.accesscontrol.domain.AccessRequest;
import ru.mirea.accesscontrol.domain.Person;
import ru.mirea.accesscontrol.domain.RequestPriority;
import ru.mirea.accesscontrol.domain.RequestStatus;
import ru.mirea.accesscontrol.domain.Zone;
import ru.mirea.accesscontrol.domain.ZoneType;
import ru.mirea.accesscontrol.dto.request.RequestDtos.*;
import ru.mirea.accesscontrol.error.ApiException;
import ru.mirea.accesscontrol.repository.AccessRequestRepository;
import ru.mirea.accesscontrol.repository.PersonRepository;
import ru.mirea.accesscontrol.repository.ZoneRepository;
import ru.mirea.accesscontrol.security.CurrentAccountService;

@Service
public class RequestService {
    private static final Set<String> SORT_FIELDS =
            Set.of("code", "createdAt", "accessDays", "priority", "status");

    private final AccessRequestRepository requests;
    private final PersonRepository people;
    private final ZoneRepository zones;
    private final CurrentAccountService currentAccount;
    private final AuditService audit;
    private final boolean permanentDeleteEnabled;

    public RequestService(
            AccessRequestRepository requests, PersonRepository people, ZoneRepository zones,
            CurrentAccountService currentAccount, AuditService audit,
            @Value("${app.permanent-delete-enabled:false}") boolean permanentDeleteEnabled) {
        this.requests = requests;
        this.people = people;
        this.zones = zones;
        this.currentAccount = currentAccount;
        this.audit = audit;
        this.permanentDeleteEnabled = permanentDeleteEnabled;
    }

    @Transactional(readOnly = true)
    public Page<RequestResponse> findAll(
            String search, Long zoneId, RequestStatus status, Boolean urgent,
            RequestPriority priority, String tag, Boolean archived, Integer accessDaysMin,
            Integer accessDaysMax, String accessDaysOp, Integer accessDaysValue,
            int page, int size, String sort) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Page must be >= 0 and size between 1 and 100");
        }
        Sort safeSort = parseSort(sort);
        Specification<AccessRequest> spec = buildSpecification(
                search, zoneId, status, urgent, priority, tag, archived,
                accessDaysMin, accessDaysMax, accessDaysOp, accessDaysValue);
        return requests.findAll(spec, PageRequest.of(page, size, safeSort)).map(this::toResponse);
    }

    public Specification<AccessRequest> buildSpecification(
            String search, Long zoneId, RequestStatus status, Boolean urgent,
            RequestPriority priority, String tag, Boolean archived, Integer accessDaysMin,
            Integer accessDaysMax, String accessDaysOp, Integer accessDaysValue) {
        validateAccessDaysFilter(accessDaysOp, accessDaysValue);
        return (root, query, builder) -> {
            List<Predicate> filters = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                query.distinct(true);
                Join<AccessRequest, Person> requester = root.join("requester", JoinType.LEFT);
                Join<AccessRequest, Person> recipient = root.join("recipient", JoinType.LEFT);
                SetJoin<AccessRequest, String> tags = root.joinSet("tags", JoinType.LEFT);
                filters.add(builder.or(
                        builder.like(builder.lower(root.get("code")), pattern),
                        builder.like(builder.lower(root.get("justification")), pattern),
                        builder.like(builder.lower(requester.get("firstName")), pattern),
                        builder.like(builder.lower(requester.get("lastName")), pattern),
                        builder.like(builder.lower(recipient.get("firstName")), pattern),
                        builder.like(builder.lower(recipient.get("lastName")), pattern),
                        builder.like(builder.lower(tags), pattern)));
            }
            if (zoneId != null) {
                query.distinct(true);
                filters.add(builder.equal(root.join("zones").get("id"), zoneId));
            }
            if (status != null) {
                filters.add(builder.equal(root.get("status"), status));
            }
            if (urgent != null) {
                filters.add(builder.equal(root.get("urgent"), urgent));
            }
            if (priority != null) {
                filters.add(builder.equal(root.get("priority"), priority));
            }
            if (tag != null && !tag.isBlank()) {
                query.distinct(true);
                filters.add(builder.equal(builder.lower(root.joinSet("tags")),
                        tag.trim().toLowerCase(Locale.ROOT)));
            }
            if (archived != null) {
                filters.add(builder.equal(root.get("archived"), archived));
            }
            if (accessDaysMin != null) {
                filters.add(builder.greaterThanOrEqualTo(root.get("accessDays"), accessDaysMin));
            }
            if (accessDaysMax != null) {
                filters.add(builder.lessThanOrEqualTo(root.get("accessDays"), accessDaysMax));
            }
            if (accessDaysOp != null) {
                filters.add(compareAccessDays(builder, root.get("accessDays"),
                        accessDaysOp.toUpperCase(Locale.ROOT), accessDaysValue));
            }
            return builder.and(filters.toArray(new Predicate[0]));
        };
    }

    private void validateAccessDaysFilter(String operation, Integer value) {
        if (operation == null && value == null) {
            return;
        }
        if (operation == null || value == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "accessDaysOp and accessDaysValue must be supplied together");
        }
        if (!Set.of("LT", "LTE", "EQ", "GTE", "GT").contains(operation.toUpperCase(Locale.ROOT))) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "accessDaysOp must be LT, LTE, EQ, GTE or GT");
        }
    }

    private Predicate compareAccessDays(
            CriteriaBuilder builder, Path<Integer> days, String operation, int value) {
        switch (operation) {
            case "LT":
                return builder.lessThan(days, value);
            case "LTE":
                return builder.lessThanOrEqualTo(days, value);
            case "GTE":
                return builder.greaterThanOrEqualTo(days, value);
            case "GT":
                return builder.greaterThan(days, value);
            default:
                return builder.equal(days, value);
        }
    }

    @Transactional(readOnly = true)
    public RequestResponse get(UUID id) {
        return toResponse(require(id));
    }

    @Transactional
    public RequestResponse create(RequestWrite body, Authentication authentication) {
        AccessRequest request = new AccessRequest();
        request.setCode(nextCode());
        apply(request, body.justification(), body.status(), body.accessDays(), body.urgent(),
                body.requesterId(), body.recipientId(), body.approverId(), body.zoneIds(), body.tags());
        request = requests.save(request);
        audit(authentication, "REQUEST_CREATE", request, "Created request " + request.getCode());
        return toResponse(request);
    }

    @Transactional
    public RequestResponse update(UUID id, RequestUpdate body, Authentication authentication) {
        AccessRequest request = require(id);
        if (request.getVersion() != body.version()) {
            throw new ApiException(HttpStatus.CONFLICT, "Request version mismatch");
        }
        apply(request, body.justification(), body.status(), body.accessDays(), body.urgent(),
                body.requesterId(), body.recipientId(), body.approverId(), body.zoneIds(), body.tags());
        requests.flush();
        audit(authentication, "REQUEST_UPDATE", request, "Updated request " + request.getCode());
        return toResponse(request);
    }

    @Transactional
    public void archive(UUID id, Authentication authentication) {
        AccessRequest request = require(id);
        request.setArchived(true);
        audit(authentication, "REQUEST_ARCHIVE", request, "Archived request " + request.getCode());
    }

    @Transactional
    public RequestResponse restore(UUID id, Authentication authentication) {
        AccessRequest request = require(id);
        request.setArchived(false);
        audit(authentication, "REQUEST_RESTORE", request, "Restored request " + request.getCode());
        return toResponse(request);
    }

    @Transactional
    public void permanentDelete(UUID id, Authentication authentication) {
        if (!permanentDeleteEnabled) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Permanent deletion is disabled");
        }
        AccessRequest request = require(id);
        String code = request.getCode();
        requests.deleteGrantedAccessByRequestId(id);
        requests.detachHistoryByRequestId(id);
        requests.delete(request);
        requests.flush();
        audit.write(currentAccount.get(authentication), "REQUEST_DELETE", "ACCESS_REQUEST", id,
                "Permanently deleted request " + code);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void applyBulkOperation(UUID id, BulkRequest body, Authentication authentication) {
        AccessRequest request = require(id);
        switch (body.operation()) {
            case ARCHIVE -> request.setArchived(true);
            case RESTORE -> request.setArchived(false);
            case CHANGE_STATUS -> request.setStatus(body.status());
            case ADD_TAG -> request.getTags().add(normalizeTag(body.tag()));
            case REMOVE_TAG -> request.getTags().remove(normalizeTag(body.tag()));
        }
        audit(authentication, "REQUEST_BULK", request,
                body.operation() + " on request " + request.getCode());
    }

    private void apply(
            AccessRequest request, String justification, RequestStatus status, int accessDays,
            boolean urgent, Long requesterId, Long recipientId, Long approverId,
            Set<Long> zoneIds, Set<String> tags) {
        request.setJustification(justification.trim());
        request.setStatus(status);
        request.setAccessDays(accessDays);
        request.setUrgent(urgent);
        request.setRequester(person(requesterId));
        request.setRecipient(person(recipientId));
        request.setApprover(approverId == null ? null : person(approverId));
        List<Zone> selectedZones = zones.findAllById(zoneIds);
        if (selectedZones.size() != zoneIds.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "One or more zones do not exist");
        }
        request.setZones(new LinkedHashSet<>(selectedZones));
        request.setTags(normalizeTags(tags));
        request.setPriority(calculatePriority(urgent, selectedZones));
    }

    public static RequestPriority calculatePriority(boolean urgent, Iterable<Zone> zones) {
        if (urgent) {
            return RequestPriority.HIGH;
        }
        boolean medium = false;
        for (Zone zone : zones) {
            if (zone.getType() == ZoneType.SERVICE) {
                return RequestPriority.HIGH;
            }
            if (zone.getType() == ZoneType.LABORATORY || zone.getType() == ZoneType.ADMINISTRATIVE) {
                medium = true;
            }
        }
        return medium ? RequestPriority.MEDIUM : RequestPriority.LOW;
    }

    private Sort parseSort(String value) {
        String[] parts = StringUtils.delimitedListToStringArray(
                value == null || value.isBlank() ? "createdAt,desc" : value, ",");
        if (parts.length == 0 || parts.length > 2 || !SORT_FIELDS.contains(parts[0])) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported sort field");
        }
        Sort.Direction direction;
        try {
            direction = parts.length == 1 ? Sort.Direction.ASC : Sort.Direction.fromString(parts[1]);
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Sort direction must be asc or desc");
        }
        return Sort.by(direction, parts[0]);
    }

    private String nextCode() {
        String prefix = "REQ-" + Year.now().getValue() + "-";
        for (int i = 0; i < 20; i++) {
            String code = prefix + "%06d".formatted(ThreadLocalRandom.current().nextInt(1_000_000));
            if (!requests.existsByCode(code)) {
                return code;
            }
        }
        throw new ApiException(HttpStatus.CONFLICT, "Could not allocate request code");
    }

    private Person person(Long id) {
        return people.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Person not found: " + id));
    }

    private AccessRequest require(UUID id) {
        return requests.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Request not found"));
    }

    private Set<String> normalizeTags(Set<String> tags) {
        Set<String> result = new LinkedHashSet<>();
        if (tags != null) {
            for (String tag : tags) {
                result.add(normalizeTag(tag));
            }
        }
        return result;
    }

    private String normalizeTag(String tag) {
        return tag.trim().toLowerCase(Locale.ROOT);
    }

    public RequestResponse toResponse(AccessRequest request) {
        Set<ZoneRef> zoneRefs = new LinkedHashSet<>();
        for (Zone zone : request.getZones()) {
            zoneRefs.add(new ZoneRef(zone.getId(), zone.getName(), zone.getType().name()));
        }
        return new RequestResponse(
                request.getId(), request.getCode(), request.getJustification(), request.getStatus(),
                request.getAccessDays(), request.isUrgent(), request.getPriority(),
                personRef(request.getRequester()), personRef(request.getRecipient()),
                personRef(request.getApprover()),
                zoneRefs,
                new LinkedHashSet<>(request.getTags()), request.getCreatedAt(), request.getUpdatedAt(),
                request.getVersion(), request.isArchived());
    }

    private PersonRef personRef(Person person) {
        if (person == null) {
            return null;
        }
        return new PersonRef(person.getId(),
                (person.getLastName() + " " + person.getFirstName()).trim());
    }

    private void audit(Authentication authentication, String type, AccessRequest request, String text) {
        audit.write(currentAccount.get(authentication), type, "ACCESS_REQUEST", request.getId(), text);
    }
}
