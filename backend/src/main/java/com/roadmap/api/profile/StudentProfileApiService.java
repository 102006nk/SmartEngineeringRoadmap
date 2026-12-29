package com.roadmap.api.profile;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.security.AuthenticatedUserIdProvider;

@Service
public class StudentProfileApiService {
    private final JdbcTemplate jdbcTemplate;
    private final AuthenticatedUserIdProvider userIdProvider;

    public StudentProfileApiService(
            JdbcTemplate jdbcTemplate,
            AuthenticatedUserIdProvider userIdProvider) {
        this.jdbcTemplate = jdbcTemplate;
        this.userIdProvider = userIdProvider;
    }

    public StudentProfileDto getCurrentProfile() {
        int userId = userIdProvider.getAuthenticatedUserId();
        List<StudentProfileDto> profiles = jdbcTemplate.query("""
                SELECT profile_id, user_id, branch_id, semester_id,
                       interests, existing_skills, career_goal, daily_study_hours
                FROM student_profiles
                WHERE user_id = ?
                """, (rs, rowNum) -> new StudentProfileDto(
                rs.getInt("profile_id"),
                rs.getInt("user_id"),
                rs.getInt("branch_id"),
                rs.getInt("semester_id"),
                rs.getString("interests"),
                rs.getString("existing_skills"),
                rs.getString("career_goal"),
                rs.getBigDecimal("daily_study_hours")), userId);
        return profiles.isEmpty() ? null : profiles.get(0);
    }

    @Transactional
    public StudentProfileDto save(StudentProfileRequest request) {
        int userId = userIdProvider.getAuthenticatedUserId();
        requireReference("branches", "branch_id", request.branchId());
        requireReference("semesters", "semester_id", request.semesterId());

        Integer profileCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM student_profiles WHERE user_id = ?",
                Integer.class, userId);
        if (profileCount != null && profileCount > 0) {
            jdbcTemplate.update("""
                UPDATE student_profiles
                SET branch_id = ?, semester_id = ?, interests = ?,
                    existing_skills = ?, career_goal = ?, daily_study_hours = ?
                WHERE user_id = ?
                """,
                request.branchId(),
                request.semesterId(),
                request.interests(),
                request.existingSkills(),
                request.careerGoal(),
                request.dailyStudyHours(),
                userId);
        } else {
            jdbcTemplate.update("""
                    INSERT INTO student_profiles
                        (user_id, branch_id, semester_id, interests,
                         existing_skills, career_goal, daily_study_hours)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """,
                    userId,
                    request.branchId(),
                    request.semesterId(),
                    request.interests(),
                    request.existingSkills(),
                    request.careerGoal(),
                    request.dailyStudyHours());
        }
        matchExistingSkills(userId, request.existingSkills());
        return getCurrentProfile();
    }

    private void matchExistingSkills(int userId, String existingSkills) {
        if (existingSkills == null || existingSkills.isBlank()) {
            return;
        }
        List<String> names = java.util.Arrays.stream(existingSkills.split("[,;|\\r\\n]+"))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .toList();
        jdbcTemplate.query("""
                SELECT skill_id, skill_name FROM skills
                """, (rs, row) -> new SkillName(
                        rs.getInt("skill_id"), rs.getString("skill_name")))
                .stream()
                .filter(skill -> names.stream().anyMatch(name ->
                        name.equalsIgnoreCase(skill.name().trim())))
                .forEach(skill -> jdbcTemplate.update("""
                        INSERT IGNORE INTO student_skills
                            (user_id, skill_id, proficiency, learning_status)
                        VALUES (?, ?, 'BEGINNER', 'NOT_STARTED')
                        """, userId, skill.id()));
    }

    private record SkillName(int id, String name) {
    }

    private void requireReference(String table, String keyColumn, int id) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + table + " WHERE " + keyColumn + " = ?",
                Integer.class, id);
        if (count == null || count != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The selected " + (table.equals("branches") ? "branch" : "semester")
                            + " does not exist");
        }
    }
}
