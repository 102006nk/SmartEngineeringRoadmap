package com.roadmap.api.profile;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.security.AuthenticatedUserIdProvider;

@RestController
@RequestMapping("/api/student-skills")
@org.springframework.context.annotation.Profile("roadmap")
public class StudentSkillController {
    private final JdbcTemplate jdbcTemplate;
    private final AuthenticatedUserIdProvider userIdProvider;

    public StudentSkillController(
            JdbcTemplate jdbcTemplate,
            AuthenticatedUserIdProvider userIdProvider) {
        this.jdbcTemplate = jdbcTemplate;
        this.userIdProvider = userIdProvider;
    }

    @GetMapping
    public List<StudentSkillDto> getSkills() {
        return jdbcTemplate.query("""
                SELECT s.skill_id, s.skill_name, s.skill_category,
                       ss.proficiency, ss.learning_status
                FROM student_skills ss
                JOIN skills s ON s.skill_id = ss.skill_id
                WHERE ss.user_id = ?
                ORDER BY s.skill_name
                """, (rs, rowNum) -> new StudentSkillDto(
                rs.getInt("skill_id"),
                rs.getString("skill_name"),
                rs.getString("skill_category"),
                rs.getString("proficiency"),
                rs.getString("learning_status")),
                userIdProvider.getAuthenticatedUserId());
    }

    @PutMapping("/{skillId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void addOrUpdate(
            @PathVariable int skillId,
            @Valid @RequestBody StudentSkillRequest request) {
        int userId = userIdProvider.getAuthenticatedUserId();
        requireSkill(skillId);
        Integer exists = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM student_skills
                WHERE user_id = ? AND skill_id = ?
                """, Integer.class, userId, skillId);
        if (exists != null && exists > 0) {
            jdbcTemplate.update("""
                    UPDATE student_skills
                    SET proficiency = ?, learning_status = ?
                    WHERE user_id = ? AND skill_id = ?
                    """, request.proficiency(), request.learningStatus(), userId, skillId);
        } else {
            jdbcTemplate.update("""
                    INSERT INTO student_skills
                        (user_id, skill_id, proficiency, learning_status)
                    VALUES (?, ?, ?, ?)
                    """, userId, skillId, request.proficiency(), request.learningStatus());
        }
    }

    @DeleteMapping("/{skillId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable int skillId) {
        jdbcTemplate.update("DELETE FROM student_skills WHERE user_id = ? AND skill_id = ?",
                userIdProvider.getAuthenticatedUserId(), skillId);
    }

    private void requireSkill(int skillId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM skills WHERE skill_id = ?", Integer.class, skillId);
        if (count == null || count == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Skill not found");
        }
    }
}
