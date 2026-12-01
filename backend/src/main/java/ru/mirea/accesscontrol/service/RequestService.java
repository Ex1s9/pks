package ru.mirea.accesscontrol.service;

import jakarta.persistence.criteria.JoinType;
import java.time.Year;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import ru.mirea.accesscontrol.domain.AccessRequest;
import ru.mirea.accesscontrol.domain.Account;
import ru.mirea.accesscontrol.domain.Person;
import ru.mirea.accesscontrol.domain.RequestPriority;
import ru.mirea.accesscontrol.domain.RequestStatus;
import ru.mirea.accesscontrol.domain.Zone;
import ru.mirea.accesscontrol.domain.ZoneType;
import ru.mirea.accesscontrol.dto.request.RequestDtos.*;
import ru.mirea.accesscontrol.error.ApiException;
import ru.mirea.accesscontrol.repository.AccessRequestRepository;
import ru.mirea.accesscontrol.repository.AccountRepository;
import ru.mirea.accesscontrol.repository.PersonRepository;
import ru.mirea.accesscontrol.repository.ZoneRepository;
import ru.mirea.accesscontrol.security.AccountPrincipal;

@Service
public class RequestService {
    private static final Set<String> SORT_FIELDS =
            Set.of("code", "createdAt", "accessDays", "priority", "status");

    private final AccessRequestRepository requests;
    private final PersonRepository people;
    private final ZoneRepository zones;
    private final AccountRepository accounts;
    private final AuditService audit;
    private final TransactionTemplate requiresNew;
    private final boolean permanentDeleteEnabled;

