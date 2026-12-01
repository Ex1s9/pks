package ru.mirea.accesscontrol.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import ru.mirea.accesscontrol.domain.RequestPriority;
import ru.mirea.accesscontrol.domain.RequestStatus;
import ru.mirea.accesscontrol.dto.request.RequestDtos.*;
import ru.mirea.accesscontrol.service.RequestBulkService;
import ru.mirea.accesscontrol.service.RequestCsvService;
import ru.mirea.accesscontrol.service.RequestNoteService;
import ru.mirea.accesscontrol.service.RequestService;

@RestController
@RequestMapping("/api/requests")
public class RequestController {
    private final RequestService requests;
    private final RequestNoteService notes;
    private final RequestCsvService csv;
    private final RequestBulkService bulk;

    public RequestController(
            RequestService requests, RequestNoteService notes, RequestCsvService csv,
            RequestBulkService bulk) {
        this.requests = requests;
        this.notes = notes;
        this.csv = csv;
        this.bulk = bulk;
    }

    @GetMapping
    public Page<RequestResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long zoneId,
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(required = false) Boolean urgent,
            @RequestParam(required = false) RequestPriority priority,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "false") Boolean archived,
            @RequestParam(required = false) Integer accessDaysMin,
            @RequestParam(required = false) Integer accessDaysMax,
            @RequestParam(required = false) String accessDaysOp,
            @RequestParam(required = false) Integer accessDaysValue,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        return requests.findAll(search, zoneId, status, urgent, priority, tag, archived,
                accessDaysMin, accessDaysMax, accessDaysOp, accessDaysValue, page, size, sort);
    }

    @GetMapping("/{id}")
    public RequestResponse get(@PathVariable UUID id) {
        return requests.get(id);
    }

    @PostMapping
    public ResponseEntity<RequestResponse> create(
            @Valid @RequestBody RequestWrite body, Authentication authentication) {
        return ResponseEntity.status(201).body(requests.create(body, authentication));
    }

    @PutMapping("/{id}")
    public RequestResponse update(
            @PathVariable UUID id, @Valid @RequestBody RequestUpdate body,
            Authentication authentication) {
        return requests.update(id, body, authentication);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> archive(
            @PathVariable UUID id, Authentication authentication) {
        requests.archive(id, authentication);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restore")
    public RequestResponse restore(@PathVariable UUID id, Authentication authentication) {
        return requests.restore(id, authentication);
    }

    @DeleteMapping("/{id}/permanent")
    public ResponseEntity<Void> permanentDelete(
            @PathVariable UUID id, Authentication authentication) {
        requests.permanentDelete(id, authentication);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/bulk")
    public BulkResponse bulk(
            @Valid @RequestBody BulkRequest body, Authentication authentication) {
        return bulk.apply(body, authentication);
    }

    @GetMapping("/{id}/notes")
    public List<NoteResponse> notes(@PathVariable UUID id) {
        return notes.list(id);
    }

    @PostMapping("/{id}/notes")
    public ResponseEntity<NoteResponse> addNote(
            @PathVariable UUID id, @Valid @RequestBody NoteWrite body,
            Authentication authentication) {
        return ResponseEntity.status(201).body(notes.create(id, body, authentication));
    }

    @PutMapping("/{requestId}/notes/{noteId}")
    public NoteResponse updateNote(
            @PathVariable UUID requestId, @PathVariable UUID noteId,
            @Valid @RequestBody NoteWrite body, Authentication authentication) {
        return notes.update(requestId, noteId, body, authentication);
    }

    @DeleteMapping("/{requestId}/notes/{noteId}")
    public ResponseEntity<Void> deleteNote(
            @PathVariable UUID requestId, @PathVariable UUID noteId,
            Authentication authentication) {
        notes.delete(requestId, noteId, authentication);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long zoneId,
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(required = false) Boolean urgent,
            @RequestParam(required = false) RequestPriority priority,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "false") Boolean archived,
            @RequestParam(required = false) Integer accessDaysMin,
            @RequestParam(required = false) Integer accessDaysMax,
            @RequestParam(required = false) String accessDaysOp,
            @RequestParam(required = false) Integer accessDaysValue) {
        byte[] body = csv.export(search, zoneId, status, urgent, priority, tag, archived,
                accessDaysMin, accessDaysMax, accessDaysOp, accessDaysValue);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=requests.csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(body);
    }

    @PostMapping(value = "/import/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportPreview preview(@RequestPart("file") MultipartFile file) {
        return csv.preview(file);
    }

    @PostMapping("/import/apply")
    public ImportResult apply(
            @Valid @RequestBody ImportApply body, Authentication authentication) {
        return csv.apply(body.token(), body.mode(), authentication);
    }
}
