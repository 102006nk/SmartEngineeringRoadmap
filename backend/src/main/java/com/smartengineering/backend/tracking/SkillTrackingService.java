package com.smartengineering.backend.tracking;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SkillTrackingService {
    private final JdbcTemplate jdbcTemplate;

    public SkillTrackingService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public void trackDirectSkill(long userId, Integer skillId) {
        if (skillId != null) {
            track(userId, skillId, """
                    SELECT COUNT(*) FROM study_activity_history
                    WHERE user_id = ? AND skill_id = ?
                    """);
        }
    }

    @Transactional
    public void trackSubjectSkills(long userId, Integer subjectId) {
        if (subjectId == null) {
            return;
        }
        jdbcTemplate.query("""
                SELECT skill_id FROM subject_skills WHERE subject_id = ?
                """, (rs, row) -> rs.getInt("skill_id"), subjectId)
                .forEach(skillId -> track(userId, skillId, """
                        SELECT COUNT(*) FROM study_activity_history
                        WHERE user_id = ? AND subject_id = ?
                        """, subjectId));
    }

    private void track(long userId, int skillId, String evidenceSql, Object... args) {
        Object[] params = new Object[args.length + 1];
        params[0] = userId;
        System.arraycopy(args, 0, params, 1, args.length);
        Integer evidence = jdbcTemplate.queryForObject(evidenceSql, Integer.class, params);
        if (evidence == null || evidence == 0) {
            return;
        }
        String target = evidence >= 5 ? "ADVANCED"
                : evidence >= 2 ? "INTERMEDIATE" : "BEGINNER";
        String status = evidence >= 2 ? "COMPLETED" : "LEARNING";
        jdbcTemplate.update("""
                INSERT INTO student_skills (user_id, skill_id, proficiency, learning_status)
                VALUES (?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    proficiency = CASE
                        WHEN CASE proficiency
                            WHEN 'BEGINNER' THEN 1
                            WHEN 'INTERMEDIATE' THEN 2
                            WHEN 'ADVANCED' THEN 3 ELSE 0 END
                             < CASE ?
                            WHEN 'BEGINNER' THEN 1
                            WHEN 'INTERMEDIATE' THEN 2
                            WHEN 'ADVANCED' THEN 3 ELSE 0 END
                        THEN ? ELSE proficiency END,
                    learning_status = CASE
                        WHEN learning_status = 'COMPLETED' THEN 'COMPLETED'
                        WHEN ? = 'COMPLETED' THEN 'COMPLETED'
                        ELSE ? END
                """, userId, skillId, target, status, target, target, status, status);
    }

    private void track(long userId, int skillId, String evidenceSql) {
        track(userId, skillId, evidenceSql, skillId);
    }
}
