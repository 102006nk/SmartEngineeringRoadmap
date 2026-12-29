package com.smartengineering.backend.ai.dao;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
@Profile("!roadmap")
public class AiConversationDAO {

    private final JdbcTemplate jdbcTemplate;

    public AiConversationDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long createConversation(
            long userId,
            String title,
            Integer subjectId,
            Integer careerId) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        Timestamp now = Timestamp.from(Instant.now());
        jdbcTemplate.update(connection -> {
            var stmt = connection.prepareStatement("""
                    INSERT INTO ai_conversations
                        (user_id, title, subject_id, career_id, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, new String[]{"conversation_id"});
            stmt.setLong(1, userId);
            stmt.setString(2, title);
            if (subjectId == null) {
                stmt.setNull(3, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(3, subjectId);
            }
            if (careerId == null) {
                stmt.setNull(4, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(4, careerId);
            }
            stmt.setTimestamp(5, now);
            stmt.setTimestamp(6, now);
            return stmt;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Database did not return conversation_id.");
        }
        return key.longValue();
    }

    public Optional<ConversationRecord> findByIdAndUser(long conversationId, long userId) {
        List<ConversationRecord> rows = jdbcTemplate.query("""
                SELECT conversation_id, user_id, title, subject_id, career_id,
                       created_at, updated_at
                FROM ai_conversations
                WHERE conversation_id = ? AND user_id = ?
                """, (rs, rowNum) -> new ConversationRecord(
                rs.getLong("conversation_id"),
                rs.getLong("user_id"),
                rs.getString("title"),
                rs.getObject("subject_id", Integer.class),
                rs.getObject("career_id", Integer.class),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant()
        ), conversationId, userId);
        return rows.stream().findFirst();
    }

    public List<ConversationRecord> findAllByUser(long userId, int limit) {
        return jdbcTemplate.query("""
                SELECT conversation_id, user_id, title, subject_id, career_id,
                       created_at, updated_at
                FROM ai_conversations
                WHERE user_id = ?
                ORDER BY updated_at DESC, conversation_id DESC
                LIMIT ?
                """, (rs, rowNum) -> new ConversationRecord(
                rs.getLong("conversation_id"),
                rs.getLong("user_id"),
                rs.getString("title"),
                rs.getObject("subject_id", Integer.class),
                rs.getObject("career_id", Integer.class),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant()
        ), userId, limit);
    }

    public boolean deleteByIdAndUser(long conversationId, long userId) {
        return jdbcTemplate.update(
                "DELETE FROM ai_conversations WHERE conversation_id = ? AND user_id = ?",
                conversationId, userId
        ) == 1;
    }

    public void addMessage(
            long conversationId,
            String role,
            String content,
            String sourceMode,
            String modelName,
            Integer promptTokens,
            Integer outputTokens) {
        Timestamp now = Timestamp.from(Instant.now());
        jdbcTemplate.update("""
                INSERT INTO ai_messages
                    (conversation_id, role, content, source_mode, model_name,
                     prompt_tokens, output_tokens, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                conversationId, role, content, sourceMode, modelName,
                promptTokens, outputTokens, now
        );
        jdbcTemplate.update(
                "UPDATE ai_conversations SET updated_at = ? WHERE conversation_id = ?",
                now, conversationId
        );
    }

    public List<MessageRecord> findMessages(long conversationId, int limit) {
        return jdbcTemplate.query("""
                SELECT m.message_id, m.conversation_id, m.role, m.content, m.source_mode,
                       m.model_name, m.created_at
                FROM (
                    SELECT message_id
                    FROM ai_messages
                    WHERE conversation_id = ?
                    ORDER BY created_at DESC, message_id DESC
                    LIMIT ?
                ) recent
                JOIN ai_messages m ON m.message_id = recent.message_id
                ORDER BY m.created_at ASC, m.message_id ASC
                """, (rs, rowNum) -> new MessageRecord(
                rs.getLong("message_id"),
                rs.getLong("conversation_id"),
                rs.getString("role"),
                rs.getString("content"),
                rs.getString("source_mode"),
                rs.getString("model_name"),
                rs.getTimestamp("created_at").toInstant()
        ), conversationId, limit);
    }

    public record ConversationRecord(
            long conversationId,
            long userId,
            String title,
            Integer subjectId,
            Integer careerId,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record MessageRecord(
            long messageId,
            long conversationId,
            String role,
            String content,
            String sourceMode,
            String modelName,
            Instant createdAt) {
    }
}
