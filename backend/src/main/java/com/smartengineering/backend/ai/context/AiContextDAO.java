package com.smartengineering.backend.ai.context;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
@Profile("!roadmap")
public class AiContextDAO {

    private final JdbcTemplate jdbcTemplate;

    public AiContextDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<StudentProfileContext> findStudentProfile(long userId) {
        List<StudentProfileContext> rows = jdbcTemplate.query("""
                SELECT sp.branch_id, b.branch_name, b.branch_code,
                       sp.semester_id, s.semester_number,
                       sp.interests, sp.existing_skills,
                       sp.career_goal, sp.daily_study_hours
                FROM student_profiles sp
                JOIN branches b ON b.branch_id = sp.branch_id
                JOIN semesters s ON s.semester_id = sp.semester_id
                WHERE sp.user_id = ?
                """, (rs, rowNum) -> new StudentProfileContext(
                rs.getInt("branch_id"),
                rs.getString("branch_name"),
                rs.getString("branch_code"),
                rs.getInt("semester_id"),
                rs.getInt("semester_number"),
                rs.getString("interests"),
                rs.getString("existing_skills"),
                rs.getString("career_goal"),
                rs.getBigDecimal("daily_study_hours")
        ), userId);
        return rows.stream().findFirst();
    }

    public Optional<SubjectContext> findSubject(int subjectId) {
        List<SubjectContext> rows = jdbcTemplate.query("""
                SELECT bss.subject_id, bss.subject_code, bss.subject_name,
                       bss.credits, bss.description,
                       b.branch_name, s.semester_number
                FROM branch_semester_subjects bss
                JOIN branches b ON b.branch_id = bss.branch_id
                JOIN semesters s ON s.semester_id = bss.semester_id
                WHERE bss.subject_id = ?
                """, (rs, rowNum) -> new SubjectContext(
                rs.getInt("subject_id"),
                rs.getString("subject_code"),
                rs.getString("subject_name"),
                rs.getBigDecimal("credits"),
                rs.getString("description"),
                rs.getString("branch_name"),
                rs.getInt("semester_number")
        ), subjectId);
        return rows.stream().findFirst();
    }

    public List<SubjectContext> findSubjectsForBranchSemester(int branchId, int semesterId) {
        return jdbcTemplate.query("""
                SELECT bss.subject_id, bss.subject_code, bss.subject_name,
                       bss.credits, bss.description,
                       b.branch_name, s.semester_number
                FROM branch_semester_subjects bss
                JOIN branches b ON b.branch_id = bss.branch_id
                JOIN semesters s ON s.semester_id = bss.semester_id
                WHERE bss.branch_id = ? AND bss.semester_id = ?
                ORDER BY bss.subject_name, bss.subject_id
                """, (rs, rowNum) -> new SubjectContext(
                rs.getInt("subject_id"),
                rs.getString("subject_code"),
                rs.getString("subject_name"),
                rs.getBigDecimal("credits"),
                rs.getString("description"),
                rs.getString("branch_name"),
                rs.getInt("semester_number")
        ), branchId, semesterId);
    }

    public Optional<SkillContext> findSkill(int skillId) {
        List<SkillContext> rows = jdbcTemplate.query("""
                SELECT skill_id, skill_name, skill_category, description
                FROM skills
                WHERE skill_id = ?
                """, (rs, rowNum) -> new SkillContext(
                rs.getInt("skill_id"),
                rs.getString("skill_name"),
                rs.getString("skill_category"),
                rs.getString("description")
        ), skillId);
        return rows.stream().findFirst();
    }

    public Optional<CareerContext> findCareer(int careerId) {
        List<CareerContext> rows = jdbcTemplate.query("""
                SELECT career_id, career_name, description
                FROM careers
                WHERE career_id = ?
                """, (rs, rowNum) -> new CareerContext(
                rs.getInt("career_id"),
                rs.getString("career_name"),
                rs.getString("description")
        ), careerId);
        return rows.stream().findFirst();
    }

    public Optional<CareerContext> findCareerByName(String careerName) {
        if (careerName == null || careerName.isBlank()) {
            return Optional.empty();
        }
        List<CareerContext> rows = jdbcTemplate.query("""
                SELECT career_id, career_name, description
                FROM careers
                WHERE LOWER(career_name) = LOWER(?)
                ORDER BY career_id
                LIMIT 1
                """, (rs, rowNum) -> new CareerContext(
                rs.getInt("career_id"),
                rs.getString("career_name"),
                rs.getString("description")
        ), careerName.trim());
        return rows.stream().findFirst();
    }

    public List<CareerContext> findAllCareersSummary(int limit) {
        return jdbcTemplate.query("""
                SELECT career_id, career_name, description
                FROM careers
                ORDER BY career_name, career_id
                LIMIT ?
                """, (rs, rowNum) -> new CareerContext(
                rs.getInt("career_id"),
                rs.getString("career_name"),
                rs.getString("description")
        ), limit);
    }

