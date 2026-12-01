package ru.mirea.accesscontrol.service;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.Year;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ru.mirea.accesscontrol.domain.AccessRequest;
import ru.mirea.accesscontrol.domain.Account;
import ru.mirea.accesscontrol.domain.RequestPriority;
import ru.mirea.accesscontrol.domain.RequestStatus;
import ru.mirea.accesscontrol.domain.Zone;
import ru.mirea.accesscontrol.dto.request.RequestDtos.ImportPreview;
import ru.mirea.accesscontrol.dto.request.RequestDtos.ImportResult;
import ru.mirea.accesscontrol.dto.request.RequestDtos.ImportRowError;
import ru.mirea.accesscontrol.dto.request.RequestDtos.ImportMode;
import ru.mirea.accesscontrol.error.ApiException;
import ru.mirea.accesscontrol.repository.AccessRequestRepository;
import ru.mirea.accesscontrol.repository.ZoneRepository;

@Service
public class RequestCsvService {
    private static final String[] HEADERS =
            {"code", "justification", "status", "accessDays", "urgent", "zones", "tags"};
    private static final long TOKEN_TTL_SECONDS = 900;

    private final AccessRequestRepository requests;
    private final ZoneRepository zones;
    private final RequestService requestService;
    private final AuditService audit;
    private final Map<String, PreviewEntry> previews = new ConcurrentHashMap<>();

