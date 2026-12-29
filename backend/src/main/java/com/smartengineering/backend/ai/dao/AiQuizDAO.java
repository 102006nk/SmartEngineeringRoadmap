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
public class AiQuizDAO {

    private final JdbcTemplate jdbcTemplate;

    public AiQuizDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long create(
            long userId,
            Integer subjectId,
            Integer skillId,
            String topic,
            String difficulty,
            int questionCount,
            String questionsJson,
            String modelName) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var stmt = connection.prepareStatement("""
                    INSERT INTO ai_quiz_attempts
                        (user_id, subject_id, skill_id, topic, difficulty,
                         question_count, questions_json, max_score, status, model_name)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'GENERATED', ?)
                    """, new String[]{"attempt_id"});
            stmt.setLong(1, userId);
            if (subjectId == null) {
                stmt.setNull(2, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(2, subjectId);
            }
            if (skillId == null) {
                stmt.setNull(3, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(3, skillId);
            }
            stmt.setString(4, topic);
            stmt.setString(5, difficulty);
            stmt.setInt(6, questionCount);
            stmt.setString(7, questionsJson);
            stmt.setInt(8, questionCount);
            stmt.setString(9, modelName);
            return stmt;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Database did not return attempt_id.");
        }
        return key.longValue();
    }

    public Optional<QuizRecord> findByIdAndUser(long attemptId, long userId) {
        List<QuizRecord> rows = jdbcTemplate.query("""
                SELECT attempt_id, user_id, subject_id, skill_id, topic, difficulty,
                       question_count, questions_json, answers_json, score, max_score,
                       status, model_name, created_at, submitted_at
                FROM ai_quiz_attempts
                WHERE attempt_id = ? AND user_id = ?
                """, (rs, rowNum) -> mapRow(rs), attemptId, userId);
        return rows.stream().findFirst();
    }

    public List<QuizRecord> findAllByUser(long userId, int limit) {
        return jdbcTemplate.query("""
                SELECT attempt_id, user_id, subject_id, skill_id, topic, difficulty,
                       question_count, questions_json, answers_json, score, max_score,
                       status, model_name, created_at, submitted_at
                FROM ai_quiz_attempts
                WHERE user_id = ?
                ORDER BY created_at DESC, attempt_id DESC
                LIMIT ?
                """, (rs, rowNum) -> mapRow(rs), userId, limit);
    }

    public boolean submitAttempt(
            long attemptId,
            long userId,
            String answersJson,
            int score) {
        int updated = jdbcTemplate.update("""
                UPDATE ai_quiz_attempts
                SET answers_json = ?, score = ?, status = 'SUBMITTED', submitted_at = ?
                WHERE attempt_id = ? AND user_id = ? AND status = 'GENERATED'
                """, answersJson, score, Timestamp.from(Instant.now()), attemptId, userId);
        return updated == 1;
    }

    private QuizRecord mapRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        Timestamp submitted = rs.getTimestamp("submitted_at");
        return new QuizRecord(
                rs.getLong("attempt_id"),
                rs.getLong("user_id"),
                rs.getObject("subject_id", Integer.class),
                rs.getObject("skill_id", Integer.class),
                rs.getString("topic"),
                rs.getString("difficulty"),
                rs.getInt("question_count"),
                rs.getString("questions_json"),
                rs.getString("answers_json"),
                rs.getObject("score", Integer.class),
                rs.getInt("max_score"),
                rs.getString("status"),
                rs.getString("model_name"),
                rs.getTimestamp("created_at").toInstant(),
                submitted == null ? null : submitted.toInstant()
        );
    }

    public record QuizRecord(
            long attemptId,
            long userId,
            Integer subjectId,
            Integer skillId,
            String topic,
            String difficulty,
            int questionCount,
            String questionsJson,
            String answersJson,
            Integer score,
            int maxScore,
            String status,
            String modelName,
            Instant createdAt,
            Instant submittedAt) {
    }
}