    public List<CareerSkillContext> findCareerSkills(int careerId) {
        return jdbcTemplate.query("""
                SELECT s.skill_id, s.skill_name, s.skill_category, s.description,
                       cs.importance, cs.recommended_level
                FROM career_skills cs
                JOIN skills s ON s.skill_id = cs.skill_id
                WHERE cs.career_id = ?
                ORDER BY CASE cs.importance
                    WHEN 'ESSENTIAL' THEN 0
                    WHEN 'IMPORTANT' THEN 1
                    ELSE 2
                END, s.skill_name, s.skill_id
                """, (rs, rowNum) -> new CareerSkillContext(
                rs.getInt("skill_id"),
                rs.getString("skill_name"),
                rs.getString("skill_category"),
                rs.getString("description"),
                rs.getString("importance"),
                rs.getString("recommended_level")
        ), careerId);
    }

    public List<StudentSkillContext> findStudentSkills(long userId) {
        return jdbcTemplate.query("""
                SELECT s.skill_id, s.skill_name, s.skill_category,
                       ss.proficiency, ss.learning_status
                FROM student_skills ss
                JOIN skills s ON s.skill_id = ss.skill_id
                WHERE ss.user_id = ?
                ORDER BY s.skill_name, s.skill_id
                """, (rs, rowNum) -> new StudentSkillContext(
                rs.getInt("skill_id"),
                rs.getString("skill_name"),
                rs.getString("skill_category"),
                rs.getString("proficiency"),
                rs.getString("learning_status")
        ), userId);
    }

    public List<ResourceContext> findResources(
            long userId,
            Integer subjectId,
            Integer skillId,
            String difficulty,
            String resourceType,
            String topicKeyword,
            int limit) {
        StringBuilder sql = new StringBuilder("""
                SELECT lr.resource_id, lr.subject_id, lr.skill_id,
                       lr.resource_title, lr.resource_type, lr.resource_url,
                       lr.description, lr.difficulty, lr.is_verified,
                       srp.is_bookmarked, srp.completion_status
                FROM learning_resources lr
                LEFT JOIN student_resource_progress srp
                  ON srp.resource_id = lr.resource_id AND srp.user_id = ?
                WHERE 1 = 1
                """);
        List<Object> params = new ArrayList<>();
        params.add(userId);
        if (subjectId != null) {
            sql.append(" AND lr.subject_id = ?");
            params.add(subjectId);
        }
        if (skillId != null) {
            sql.append(" AND lr.skill_id = ?");
            params.add(skillId);
        }
        if (difficulty != null && !difficulty.isBlank()) {
            sql.append(" AND UPPER(lr.difficulty) = UPPER(?)");
            params.add(difficulty.trim());
        }
        if (resourceType != null && !resourceType.isBlank()) {
            sql.append(" AND UPPER(lr.resource_type) = UPPER(?)");
            params.add(resourceType.trim());
        }
        if (topicKeyword != null && !topicKeyword.isBlank()) {
            sql.append(" AND (LOWER(lr.resource_title) LIKE LOWER(?) OR LOWER(COALESCE(lr.description, '')) LIKE LOWER(?))");
            String like = "%" + topicKeyword.trim() + "%";
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY lr.is_verified DESC, lr.resource_title, lr.resource_id LIMIT ?");
        params.add(limit);

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new ResourceContext(
                rs.getInt("resource_id"),
                rs.getObject("subject_id", Integer.class),
                rs.getObject("skill_id", Integer.class),
                rs.getString("resource_title"),
                rs.getString("resource_type"),
                rs.getString("resource_url"),
                rs.getString("description"),
                rs.getString("difficulty"),
                rs.getBoolean("is_verified"),
                rs.getObject("is_bookmarked", Boolean.class) != null && rs.getBoolean("is_bookmarked"),
                rs.getString("completion_status")
        ), params.toArray());
    }

    public Optional<RoadmapContext> findActiveRoadmap(long userId) {
        List<RoadmapContext> rows = jdbcTemplate.query("""
                SELECT roadmap_id, roadmap_title, career_path, description,
                       start_date, target_date, status
                FROM roadmaps
                WHERE user_id = ? AND status = 'ACTIVE'
                ORDER BY created_at DESC, roadmap_id DESC
                LIMIT 1
                """, (rs, rowNum) -> new RoadmapContext(
                rs.getInt("roadmap_id"),
                rs.getString("roadmap_title"),
                rs.getString("career_path"),
                rs.getString("description"),
                toLocalDate(rs.getDate("start_date")),
                toLocalDate(rs.getDate("target_date")),
                rs.getString("status"),
                findRoadmapItems(rs.getInt("roadmap_id"))
        ), userId);
        return rows.stream().findFirst();
    }

