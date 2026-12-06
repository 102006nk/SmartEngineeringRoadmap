package com.roadmap.dao;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.roadmap.model.LearningResource;

@Repository
@org.springframework.context.annotation.Profile("roadmap")
public class LearningResourceDAO {
    private final JdbcTemplate jdbcTemplate;
    private volatile Boolean skillIdColumnAvailable;

    public LearningResourceDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<LearningResource> findAll() {
        return findFiltered(null, null, null, null);
    }

    public List<LearningResource> findBySubjectId(int subjectId) {
        return findFiltered(subjectId, null, null, null);
    }

    public List<LearningResource> findBySkillId(int skillId) {
        return findFiltered(null, skillId, null, null);
    }

    public List<LearningResource> findByDifficulty(String difficulty) {
        return findFiltered(null, null, difficulty, null);
    }

    public List<LearningResource> findFiltered(Integer subjectId, Integer skillId, String difficulty) {
        return findFiltered(subjectId, skillId, difficulty, null);
    }

    public List<LearningResource> findFiltered(Integer subjectId, Integer skillId,
                                               String difficulty, String searchTerm) {
        return findFiltered(subjectId, skillId, difficulty, searchTerm, null);
    }

    public List<LearningResource> findFiltered(Integer subjectId, Integer skillId,
                                               String difficulty, String searchTerm,
                                               String resourceType) {
        boolean hasSkillId = hasSkillIdColumn();
        if (skillId != null && !hasSkillId) {
            throw new ResourceSkillMappingUnavailableException();
        }

        StringBuilder sql = new StringBuilder(baseSelect(hasSkillId)).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (subjectId != null) {
            sql.append(" AND subject_id = ?");
            params.add(subjectId);
        }
        if (skillId != null) {
            sql.append(" AND skill_id = ?");
            params.add(skillId);
        }
        if (difficulty != null && !difficulty.isBlank()) {
            String normalizedDifficulty = difficulty.trim().toUpperCase(Locale.ROOT);
            if (!List.of("BEGINNER", "INTERMEDIATE", "ADVANCED").contains(normalizedDifficulty)) {
                throw new IllegalArgumentException("Invalid resource difficulty: " + difficulty);
            }
            sql.append(" AND difficulty = ?");
            params.add(normalizedDifficulty);
        }
        if (resourceType != null && !resourceType.isBlank()) {
            sql.append(" AND UPPER(resource_type) = ?");
            params.add(resourceType.trim().toUpperCase(Locale.ROOT));
        }
        if (searchTerm != null && !searchTerm.isBlank()) {
            String searchPattern = "%" + searchTerm.trim() + "%";
            sql.append(" AND (resource_title LIKE ? OR description LIKE ?)");
            params.add(searchPattern);
            params.add(searchPattern);
        }
        sql.append(" ORDER BY resource_title, resource_id");
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> mapResource(rs), params.toArray());
    }

    private String baseSelect(boolean hasSkillId) {
        String skillIdColumn = hasSkillId ? "skill_id" : "NULL AS skill_id";
        return """
                SELECT resource_id, subject_id, %s, resource_title, resource_type,
                       resource_url, description, difficulty, is_verified
                FROM learning_resources
                """.formatted(skillIdColumn);
    }

    private boolean hasSkillIdColumn() {
        Boolean available = skillIdColumnAvailable;
        if (available != null) {
            return available;
        }
        synchronized (this) {
            available = skillIdColumnAvailable;
            if (available == null) {
                available = Boolean.TRUE.equals(jdbcTemplate.execute(
                        (ConnectionCallback<Boolean>) this::databaseHasSkillIdColumn));
                skillIdColumnAvailable = available;
            }
        }
        return available;
    }

    private boolean databaseHasSkillIdColumn(Connection connection) throws SQLException {
        DatabaseMetaData metadata = connection.getMetaData();
        try (ResultSet columns = metadata.getColumns(connection.getCatalog(), null, null, null)) {
            while (columns.next()) {
                if ("learning_resources".equalsIgnoreCase(columns.getString("TABLE_NAME"))
                        && "skill_id".equalsIgnoreCase(columns.getString("COLUMN_NAME"))) {
                    return true;
                }
            }
        }
        return false;
    }

    private LearningResource mapResource(ResultSet rs) throws SQLException {
        LearningResource resource = new LearningResource();
        resource.setResourceId(rs.getInt("resource_id"));
        resource.setSubjectId(rs.getObject("subject_id", Integer.class));
        resource.setSkillId(rs.getObject("skill_id", Integer.class));
        resource.setResourceTitle(rs.getString("resource_title"));
        resource.setResourceType(rs.getString("resource_type"));
        resource.setResourceUrl(rs.getString("resource_url"));
        resource.setDescription(rs.getString("description"));
        resource.setDifficulty(rs.getString("difficulty"));
        resource.setVerified(rs.getBoolean("is_verified"));
        return resource;
    }
}
