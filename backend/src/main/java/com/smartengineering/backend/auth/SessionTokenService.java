package com.smartengineering.backend.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.stereotype.Service;

@Service
public class SessionTokenService {

    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(30);

    private final SecureRandom secureRandom = new SecureRandom();
    private final ConcurrentMap<String, Session> sessions =
            new ConcurrentHashMap<>();

    public IssuedToken issue(AuthenticatedUser user) {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String token = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
        Instant expiresAt = Instant.now().plus(TOKEN_LIFETIME);

        sessions.entrySet().removeIf(
                entry -> !entry.getValue().expiresAt().isAfter(Instant.now())
        );
        sessions.put(digest(token), new Session(user, expiresAt));
        return new IssuedToken(token, expiresAt);
    }

    public Optional<AuthenticatedUser> findUser(String token) {
        if (token == null || token.isBlank() || token.length() > 512) {
            return Optional.empty();
        }

        String key = digest(token);
        Session session = sessions.get(key);
        if (session == null) {
            return Optional.empty();
        }
        if (!session.expiresAt().isAfter(Instant.now())) {
            sessions.remove(key, session);
            return Optional.empty();
        }
        return Optional.of(session.user());
    }

    public boolean revoke(String token) {
        if (token == null || token.isBlank() || token.length() > 512) {
            return false;
        }
        return sessions.remove(digest(token)) != null;
    }

    private String digest(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is required for session token storage.",
                    exception
            );
        }
    }

    public record IssuedToken(String value, Instant expiresAt) {
    }

    private record Session(AuthenticatedUser user, Instant expiresAt) {
    }
}
