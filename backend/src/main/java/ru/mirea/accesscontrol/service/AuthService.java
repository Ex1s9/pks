package ru.mirea.accesscontrol.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.accesscontrol.domain.Account;
import ru.mirea.accesscontrol.domain.ApiRole;
import ru.mirea.accesscontrol.domain.Person;
import ru.mirea.accesscontrol.domain.RefreshSession;
import ru.mirea.accesscontrol.dto.auth.AuthDtos;
import ru.mirea.accesscontrol.error.ApiException;
import ru.mirea.accesscontrol.repository.AccountRepository;
import ru.mirea.accesscontrol.repository.RefreshSessionRepository;
import ru.mirea.accesscontrol.security.AccountPrincipal;
import ru.mirea.accesscontrol.security.JwtService;
import ru.mirea.accesscontrol.validation.PasswordPolicy;

@Service
public class AuthService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final AccountRepository accounts;
    private final RefreshSessionRepository sessions;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService audit;
    private final long refreshDays;

    public AuthService(
            AccountRepository accounts,
            RefreshSessionRepository sessions,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditService audit,
            @Value("${app.jwt.refresh-days:14}") long refreshDays) {
        this.accounts = accounts;
        this.sessions = sessions;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.audit = audit;
        this.refreshDays = refreshDays;
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthDtos.TokenResponse login(
            AuthDtos.LoginRequest request, String userAgent, String ipAddress) {
        Account account = accounts.findByEmailIgnoreCase(request.email()).orElse(null);
        if (account == null) {
            audit.write(null, "LOGIN_FAILURE", "Unknown login: " + request.email());
            throw unauthorized("Invalid email or password");
        }
        Instant now = Instant.now();
        if (!account.isEnabled()) {
            audit.write(account, "LOGIN_FAILURE", "Disabled account");
            throw unauthorized("Account is disabled");
        }
        if (account.getLockedUntil() != null && account.getLockedUntil().isAfter(now)) {
            audit.write(account, "LOGIN_FAILURE", "Account is temporarily locked");
            throw unauthorized("Account is temporarily locked");
        }
        if (account.getLockedUntil() != null) {
            account.setLockedUntil(null);
            account.setFailedLoginAttempts(0);
        }
        if (!passwordEncoder.matches(request.password(), account.getPasswordHash())) {
            int attempts = account.getFailedLoginAttempts() + 1;
            account.setFailedLoginAttempts(attempts);
            if (attempts >= 5) {
                account.setLockedUntil(now.plus(15, ChronoUnit.MINUTES));
            }
            audit.write(account, "LOGIN_FAILURE", "Invalid password");
            throw unauthorized("Invalid email or password");
        }
        account.setFailedLoginAttempts(0);
        account.setLockedUntil(null);
        audit.write(account, "LOGIN_SUCCESS", "Successful login");
        return issueTokens(account, userAgent, ipAddress);
    }

    @Transactional
    public AuthDtos.TokenResponse refresh(
            String rawToken, String userAgent, String ipAddress) {
        RefreshSession old = sessions.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> unauthorized("Invalid refresh token"));
        Instant now = Instant.now();
        if (old.getRevokedAt() != null || !old.getExpiresAt().isAfter(now)) {
            throw unauthorized("Refresh token is expired or revoked");
        }
        Account account = old.getAccount();
        if (!account.isEnabled()) {
            throw unauthorized("Account is disabled");
        }
        old.setRevokedAt(now);
        return issueTokens(account, userAgent, ipAddress);
    }

    @Transactional
    public void logout(String rawToken) {
        RefreshSession session = sessions.findByTokenHash(hash(rawToken)).orElse(null);
        if (session == null) {
            return;
        }
        if (session.getRevokedAt() == null) {
            session.setRevokedAt(Instant.now());
        }
        audit.write(session.getAccount(), "LOGOUT", "Refresh session revoked");
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserResponse me(AccountPrincipal principal) {
        Account account = accounts.findWithRolesById(principal.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found"));
        return user(account);
    }

    @Transactional
    public void changePassword(
            AccountPrincipal principal, AuthDtos.PasswordRequest request) {
        if (!PasswordPolicy.isValid(request.newPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password does not meet policy");
        }
        Account account = accounts.findById(principal.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found"));
        if (!passwordEncoder.matches(request.currentPassword(), account.getPasswordHash())) {
            throw unauthorized("Current password is incorrect");
        }
        account.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        account.setPasswordChangeRequired(false);
        audit.write(account, "PASSWORD_CHANGED", "Password changed");
    }

    private AuthDtos.TokenResponse issueTokens(
            Account account, String userAgent, String ipAddress) {
        AccountPrincipal principal = AccountPrincipal.from(account);
        String accessToken = jwtService.createAccessToken(principal);
        String refreshToken = randomToken();
        RefreshSession session = new RefreshSession();
        session.setAccount(account);
        session.setTokenHash(hash(refreshToken));
        session.setExpiresAt(Instant.now().plus(refreshDays, ChronoUnit.DAYS));
        session.setUserAgent(limit(userAgent, 512));
        session.setIpAddress(limit(ipAddress, 64));
        sessions.save(session);
        return new AuthDtos.TokenResponse(
                accessToken, refreshToken, "Bearer", jwtService.accessLifetimeSeconds(),
                account.isPasswordChangeRequired(), user(account));
    }

    private AuthDtos.UserResponse user(Account account) {
        Person person = account.getPerson();
        String name = person.getLastName() + " " + person.getFirstName();
        if (person.getMiddleName() != null) {
            name += " " + person.getMiddleName();
        }
        Set<String> roles = new LinkedHashSet<>();
        for (ApiRole role : account.getRoles()) {
            roles.add(role.getName().name());
        }
        return new AuthDtos.UserResponse(
                account.getId(), account.getEmail(), name.trim(), roles, account.isPasswordChangeRequired());
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private String limit(String value, int max) {
        return value == null ? null : value.substring(0, Math.min(value.length(), max));
    }

    private ApiException unauthorized(String message) {
        return new ApiException(HttpStatus.UNAUTHORIZED, message);
    }
}
