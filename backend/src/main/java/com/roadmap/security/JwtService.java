package com.roadmap.security;

import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
@org.springframework.context.annotation.Profile("roadmap")
public class JwtService {
    private final SecretKey signingKey;
    private final long expirationMillis;

    public JwtService(
            @Value("${jwt.secret}") String encodedSecret,
            @Value("${jwt.expiration-ms:3600000}") long expirationMillis) {
        if (encodedSecret == null || encodedSecret.isBlank()) {
            throw new IllegalStateException(
                    "JWT_SECRET must be configured with a stable Base64-encoded key");
        }
        byte[] secret;
        try {
            secret = Base64.getDecoder().decode(encodedSecret);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("JWT_SECRET must be valid Base64", exception);
        }
        if (secret.length < 32) {
            throw new IllegalStateException("JWT_SECRET must decode to at least 32 bytes");
        }
        if (expirationMillis <= 0) {
            throw new IllegalStateException("JWT expiration must be positive");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret);
        this.expirationMillis = expirationMillis;
    }

    public String issueToken(int userId, String email, String role) {
        Instant issuedAt = Instant.now();
        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("role", role)
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(issuedAt.plusMillis(expirationMillis)))
                .signWith(signingKey)
                .compact();
    }

    public JwtIdentity parseToken(String token) throws JwtException {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        Number userId = claims.get("userId", Number.class);
        String role = claims.get("role", String.class);
        String email = claims.getSubject();
        if (userId == null || userId.intValue() <= 0
                || email == null || email.isBlank()
                || role == null || role.isBlank()) {
            throw new IllegalArgumentException("JWT is missing required identity claims");
        }
        return new JwtIdentity(userId.intValue(), email, role);
    }
}
