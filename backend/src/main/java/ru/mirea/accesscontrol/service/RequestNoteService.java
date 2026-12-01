package ru.mirea.accesscontrol.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.accesscontrol.domain.Account;
import ru.mirea.accesscontrol.domain.RequestNote;
import ru.mirea.accesscontrol.dto.request.RequestDtos.NoteResponse;
import ru.mirea.accesscontrol.dto.request.RequestDtos.NoteWrite;
import ru.mirea.accesscontrol.error.ApiException;
import ru.mirea.accesscontrol.repository.AccessRequestRepository;
import ru.mirea.accesscontrol.repository.RequestNoteRepository;
import ru.mirea.accesscontrol.security.CurrentAccountService;

@Service
public class RequestNoteService {
    private final RequestNoteRepository notes;
    private final AccessRequestRepository requests;
    private final CurrentAccountService currentAccount;
    private final AuditService audit;

    public RequestNoteService(
            RequestNoteRepository notes, AccessRequestRepository requests,
            CurrentAccountService currentAccount, AuditService audit) {
        this.notes = notes;
        this.requests = requests;
        this.currentAccount = currentAccount;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> list(UUID requestId) {
        ensureRequest(requestId);
        List<NoteResponse> result = new ArrayList<>();
        for (RequestNote note : notes.findByRequestIdOrderByCreatedAtAsc(requestId)) {
            result.add(toResponse(note));
        }
        return result;
    }

    @Transactional
    public NoteResponse create(UUID requestId, NoteWrite body, Authentication authentication) {
        Account actor = currentAccount.get(authentication);
        RequestNote note = new RequestNote();
        note.setRequest(requests.findById(requestId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Request not found")));
        note.setAuthor(actor);
        note.setContent(body.content().trim());
        note.setPinned(body.pinned());
        note = notes.save(note);
        audit.write(actor, "REQUEST_NOTE_CREATE", "REQUEST_NOTE", note.getId(),
                "Added note to request " + requestId);
        return toResponse(note);
    }

    @Transactional
    public NoteResponse update(
            UUID requestId, UUID noteId, NoteWrite body, Authentication authentication) {
        Account actor = currentAccount.get(authentication);
        RequestNote note = require(requestId, noteId);
        note.setContent(body.content().trim());
        note.setPinned(body.pinned());
        audit.write(actor, "REQUEST_NOTE_UPDATE", "REQUEST_NOTE", note.getId(),
                "Updated note on request " + requestId);
        return toResponse(note);
    }

    @Transactional
    public void delete(UUID requestId, UUID noteId, Authentication authentication) {
        Account actor = currentAccount.get(authentication);
        RequestNote note = require(requestId, noteId);
        notes.delete(note);
        audit.write(actor, "REQUEST_NOTE_DELETE", "REQUEST_NOTE", noteId,
                "Deleted note from request " + requestId);
    }

    private RequestNote require(UUID requestId, UUID noteId) {
        return notes.findByIdAndRequestId(noteId, requestId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Note not found"));
    }

    private void ensureRequest(UUID id) {
        if (!requests.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Request not found");
        }
    }

    private NoteResponse toResponse(RequestNote note) {
        Account author = note.getAuthor();
        return new NoteResponse(
                note.getId(), note.getRequest().getId(), author.getId(), author.getEmail(),
                note.getContent(), note.isPinned(), note.getCreatedAt(), note.getUpdatedAt());
    }
}
