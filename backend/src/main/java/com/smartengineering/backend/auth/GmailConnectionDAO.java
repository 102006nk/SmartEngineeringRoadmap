package com.smartengineering.backend.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
@org.springframework.context.annotation.Profile("!roadmap")
public class GmailConnectionDAO {
    private final JdbcTemplate jdbcTemplate;

    public GmailConnectionDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<Connection> findByUserId(long userId) {
        List<Connection> connections = jdbcTemplate.query(
                """
                        SELECT google_sub, email, encrypted_access_token,
                               encrypted_refresh_token, expires_at
                        FROM gmail_connections
                        WHERE user_id = ?
                        """,
                (resultSet, rowNumber) -> new Connection(
                        resultSet.getString("google_sub"),
                        resultSet.getString("email"),
                        resultSet.getString("encrypted_access_token"),
                        resultSet.getString("encrypted_refresh_token"),
                        resultSet.getTimestamp("expires_at").toInstant()),
                userId);
        return connections.stream().findFirst();
    }

    public Optional<Long> findUserIdByGoogleSubject(String subject) {
        List<Long> userIds = jdbcTemplate.query(
                "SELECT user_id FROM gmail_connections WHERE google_sub = ?",
                (resultSet, rowNumber) -> resultSet.getLong("user_id"),
                subject);
        return userIds.stream().findFirst();
    }

    public void insert(
            long userId,
            String subject,
            String email,
            String encryptedAccessToken,
            String encryptedRefreshToken,
            Instant expiresAt) {
        jdbcTemplate.update(
                """
                        INSERT INTO gmail_connections
                            (user_id, google_sub, email, encrypted_access_token,
                             encrypted_refresh_token, expires_at)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """,
                userId,
                subject,
                email,
                encryptedAccessToken,
                encryptedRefreshToken,
                Timestamp.from(expiresAt));
    }

    public void update(
            long userId,
            String subject,
            String email,
            String encryptedAccessToken,
            String encryptedRefreshToken,
            Instant expiresAt) {
        jdbcTemplate.update(
                """
                        UPDATE gmail_connections
                        SET google_sub = ?, email = ?, encrypted_access_token = ?,
                            encrypted_refresh_token = ?, expires_at = ?
                        WHERE user_id = ?
                        """,
                subject,
                email,
                encryptedAccessToken,
                encryptedRefreshToken,
                Timestamp.from(expiresAt),
                userId);
    }

    public void updateRefreshedTokens(
            long userId,
            String encryptedAccessToken,
            String encryptedRefreshToken,
            Instant expiresAt) {
        jdbcTemplate.update(
                """
                        UPDATE gmail_connections
                        SET encrypted_access_token = ?,
                            encrypted_refresh_token = ?, expires_at = ?
                        WHERE user_id = ?
                        """,
                encryptedAccessToken,
                encryptedRefreshToken,
                Timestamp.from(expiresAt),
                userId);
    }

    public void delete(long userId) {
        jdbcTemplate.update(
                "DELETE FROM gmail_connections WHERE user_id = ?",
                userId);
    }

    public record Connection(
            String subject,
            String email,
            String encryptedAccessToken,
            String encryptedRefreshToken,
            Instant expiresAt) {
    }
}
