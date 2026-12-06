package com.roadmap.api.dashboard;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.roadmap.security.AuthenticatedUserIdProvider;

@RestController
@RequestMapping("/api/dashboard")
@org.springframework.context.annotation.Profile("roadmap")
public class DashboardController {
    private final JdbcTemplate jdbcTemplate;
    private final AuthenticatedUserIdProvider userIdProvider;

    public DashboardController(
            JdbcTemplate jdbcTemplate,
            AuthenticatedUserIdProvider userIdProvider) {
        this.jdbcTemplate = jdbcTemplate;
        this.userIdProvider = userIdProvider;
    }

    @GetMapping
    public DashboardSummary summary() {
        int userId = userIdProvider.getAuthenticatedUserId();
        String name = jdbcTemplate.queryForObject(
                "SELECT name FROM users WHERE user_id = ?", String.class, userId);
        List<ProfileSummary> profiles = jdbcTemplate.query("""
                SELECT b.branch_name, s.semester_number, sp.daily_study_hours
                FROM student_profiles sp
                JOIN branches b ON b.branch_id = sp.branch_id
                JOIN semesters s ON s.semester_id = sp.semester_id
                WHERE sp.user_id = ?
                """, (rs, rowNum) -> new ProfileSummary(
                rs.getString("branch_name"),
                rs.getInt("semester_number"),
                rs.getBigDecimal("daily_study_hours")), userId);
        List<String> roadmaps = jdbcTemplate.query("""
                SELECT roadmap_title
                FROM roadmaps
                WHERE user_id = ? AND status = 'ACTIVE'
                ORDER BY created_at DESC, roadmap_id DESC
                LIMIT 1
                """, (rs, rowNum) -> rs.getString("roadmap_title"), userId);
        Integer activeRoadmapId = jdbcTemplate.query("""
                SELECT roadmap_id
                FROM roadmaps
                WHERE user_id = ? AND status = 'ACTIVE'
                ORDER BY created_at DESC, roadmap_id DESC
                LIMIT 1
                """, (rs, rowNum) -> rs.getInt("roadmap_id"), userId)
                .stream().findFirst().orElse(null);

        return new DashboardSummary(
                name,
                !profiles.isEmpty(),
                profiles.isEmpty() ? null : profiles.get(0).branchName(),
                profiles.isEmpty() ? null : profiles.get(0).semesterNumber(),
                profiles.isEmpty() ? null : profiles.get(0).dailyStudyHours(),
                roadmaps.isEmpty() ? null : roadmaps.get(0),
                count("SELECT COUNT(*) FROM student_skills WHERE user_id = ?", userId),
                activeRoadmapId == null ? 0 : count("""
                        SELECT COUNT(*) FROM roadmap_items
                        WHERE roadmap_id = ? AND status = 'COMPLETED'
                        """, activeRoadmapId),
                activeRoadmapId == null ? 0 : count(
                        "SELECT COUNT(*) FROM roadmap_items WHERE roadmap_id = ?", activeRoadmapId),
                count("SELECT COUNT(*) FROM study_tasks WHERE user_id = ? AND status = 'COMPLETED'", userId),
                count("SELECT COUNT(*) FROM study_tasks WHERE user_id = ? AND status = 'PENDING'", userId),
                count("""
                        SELECT COUNT(*) FROM student_resource_progress
                        WHERE user_id = ? AND completion_status = 'COMPLETED'
                        """, userId),
                count("""
                        SELECT COUNT(*) FROM student_resource_progress
                        WHERE user_id = ? AND is_bookmarked = TRUE
                        """, userId));
    }

    private int count(String sql, int id) {
        Integer result = jdbcTemplate.queryForObject(sql, Integer.class, id);
        return result == null ? 0 : result;
    }

    private record ProfileSummary(
            String branchName,
            int semesterNumber,
            java.math.BigDecimal dailyStudyHours) {
    }
}
