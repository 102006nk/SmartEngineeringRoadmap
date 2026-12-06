package com.roadmap.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Base64;

import org.junit.jupiter.api.Test;

import io.jsonwebtoken.JwtException;

class JwtServiceTest {
    private static final String SECRET =
            Base64.getEncoder().encodeToString(
                    "0123456789abcdef0123456789abcdef".getBytes());

    @Test
    void requiresAStableSecretWhenJwtSecretIsUnset() {
        IllegalStateException exception = assertThrows(
                IllegalStateException.class, () -> new JwtService("", 60_000));

        assertEquals(
                "JWT_SECRET must be configured with a stable Base64-encoded key",
                exception.getMessage());
    }

    @Test
    void validatesSignatureAndExtractsTheActualUserId() {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        String token = jwtService.issueToken(29, "student@example.test", "STUDENT");

        JwtIdentity identity = jwtService.parseToken(token);

        assertEquals(29, identity.userId());
        assertEquals("student@example.test", identity.email());
    }

    @Test
    void acceptsTokensAcrossInstancesUsingTheSameConfiguredSecret() {
        JwtService issuer = new JwtService(SECRET, 60_000);
        JwtService verifier = new JwtService(SECRET, 60_000);
        String token = issuer.issueToken(29, "student@example.test", "STUDENT");

        assertEquals(29, verifier.parseToken(token).userId());
    }

    @Test
    void rejectsTokensSignedWithAnotherKey() {
        JwtService issuer = new JwtService(SECRET, 60_000);
        JwtService verifier = new JwtService(
                Base64.getEncoder().encodeToString(
                        "abcdef0123456789abcdef0123456789".getBytes()),
                60_000);
        String token = issuer.issueToken(29, "student@example.test", "STUDENT");

        assertThrows(JwtException.class, () -> verifier.parseToken(token));
    }

    @Test
    void rejectsExpiredTokens() throws InterruptedException {
        JwtService jwtService = new JwtService(SECRET, 1);
        String token = jwtService.issueToken(29, "student@example.test", "STUDENT");
        Thread.sleep(10);

        assertThrows(JwtException.class, () -> jwtService.parseToken(token));
    }
}
