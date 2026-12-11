package com.ridenow.api.security;

import java.time.Instant;
import java.util.Date;
import java.util.Set;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtTokenService {
    private static final String ISSUER = "ridenow-api";

    private final SecretKey signingKey;
    private final long expirationSeconds;

    public JwtTokenService(
        @Value("${ridenow.jwt.secret}") String secretBase64,
        @Value("${ridenow.jwt.expiration}") long expirationSeconds
    ) {
        if (secretBase64 == null || secretBase64.isBlank()) {
            throw new IllegalStateException("JWT_SECRET_BASE64 must be configured before starting the API.");
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secretBase64);
        } catch (RuntimeException exception) {
            throw new IllegalStateException("JWT_SECRET_BASE64 must be a valid base64-encoded secret.", exception);
        }
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET_BASE64 must decode to at least 32 bytes.");
        }
        if (expirationSeconds < 60 || expirationSeconds > 86_400) {
            throw new IllegalStateException("JWT expiration must be between 60 and 86400 seconds.");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationSeconds = expirationSeconds;
    }

    public IssuedToken issue(Long userId, String email, Set<String> roles) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusSeconds(expirationSeconds);
        String tokenId = UUID.randomUUID().toString();
        String token = Jwts.builder()
            .issuer(ISSUER)
            .subject(String.valueOf(userId))
            .id(tokenId)
            .claim("email", email)
            .claim("roles", roles)
            .issuedAt(Date.from(issuedAt))
            .expiration(Date.from(expiresAt))
            .signWith(signingKey, Jwts.SIG.HS256)
            .compact();
        return new IssuedToken(token, tokenId, expiresAt);
    }

    public Claims parse(String token) {
        return Jwts.parser()
            .verifyWith(signingKey)
            .requireIssuer(ISSUER)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    public long getExpirationSeconds() {
        return expirationSeconds;
    }

    public record IssuedToken(String value, String tokenId, Instant expiresAt) {
    }
}
