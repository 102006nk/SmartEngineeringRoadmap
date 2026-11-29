package com.roadmap.dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.roadmap.model.LearningResource;

@Repository
public class LearningResourceDAO {
    private final JdbcTemplate jdbcTemplate;

    public LearningResourceDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<LearningResource> findAll() {
        return jdbcTemplate.query(baseSelect(), (rs, rowNum) -> mapResource(rs));
    }

    public List<LearningResource> findBySubjectId(int subjectId) {
        return jdbcTemplate.query(baseSelect() + " WHERE subject_id = ?", (rs, rowNum) -> mapResource(rs), subjectId);
    }

    public List<LearningResource> findBySkillId(int skillId) {
        // The live database currently does not expose skill_id on learning_resources.
        // Keep the API available without constructing invalid SQL.
        return Collections.emptyList();
    }

    public List<LearningResource> findByDifficulty(String difficulty) {
        return jdbcTemplate.query(baseSelect() + " WHERE difficulty = ?", (rs, rowNum) -> mapResource(rs), difficulty);
    }

    public List<LearningResource> findFiltered(Integer subjectId, Integer skillId, String difficulty) {
        StringBuilder sql = new StringBuilder(baseSelect()).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (subjectId != null) {
            sql.append(" AND subject_id = ?");
            params.add(subjectId);
        }
        if (skillId != null) {
            return Collections.emptyList();
        }
        if (difficulty != null && !difficulty.isBlank()) {
            sql.append(" AND difficulty = ?");
            params.add(difficulty);
        }
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> mapResource(rs), params.toArray());
    }

    private String baseSelect() {
        return """
                SELECT resource_id, subject_id, resource_title, resource_type,
                       resource_url, description, difficulty, is_verified
                FROM learning_resources
                """;
    }

    private LearningResource mapResource(ResultSet rs) throws SQLException {
        LearningResource resource = new LearningResource();
        resource.setResourceId(rs.getInt("resource_id"));
        resource.setSubjectId(rs.getObject("subject_id", Integer.class));
        resource.setResourceTitle(rs.getString("resource_title"));
        resource.setResourceType(rs.getString("resource_type"));
        resource.setResourceUrl(rs.getString("resource_url"));
        resource.setDescription(rs.getString("description"));
        resource.setDifficulty(rs.getString("difficulty"));
        resource.setVerified(rs.getBoolean("is_verified"));
        return resource;
    }
}