    public List<RoadmapItemContext> findRoadmapItems(int roadmapId) {
        return jdbcTemplate.query("""
                SELECT ri.item_id, ri.skill_id, s.skill_name,
                       ri.subject_id, bss.subject_name,
                       ri.item_title, ri.sequence_order, ri.status,
                       ri.target_date, ri.estimated_minutes
                FROM roadmap_items ri
                LEFT JOIN skills s ON s.skill_id = ri.skill_id
                LEFT JOIN branch_semester_subjects bss ON bss.subject_id = ri.subject_id
                WHERE ri.roadmap_id = ?
                ORDER BY ri.sequence_order, ri.item_id
                """, (rs, rowNum) -> new RoadmapItemContext(
                rs.getInt("item_id"),
                rs.getObject("skill_id", Integer.class),
                rs.getString("skill_name"),
                rs.getObject("subject_id", Integer.class),
                rs.getString("subject_name"),
                rs.getString("item_title"),
                rs.getInt("sequence_order"),
                rs.getString("status"),
                toLocalDate(rs.getDate("target_date")),
                rs.getObject("estimated_minutes", Integer.class)
        ), roadmapId);
    }

    public List<TaskContext> findStudyTasks(long userId, int limit) {
        return jdbcTemplate.query("""
                SELECT task_id, task_title, scheduled_date, start_time, end_time,
                       estimated_minutes, priority, status
                FROM study_tasks
                WHERE user_id = ?
                ORDER BY CASE status
                    WHEN 'IN_PROGRESS' THEN 0
                    WHEN 'PENDING' THEN 1
                    ELSE 2
                END, scheduled_date, task_id
                LIMIT ?
                """, (rs, rowNum) -> new TaskContext(
                rs.getInt("task_id"),
                rs.getString("task_title"),
                toLocalDate(rs.getDate("scheduled_date")),
                toLocalTime(rs.getTime("start_time")),
                toLocalTime(rs.getTime("end_time")),
                rs.getObject("estimated_minutes", Integer.class),
                rs.getString("priority"),
                rs.getString("status")
        ), userId, limit);
    }

    public List<ScheduleContext> findUpcomingSchedules(long userId, LocalDate fromDate, int limit) {
        return jdbcTemplate.query("""
                SELECT schedule_id, title, study_date, start_time, end_time, status
                FROM study_schedules
                WHERE user_id = ? AND study_date >= ?
                ORDER BY study_date, start_time, schedule_id
                LIMIT ?
                """, (rs, rowNum) -> new ScheduleContext(
                rs.getLong("schedule_id"),
                rs.getString("title"),
                toLocalDate(rs.getDate("study_date")),
                toLocalTime(rs.getTime("start_time")),
                toLocalTime(rs.getTime("end_time")),
                rs.getString("status")
        ), userId, Date.valueOf(fromDate), limit);
    }

    private static LocalDate toLocalDate(Date date) {
        return date == null ? null : date.toLocalDate();
    }

    private static LocalTime toLocalTime(Time time) {
        return time == null ? null : time.toLocalTime();
    }

    public record StudentProfileContext(
            int branchId,
            String branchName,
            String branchCode,
            int semesterId,
            int semesterNumber,
            String interests,
            String existingSkills,
            String careerGoal,
            BigDecimal dailyStudyHours) {
    }

    public record SubjectContext(
            int subjectId,
            String subjectCode,
            String subjectName,
            BigDecimal credits,
            String description,
            String branchName,
            int semesterNumber) {
    }

    public record SkillContext(
            int skillId,
            String skillName,
            String skillCategory,
            String description) {
    }

    public record CareerContext(
            int careerId,
            String careerName,
            String description) {
    }

    public record CareerSkillContext(
            int skillId,
            String skillName,
            String skillCategory,
            String description,
            String importance,
            String recommendedLevel) {
    }

    public record StudentSkillContext(
            int skillId,
            String skillName,
            String skillCategory,
            String proficiency,
            String learningStatus) {
    }

    public record ResourceContext(
            int resourceId,
            Integer subjectId,
            Integer skillId,
            String title,
            String type,
            String url,
            String description,
            String difficulty,
            boolean verified,
            boolean bookmarked,
            String completionStatus) {
    }

    public record RoadmapContext(
            int roadmapId,
            String title,
            String careerPath,
            String description,
            LocalDate startDate,
            LocalDate targetDate,
            String status,
            List<RoadmapItemContext> items) {
    }

    public record RoadmapItemContext(
            int itemId,
            Integer skillId,
            String skillName,
            Integer subjectId,
            String subjectName,
            String title,
            int sequenceOrder,
            String status,
            LocalDate targetDate,
            Integer estimatedMinutes) {
    }

    public record TaskContext(
            int taskId,
            String title,
            LocalDate scheduledDate,
            LocalTime startTime,
            LocalTime endTime,
            Integer estimatedMinutes,
            String priority,
            String status) {
    }

    public record ScheduleContext(
            long scheduleId,
            String title,
            LocalDate studyDate,
            LocalTime startTime,
            LocalTime endTime,
            String status) {
    }
}