    public RequestService(
            AccessRequestRepository requests, PersonRepository people, ZoneRepository zones,
            AccountRepository accounts, AuditService audit, PlatformTransactionManager txManager,
            @Value("${app.permanent-delete-enabled:false}") boolean permanentDeleteEnabled) {
        this.requests = requests;
        this.people = people;
        this.zones = zones;
        this.accounts = accounts;
        this.audit = audit;
        this.permanentDeleteEnabled = permanentDeleteEnabled;
        this.requiresNew = new TransactionTemplate(txManager);
        this.requiresNew.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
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
        Specification<AccessRequest> spec = (root, query, cb) -> cb.conjunction();
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> {
                query.distinct(true);
                var requester = root.join("requester", JoinType.LEFT);
                var recipient = root.join("recipient", JoinType.LEFT);
                var tags = root.<AccessRequest, String>joinSet("tags", JoinType.LEFT);
                return cb.or(
                        cb.like(cb.lower(root.get("code")), pattern),
                        cb.like(cb.lower(root.get("justification")), pattern),
                        cb.like(cb.lower(requester.get("firstName")), pattern),
                        cb.like(cb.lower(requester.get("lastName")), pattern),
                        cb.like(cb.lower(recipient.get("firstName")), pattern),
                        cb.like(cb.lower(recipient.get("lastName")), pattern),
                        cb.like(cb.lower(tags), pattern));
            });
        }
        if (zoneId != null) spec = spec.and((root, query, cb) -> {
            query.distinct(true);
            return cb.equal(root.join("zones").get("id"), zoneId);
        });
        if (status != null) spec = spec.and((r, q, cb) -> cb.equal(r.get("status"), status));
        if (urgent != null) spec = spec.and((r, q, cb) -> cb.equal(r.get("urgent"), urgent));
        if (priority != null) spec = spec.and((r, q, cb) -> cb.equal(r.get("priority"), priority));
        if (tag != null && !tag.isBlank()) spec = spec.and((root, query, cb) -> {
            query.distinct(true);
            return cb.equal(cb.lower(root.<AccessRequest, String>joinSet("tags")),
                    tag.trim().toLowerCase(Locale.ROOT));
        });
        if (archived != null) spec = spec.and((r, q, cb) -> cb.equal(r.get("archived"), archived));
        if (accessDaysMin != null) spec = spec.and((r, q, cb) ->
                cb.greaterThanOrEqualTo(r.get("accessDays"), accessDaysMin));
        if (accessDaysMax != null) spec = spec.and((r, q, cb) ->
                cb.lessThanOrEqualTo(r.get("accessDays"), accessDaysMax));
        if (accessDaysOp != null || accessDaysValue != null) {
            if (accessDaysOp == null || accessDaysValue == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "accessDaysOp and accessDaysValue must be supplied together");
            }
            String op = accessDaysOp.toUpperCase(Locale.ROOT);
            spec = spec.and((r, q, cb) -> switch (op) {
                case "LT" -> cb.lessThan(r.get("accessDays"), accessDaysValue);
                case "LTE" -> cb.lessThanOrEqualTo(r.get("accessDays"), accessDaysValue);
                case "EQ" -> cb.equal(r.get("accessDays"), accessDaysValue);
                case "GTE" -> cb.greaterThanOrEqualTo(r.get("accessDays"), accessDaysValue);
                case "GT" -> cb.greaterThan(r.get("accessDays"), accessDaysValue);
                default -> throw new ApiException(HttpStatus.BAD_REQUEST,
                        "accessDaysOp must be LT, LTE, EQ, GTE or GT");
            });
        }
        return spec;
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
        audit.write(actor(authentication), "REQUEST_DELETE", "ACCESS_REQUEST", id,
                "Permanently deleted request " + code);
    }

    public BulkResponse bulk(BulkRequest body, Authentication authentication) {
        validateBulk(body);
        List<UUID> successes = new java.util.ArrayList<>();
        List<BulkError> errors = new java.util.ArrayList<>();
        for (UUID id : body.ids()) {
            try {
                requiresNew.executeWithoutResult(status -> bulkOne(id, body, authentication));
                successes.add(id);
            } catch (RuntimeException ex) {
                errors.add(new BulkError(id, userMessage(ex)));
            }
        }
        return new BulkResponse(successes, errors);
    }

    private void bulkOne(UUID id, BulkRequest body, Authentication authentication) {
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

    private void validateBulk(BulkRequest body) {
        if (body.operation() == BulkOperation.CHANGE_STATUS && body.status() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "status is required for CHANGE_STATUS");
        }
        if ((body.operation() == BulkOperation.ADD_TAG || body.operation() == BulkOperation.REMOVE_TAG)
                && (body.tag() == null || body.tag().isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "tag is required for tag operation");
        }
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
        if (selectedZones.size() != new LinkedHashSet<>(zoneIds).size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "One or more zones do not exist");
        }
        request.setZones(new LinkedHashSet<>(selectedZones));
        request.setTags(normalizeTags(tags));
        request.setPriority(calculatePriority(urgent, selectedZones));
    }

    public static RequestPriority calculatePriority(boolean urgent, Iterable<Zone> zones) {
        if (urgent) return RequestPriority.HIGH;
        boolean medium = false;
        for (Zone zone : zones) {
            if (zone.getType() == ZoneType.SERVICE) return RequestPriority.HIGH;
            if (zone.getType() == ZoneType.LABORATORY || zone.getType() == ZoneType.ADMINISTRATIVE) {
                medium = true;
            }
        }
        return medium ? RequestPriority.MEDIUM : RequestPriority.LOW;
    }

    private Sort parseSort(String value) {
        String[] parts = (value == null || value.isBlank() ? "createdAt,desc" : value).split(",");
        if (parts.length > 2 || !SORT_FIELDS.contains(parts[0])) {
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
            if (!requests.existsByCode(code)) return code;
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
        if (tags != null) tags.forEach(tag -> result.add(normalizeTag(tag)));
        return result;
    }

    private String normalizeTag(String tag) {
        return tag.trim().toLowerCase(Locale.ROOT);
    }

    public RequestResponse toResponse(AccessRequest request) {
        return new RequestResponse(
                request.getId(), request.getCode(), request.getJustification(), request.getStatus(),
                request.getAccessDays(), request.isUrgent(), request.getPriority(),
                personRef(request.getRequester()), personRef(request.getRecipient()),
                personRef(request.getApprover()),
                request.getZones().stream().map(zone -> new ZoneRef(
                        zone.getId(), zone.getName(), zone.getType().name()))
                        .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new)),
                new LinkedHashSet<>(request.getTags()), request.getCreatedAt(), request.getUpdatedAt(),
                request.getVersion(), request.isArchived());
    }

    private PersonRef personRef(Person person) {
        if (person == null) return null;
        return new PersonRef(person.getId(),
                (person.getLastName() + " " + person.getFirstName()).trim());
    }

    public Account actor(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof AccountPrincipal p)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return accounts.findById(p.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account not found"));
    }

    private void audit(Authentication authentication, String type, AccessRequest request, String text) {
        audit.write(actor(authentication), type, "ACCESS_REQUEST", request.getId(), text);
    }

    private String userMessage(RuntimeException ex) {
        return ex instanceof ApiException ? ex.getMessage() : "Operation failed";
    }
}
