package com.roadmap.api.reference;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reference")
@org.springframework.context.annotation.Profile("roadmap")
public class ReferenceController {
    private final JdbcTemplate jdbcTemplate;

    public ReferenceController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/branches")
    public List<ReferenceOption> branches() {
        return jdbcTemplate.query("""
                SELECT branch_id, branch_name
                FROM branches
                ORDER BY branch_name
                """, (rs, rowNum) -> new ReferenceOption(
                rs.getInt("branch_id"), rs.getString("branch_name")));
    }

    @GetMapping("/semesters")
    public List<ReferenceOption> semesters() {
        return jdbcTemplate.query("""
                SELECT semester_id, semester_number
                FROM semesters
                ORDER BY semester_number
                """, (rs, rowNum) -> new ReferenceOption(
                rs.getInt("semester_id"),
                "Semester " + rs.getInt("semester_number")));
    }

    @GetMapping("/subjects")
    public List<SubjectOption> subjects(
            @RequestParam int branchId,
            @RequestParam int semesterId) {
        return jdbcTemplate.query("""
                SELECT subject_id, branch_id, semester_id, subject_code,
                       subject_name, credits, description
                FROM branch_semester_subjects
                WHERE branch_id = ? AND semester_id = ?
                ORDER BY subject_name, subject_id
                """, (rs, rowNum) -> new SubjectOption(
                rs.getInt("subject_id"),
                rs.getInt("branch_id"),
                rs.getInt("semester_id"),
                rs.getString("subject_code"),
                rs.getString("subject_name"),
                rs.getBigDecimal("credits"),
                rs.getString("description")), branchId, semesterId);
    }

    @GetMapping("/skills")
    public List<SkillOption> skills() {
        return jdbcTemplate.query("""
                SELECT skill_id, skill_name, skill_category, description
                FROM skills
                ORDER BY skill_name, skill_id
                """, (rs, rowNum) -> new SkillOption(
                rs.getInt("skill_id"),
                rs.getString("skill_name"),
                rs.getString("skill_category"),
                rs.getString("description")));
    }

    @GetMapping("/resource-types")
    public List<String> resourceTypes() {
        return jdbcTemplate.query("""
                SELECT DISTINCT resource_type
                FROM learning_resources
                WHERE resource_type IS NOT NULL AND resource_type <> ''
                ORDER BY resource_type
                """, (rs, rowNum) -> rs.getString("resource_type"));
    }
}
