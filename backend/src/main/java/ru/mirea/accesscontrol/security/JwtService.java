package ru.mirea.accesscontrol.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    private final SecretKey key;
    private final String issuer;
    private final Duration accessLifetime;

    public JwtService(
            @Value("${app.jwt.secret-base64}") String secretBase64,
            @Value("${app.jwt.issuer:access-control}") String issuer,
            @Value("${app.jwt.access-minutes:15}") long accessMinutes) {
        if (secretBase64 == null || secretBase64.isBlank()) {
            throw new IllegalStateException("JWT_SECRET_BASE64 must be configured");
        }
        this.key = Keys.hmacShaKeyFor(java.util.Base64.getDecoder().decode(secretBase64));
        this.issuer = issuer;
        this.accessLifetime = Duration.ofMinutes(accessMinutes);
    }

    public String createAccessToken(AccountPrincipal principal) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(issuer)
                .subject(principal.id().toString())
                .claim("email", principal.username())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessLifetime)))
                .signWith(key)
                .compact();
    }

    public UUID parseAccountId(String token) {
        Claims claims = Jwts.parser().verifyWith(key).requireIssuer(issuer)
                .build().parseSignedClaims(token).getPayload();
        return UUID.fromString(claims.getSubject());
    }

    public long accessLifetimeSeconds() {
        return accessLifetime.toSeconds();
    }
}
