package ru.mirea.accesscontrol.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.mirea.accesscontrol.dto.auth.AuthDtos;
import ru.mirea.accesscontrol.security.AccountPrincipal;
import ru.mirea.accesscontrol.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public AuthDtos.TokenResponse login(
            @Valid @RequestBody AuthDtos.LoginRequest body, HttpServletRequest request) {
        return authService.login(body, request.getHeader("User-Agent"), request.getRemoteAddr());
    }

    @PostMapping("/refresh")
    public AuthDtos.TokenResponse refresh(
            @Valid @RequestBody AuthDtos.RefreshRequest body, HttpServletRequest request) {
        return authService.refresh(
                body.refreshToken(), request.getHeader("User-Agent"), request.getRemoteAddr());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody AuthDtos.LogoutRequest body) {
        authService.logout(body.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public AuthDtos.UserResponse me(@AuthenticationPrincipal AccountPrincipal principal) {
        return authService.me(principal);
    }

    @PostMapping("/password")
    public ResponseEntity<Void> password(
            @AuthenticationPrincipal AccountPrincipal principal,
            @Valid @RequestBody AuthDtos.PasswordRequest body) {
        authService.changePassword(principal, body);
        return ResponseEntity.noContent().build();
    }
}
