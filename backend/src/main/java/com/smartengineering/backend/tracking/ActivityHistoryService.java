package com.smartengineering.backend.tracking;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class ActivityHistoryService {
    private final ActivityHistoryDAO dao;
    private final JdbcTemplate jdbcTemplate;

    public ActivityHistoryService(ActivityHistoryDAO dao, JdbcTemplate jdbcTemplate) {
        this.dao = dao;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public boolean recordTaskCompletion(long userId, int taskId) {
        ActivityContext context = jdbcTemplate.queryForObject("""
                SELECT st.subject_id, ri.skill_id, st.estimated_minutes
                FROM study_tasks st
                LEFT JOIN roadmap_items ri ON ri.item_id = st.roadmap_item_id
                WHERE st.task_id = ? AND st.user_id = ? AND st.status = 'COMPLETED'
                """, (rs, row) -> new ActivityContext(
                        rs.getObject("skill_id", Integer.class),
                        rs.getObject("subject_id", Integer.class),
                        rs.getObject("estimated_minutes", Integer.class)),
                taskId, userId);
        return dao.insertIgnore(userId, "STUDY_TASK", taskId, context.skillId(),
                context.subjectId(), Instant.now(), context.durationMinutes(), null);
    }

    @Transactional
    public boolean recordResourceCompletion(long userId, int resourceId) {
        ActivityContext context = jdbcTemplate.queryForObject("""
                SELECT skill_id, subject_id
                FROM learning_resources
                WHERE resource_id = ?
                """, (rs, row) -> new ActivityContext(
                        rs.getObject("skill_id", Integer.class),
                        rs.getObject("subject_id", Integer.class), null),
                resourceId);
        return dao.insertIgnore(userId, "LEARNING_RESOURCE", resourceId,
                context.skillId(), context.subjectId(), Instant.now(), null, null);
    }

    @Transactional
    public boolean recordQuizCompletion(long userId, long quizId) {
        QuizContext context = jdbcTemplate.queryForObject("""
                SELECT skill_id, subject_id, score
                FROM ai_quiz_attempts
                WHERE attempt_id = ? AND user_id = ? AND status = 'SUBMITTED'
                """, (rs, row) -> new QuizContext(
                        rs.getObject("skill_id", Integer.class),
                        rs.getObject("subject_id", Integer.class),
                        rs.getObject("score", Integer.class)),
                quizId, userId);
        return dao.insertIgnore(userId, "AI_QUIZ", quizId, context.skillId(),
                context.subjectId(), Instant.now(), null, context.score());
    }

    @Transactional
    public boolean recordScheduleCompletion(long userId, long scheduleId) {
        return dao.insertIgnore(userId, "STUDY_SCHEDULE", scheduleId,
                null, null, Instant.now(), null, null);
    }

    private record ActivityContext(Integer skillId, Integer subjectId, Integer durationMinutes) {
    }

    private record QuizContext(Integer skillId, Integer subjectId, Integer score) {
    }
}
