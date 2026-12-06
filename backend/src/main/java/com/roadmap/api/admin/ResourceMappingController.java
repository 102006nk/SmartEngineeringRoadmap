package com.roadmap.api.admin;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/resources")
@org.springframework.context.annotation.Profile("roadmap")
public class ResourceMappingController {
    private final JdbcTemplate jdbcTemplate;

    public ResourceMappingController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PutMapping("/{resourceId}/mapping")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void mapResource(
            @PathVariable int resourceId,
            @Valid @RequestBody ResourceMappingRequest request) {
        requireExists("learning_resources", "resource_id", resourceId, "Resource");
        requireExists("skills", "skill_id", request.skillId(), "Skill");
        if (request.subjectId() != null) {
            requireExists("branch_semester_subjects", "subject_id",
                    request.subjectId(), "Subject");
        }
        jdbcTemplate.update("""
                UPDATE learning_resources
                SET skill_id = ?, subject_id = COALESCE(?, subject_id)
                WHERE resource_id = ?
                """, request.skillId(), request.subjectId(), resourceId);
    }

    private void requireExists(String table, String keyColumn, int id, String label) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + table + " WHERE " + keyColumn + " = ?",
                Integer.class, id);
        if (count == null || count == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, label + " not found");
        }
    }
}
