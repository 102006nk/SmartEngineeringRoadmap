package com.smartengineering.backend.ai.dao;

import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
@Profile("!roadmap")
public class AiCacheDAO {

    private final JdbcTemplate jdbcTemplate;

    public AiCacheDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<CachedEntry> findValid(
            String featureType,
            String cacheKey,
            int userScopeId) {
        List<CachedEntry> rows = jdbcTemplate.query("""
                SELECT response_json, source_mode, model_name, created_at, expires_at
                FROM ai_generated_content
                WHERE feature_type = ?
                  AND cache_key = ?
                  AND user_scope_id = ?
                  AND expires_at > CURRENT_TIMESTAMP
                """, (rs, rowNum) -> new CachedEntry(
                rs.getString("response_json"),
                rs.getString("source_mode"),
                rs.getString("model_name"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("expires_at").toInstant()
        ), featureType, cacheKey, userScopeId);
        return rows.stream().findFirst();
    }

    public int deleteExpiredBatch(Instant cutoff, int batchSize) {
        Objects.requireNonNull(cutoff, "cutoff");
        if (batchSize <= 0) {
            throw new IllegalArgumentException("batchSize must be positive.");
        }
        return jdbcTemplate.update("""
                DELETE FROM ai_generated_content
                WHERE cache_id IN (
                    SELECT cache_id
                    FROM (
                        SELECT cache_id
                        FROM ai_generated_content
                        WHERE expires_at <= ?
                          AND expires_at <= CURRENT_TIMESTAMP
                        ORDER BY expires_at, cache_id
                        LIMIT ?
                    ) expired_cache
                )
                """, Timestamp.from(cutoff), batchSize);
    }

    public void save(
            String featureType,
            String cacheKey,
            int userScopeId,
            Integer subjectId,
            Integer skillId,
            Integer careerId,
            String sourceMode,
            String modelName,
            String responseJson,
            Duration ttl) {
        Instant expiresAt = Instant.now().plus(ttl);
        Timestamp expiresTimestamp = Timestamp.from(expiresAt);
        Timestamp nowTimestamp = Timestamp.from(Instant.now());

        int updated = jdbcTemplate.update("""
                UPDATE ai_generated_content
                SET subject_id = ?, skill_id = ?, career_id = ?,
                    source_mode = ?, model_name = ?, response_json = ?,
                    created_at = ?, expires_at = ?
                WHERE feature_type = ? AND cache_key = ? AND user_scope_id = ?
                """,
                subjectId, skillId, careerId,
                sourceMode, modelName, responseJson,
                nowTimestamp, expiresTimestamp,
                featureType, cacheKey, userScopeId
        );
        if (updated > 0) {
            return;
        }
        try {
            jdbcTemplate.update("""
                    INSERT INTO ai_generated_content
                        (user_scope_id, feature_type, cache_key, subject_id, skill_id,
                         career_id, source_mode, model_name, response_json, created_at, expires_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    userScopeId, featureType, cacheKey, subjectId, skillId,
                    careerId, sourceMode, modelName, responseJson, nowTimestamp, expiresTimestamp
            );
        } catch (DuplicateKeyException ignored) {
            jdbcTemplate.update("""
                    UPDATE ai_generated_content
                    SET subject_id = ?, skill_id = ?, career_id = ?,
                        source_mode = ?, model_name = ?, response_json = ?,
                        created_at = ?, expires_at = ?
                    WHERE feature_type = ? AND cache_key = ? AND user_scope_id = ?
                    """,
                    subjectId, skillId, careerId,
                    sourceMode, modelName, responseJson,
                    nowTimestamp, expiresTimestamp,
                    featureType, cacheKey, userScopeId
            );
        }
    }

    public static String hashKey(String rawKey) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawKey.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required for AI caching.", exception);
        }
    }

    public record CachedEntry(
            String responseJson,
            String sourceMode,
            String modelName,
            Instant createdAt,
            Instant expiresAt) {
    }
}
