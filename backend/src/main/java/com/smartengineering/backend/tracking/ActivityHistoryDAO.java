package com.smartengineering.backend.tracking;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;

@Repository
public class ActivityHistoryDAO {
    private final JdbcTemplate jdbcTemplate;

    public ActivityHistoryDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean insertIgnore(
            long userId,
            String activityType,
            long sourceId,
            Integer skillId,
            Integer subjectId,
            Instant completedAt,
            Integer durationMinutes,
            Integer score) {
        return jdbcTemplate.update("""
                INSERT IGNORE INTO study_activity_history
                    (user_id, activity_type, source_id, skill_id, subject_id,
                     completed_at, duration_minutes, score)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                userId,
                activityType,
                sourceId,
                skillId,
                subjectId,
                Timestamp.from(completedAt),
                durationMinutes,
                score) == 1;
    }
}
