package ru.mirea.accesscontrol.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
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
import ru.mirea.accesscontrol.dto.admin.AdminDtos.AuditResponse;
import ru.mirea.accesscontrol.dto.admin.AdminDtos.TemporaryPasswordResponse;
import ru.mirea.accesscontrol.dto.admin.AdminDtos.UserCreate;
import ru.mirea.accesscontrol.dto.admin.AdminDtos.UserResponse;
import ru.mirea.accesscontrol.dto.admin.AdminDtos.UserUpdate;
import ru.mirea.accesscontrol.service.AdminAuditService;
import ru.mirea.accesscontrol.service.AdminUserService;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminUserService users;
    private final AdminAuditService audit;

    public AdminController(AdminUserService users, AdminAuditService audit) {
        this.users = users;
        this.audit = audit;
    }

    @GetMapping("/users")
    public Page<UserResponse> users(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return users.list(page, size);
    }

    @PostMapping("/users")
    public ResponseEntity<TemporaryPasswordResponse> create(
            @Valid @RequestBody UserCreate body, Authentication authentication) {
        return ResponseEntity.status(201).body(users.create(body, authentication));
    }

    @PutMapping("/users/{id}")
    public UserResponse update(
            @PathVariable UUID id, @Valid @RequestBody UserUpdate body,
            Authentication authentication) {
        return users.update(id, body, authentication);
    }

    @PostMapping("/users/{id}/reset-password")
    public TemporaryPasswordResponse resetPassword(
            @PathVariable UUID id, Authentication authentication) {
        return users.resetPassword(id, authentication);
    }

    @GetMapping("/audit")
    public Page<AuditResponse> audit(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "occurredAt,desc") String sort) {
        return audit.list(search, page, size, sort);
    }
}