    public RequestCsvService(
            AccessRequestRepository requests, ZoneRepository zones,
            RequestService requestService, AuditService audit) {
        this.requests = requests;
        this.zones = zones;
        this.requestService = requestService;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public byte[] export(
            String search, Long zoneId, RequestStatus status, Boolean urgent,
            RequestPriority priority, String tag, Boolean archived, Integer accessDaysMin,
            Integer accessDaysMax, String accessDaysOp, Integer accessDaysValue) {
        var spec = requestService.buildSpecification(
                search, zoneId, status, urgent, priority, tag, archived,
                accessDaysMin, accessDaysMax, accessDaysOp, accessDaysValue);
        StringWriter output = new StringWriter();
        try (CSVPrinter csv = new CSVPrinter(output,
                CSVFormat.DEFAULT.builder().setHeader(HEADERS).get())) {
            for (AccessRequest request : requests.findAll(spec, Sort.by("createdAt").descending())) {
                csv.printRecord(
                        request.getCode(), request.getJustification(), request.getStatus(),
                        request.getAccessDays(), request.isUrgent(),
                        request.getZones().stream().map(Zone::getName).sorted()
                                .collect(Collectors.joining("|")),
                        request.getTags().stream().sorted().collect(Collectors.joining("|")));
            }
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not create CSV");
        }
        return output.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Transactional(readOnly = true)
    public ImportPreview preview(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CSV file is required");
        }
        String csv;
        try {
            csv = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Could not read CSV file");
        }
        ParseResult result = parse(csv);
        String token = UUID.randomUUID().toString();
        cleanupExpired();
        previews.put(token, new PreviewEntry(csv, Instant.now().plusSeconds(TOKEN_TTL_SECONDS)));
        return new ImportPreview(token, result.rows().size(), result.errors().size(), result.errors());
    }

    @Transactional
    public ImportResult apply(String token, ImportMode mode, Authentication authentication) {
        PreviewEntry entry = previews.remove(token);
        if (entry == null || entry.expiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Preview token is invalid or expired");
        }
        ParseResult parsed = parse(entry.csv());
        if (!parsed.errors().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Preview contains invalid rows");
        }
        Account actor = requestService.actor(authentication);
        int created = 0;
        int updated = 0;
        List<ImportRowError> errors = new ArrayList<>();
        for (ImportRow row : parsed.rows()) {
            try {
                AccessRequest request = row.code().isBlank()
                        ? null : requests.findByCode(row.code()).orElse(null);
                if (request != null && mode == ImportMode.CREATE_ONLY) {
                    errors.add(new ImportRowError(row.row(), "Code already exists"));
                    continue;
                }
                boolean isNew = request == null;
                if (isNew) {
                    request = new AccessRequest();
                    request.setCode(row.code().isBlank() ? nextCode() : row.code());
                    request.setRequester(actor.getPerson());
                    request.setRecipient(actor.getPerson());
                }
                request.setJustification(row.justification());
                request.setStatus(row.status());
                request.setAccessDays(row.accessDays());
                request.setUrgent(row.urgent());
                request.setZones(new LinkedHashSet<>(row.zones()));
                request.setTags(new LinkedHashSet<>(row.tags()));
                request.setPriority(RequestService.calculatePriority(row.urgent(), row.zones()));
                request = requests.save(request);
                audit.write(actor, "REQUEST_IMPORT", "ACCESS_REQUEST", request.getId(),
                        (isNew ? "Imported " : "Updated from import ") + request.getCode());
                if (isNew) created++; else updated++;
            } catch (RuntimeException ex) {
                errors.add(new ImportRowError(row.row(), "Could not apply row"));
            }
        }
        return new ImportResult(created, updated, errors);
    }

    private ParseResult parse(String csv) {
        List<ImportRow> rows = new ArrayList<>();
        List<ImportRowError> errors = new ArrayList<>();
        try (Reader reader = new StringReader(csv);
             CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setHeader().setSkipHeaderRecord(true).setIgnoreSurroundingSpaces(true).get()
                     .parse(reader)) {
            Set<String> headers = parser.getHeaderMap().keySet();
            if (!headers.containsAll(Arrays.asList(HEADERS))) {
                return new ParseResult(List.of(),
                        List.of(new ImportRowError(1, "Required headers: " + String.join(",", HEADERS))));
            }
            for (CSVRecord record : parser) {
                try {
                    rows.add(parseRow(record));
                } catch (IllegalArgumentException ex) {
                    errors.add(new ImportRowError(record.getRecordNumber() + 1, ex.getMessage()));
                }
            }
        } catch (IOException | IllegalArgumentException ex) {
            errors.add(new ImportRowError(1, "Malformed CSV: " + ex.getMessage()));
        }
        return new ParseResult(rows, errors);
    }

    private ImportRow parseRow(CSVRecord record) {
        String code = record.get("code").trim();
        if (!code.isEmpty() && (code.length() > 64 || !code.matches("[A-Za-z0-9_-]+"))) {
            throw new IllegalArgumentException("Invalid code");
        }
        String justification = record.get("justification").trim();
        if (justification.isEmpty() || justification.length() > 2000) {
            throw new IllegalArgumentException("Justification must contain 1..2000 characters");
        }
        RequestStatus status;
        int accessDays;
        try {
            status = RequestStatus.valueOf(record.get("status").trim().toUpperCase(Locale.ROOT));
            accessDays = Integer.parseInt(record.get("accessDays").trim());
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Invalid status or accessDays");
        }
        if (accessDays < 1 || accessDays > 3650) {
            throw new IllegalArgumentException("accessDays must be between 1 and 3650");
        }
        String urgentText = record.get("urgent").trim().toLowerCase(Locale.ROOT);
        if (!urgentText.equals("true") && !urgentText.equals("false")) {
            throw new IllegalArgumentException("urgent must be true or false");
        }
        Set<String> zoneNames = split(record.get("zones"));
        if (zoneNames.isEmpty()) throw new IllegalArgumentException("At least one zone is required");
        Set<Zone> rowZones = new LinkedHashSet<>();
        for (String name : zoneNames) {
            rowZones.add(zones.findByNameIgnoreCase(name)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown zone: " + name)));
        }
        Set<String> tags = split(record.get("tags")).stream()
                .map(value -> value.toLowerCase(Locale.ROOT))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (tags.size() > 50 || tags.stream().anyMatch(value -> value.length() > 64)) {
            throw new IllegalArgumentException("Invalid tags");
        }
        return new ImportRow(record.getRecordNumber() + 1, code, justification, status,
                accessDays, Boolean.parseBoolean(urgentText), rowZones, tags);
    }

    private Set<String> split(String value) {
        return Arrays.stream(value.split("\\|"))
                .map(String::trim).filter(part -> !part.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String nextCode() {
        String prefix = "REQ-" + Year.now().getValue() + "-";
        for (int i = 0; i < 20; i++) {
            String code = prefix + "%06d".formatted(ThreadLocalRandom.current().nextInt(1_000_000));
            if (!requests.existsByCode(code)) return code;
        }
        throw new ApiException(HttpStatus.CONFLICT, "Could not allocate request code");
    }

    private void cleanupExpired() {
        Instant now = Instant.now();
        previews.entrySet().removeIf(entry -> entry.getValue().expiresAt().isBefore(now));
    }

    private record PreviewEntry(String csv, Instant expiresAt) {}
    private record ParseResult(List<ImportRow> rows, List<ImportRowError> errors) {}
    private record ImportRow(
            long row, String code, String justification, RequestStatus status, int accessDays,
            boolean urgent, Set<Zone> zones, Set<String> tags) {}
}
