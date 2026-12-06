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

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
@org.springframework.context.annotation.Profile("!roadmap")
public class SessionTokenService {

    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(30);
    private static final String FIND_USER = """
            SELECT u.user_id, u.name, u.email, u.role
            FROM auth_sessions s
            INNER JOIN users u ON u.user_id = s.user_id
            WHERE s.token_hash = ? AND s.expires_at > CURRENT_TIMESTAMP
            """;

    private final SecureRandom secureRandom = new SecureRandom();
    private final JdbcTemplate jdbcTemplate;

    public SessionTokenService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public IssuedToken issue(AuthenticatedUser user) {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String token = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
        Instant expiresAt = Instant.now().plus(TOKEN_LIFETIME);
        String tokenHash = digest(token);

        jdbcTemplate.update(
                "DELETE FROM auth_sessions WHERE expires_at <= CURRENT_TIMESTAMP"
        );
        jdbcTemplate.update(
                """
                        INSERT INTO auth_sessions
                            (token_hash, user_id, expires_at)
                        VALUES (?, ?, ?)
                        """,
                tokenHash,
                user.userId(),
                java.sql.Timestamp.from(expiresAt)
        );
        return new IssuedToken(token, expiresAt);
    }

    public Optional<AuthenticatedUser> findUser(String token) {
        if (token == null || token.isBlank() || token.length() > 512) {
            return Optional.empty();
        }

        String key = digest(token);
        var users = jdbcTemplate.query(
                FIND_USER,
                (resultSet, rowNumber) -> new AuthenticatedUser(
                        resultSet.getLong("user_id"),
                        resultSet.getString("name"),
                        resultSet.getString("email"),
                        resultSet.getString("role")
                ),
                key
        );
        if (users.isEmpty()) {
            jdbcTemplate.update(
                    "DELETE FROM auth_sessions WHERE token_hash = ?",
                    key
            );
            return Optional.empty();
        }
        return Optional.of(users.get(0));
    }

    public boolean revoke(String token) {
        if (token == null || token.isBlank() || token.length() > 512) {
            return false;
        }
        return jdbcTemplate.update(
                "DELETE FROM auth_sessions WHERE token_hash = ?",
                digest(token)
        ) > 0;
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
}
