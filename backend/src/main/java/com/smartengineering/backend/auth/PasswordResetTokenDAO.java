package com.smartengineering.backend.auth;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
@org.springframework.context.annotation.Profile("!roadmap")
public class PasswordResetTokenDAO {

    private final JdbcTemplate jdbcTemplate;

    public PasswordResetTokenDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<ResetAccount> findAccountForUpdate(String email) {
        return jdbcTemplate.query(
                        """
                                SELECT user_id, password_hash
                                FROM users
                                WHERE email = ?
                                FOR UPDATE
                                """,
                        (resultSet, rowNumber) -> new ResetAccount(
                                resultSet.getLong("user_id"),
                                resultSet.getString("password_hash")),
                        email)
                .stream()
                .findFirst();
    }

    public int countRequestsSince(long userId, Instant since) {
        Integer count = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*)
                        FROM password_reset_tokens
                        WHERE user_id = ? AND created_at >= ?
                        """,
                Integer.class,
                userId,
                Timestamp.from(since));
        return count == null ? 0 : count;
    }

    public void invalidateUnused(long userId) {
        jdbcTemplate.update(
                """
                        UPDATE password_reset_tokens
                        SET used_at = CURRENT_TIMESTAMP
                        WHERE user_id = ? AND used_at IS NULL
                        """,
                userId);
    }

    public ResetToken insert(
            long userId,
            String codeHash,
            Instant expiresAt) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(
                    """
                            INSERT INTO password_reset_tokens
                                (user_id, code_hash, expires_at, attempts)
                            VALUES (?, ?, ?, 0)
                            """,
                    new String[]{"RESET_TOKEN_ID"});
            statement.setLong(1, userId);
            statement.setString(2, codeHash);
            statement.setTimestamp(3, Timestamp.from(expiresAt));
            return statement;
        }, keyHolder);

        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException(
                    "The database did not return a password reset token ID.");
        }
        return findByIdForUpdate(generatedId.longValue()).orElseThrow(
                () -> new IllegalStateException(
                        "The password reset token could not be loaded."));
    }

    public Optional<ResetToken> findLatestForUpdate(long userId) {
        return jdbcTemplate.query(
                        """
                                SELECT reset_token_id, code_hash, expires_at,
                                       used_at, attempts
                                FROM password_reset_tokens
                                WHERE user_id = ?
                                ORDER BY reset_token_id DESC
                                LIMIT 1
                                FOR UPDATE
                                """,
                        PasswordResetTokenDAO::mapToken,
                        userId)
                .stream()
                .findFirst();
    }

    public void incrementAttempts(long tokenId) {
        jdbcTemplate.update(
                """
                        UPDATE password_reset_tokens
                        SET attempts = attempts + 1
                        WHERE reset_token_id = ?
                        """,
                tokenId);
    }

    public void markUsed(long tokenId) {
        jdbcTemplate.update(
                """
                        UPDATE password_reset_tokens
                        SET used_at = CURRENT_TIMESTAMP
                        WHERE reset_token_id = ? AND used_at IS NULL
                        """,
                tokenId);
    }

    public boolean updatePassword(long userId, String passwordHash) {
        return jdbcTemplate.update(
                """
                        UPDATE users
                        SET password_hash = ?
                        WHERE user_id = ? AND password_hash IS NOT NULL
                        """,
                passwordHash,
                userId) == 1;
    }

    public void deleteSessions(long userId) {
        jdbcTemplate.update(
                "DELETE FROM auth_sessions WHERE user_id = ?",
                userId);
    }

    private Optional<ResetToken> findByIdForUpdate(long tokenId) {
        return jdbcTemplate.query(
                        """
                                SELECT reset_token_id, code_hash, expires_at,
                                       used_at, attempts
                                FROM password_reset_tokens
                                WHERE reset_token_id = ?
                                FOR UPDATE
                                """,
                        PasswordResetTokenDAO::mapToken,
                        tokenId)
                .stream()
                .findFirst();
    }

    private static ResetToken mapToken(
            java.sql.ResultSet resultSet,
            int rowNumber) throws java.sql.SQLException {
        Timestamp usedAt = resultSet.getTimestamp("used_at");
        return new ResetToken(
                resultSet.getLong("reset_token_id"),
                resultSet.getString("code_hash"),
                resultSet.getTimestamp("expires_at").toInstant(),
                usedAt == null ? null : usedAt.toInstant(),
                resultSet.getInt("attempts"));
    }

    public record ResetAccount(long userId, String passwordHash) {
    }

    public record ResetToken(
            long tokenId,
            String codeHash,
            Instant expiresAt,
            Instant usedAt,
            int attempts) {
    }
}
