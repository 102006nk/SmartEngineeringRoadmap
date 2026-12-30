package com.smartengineering.backend.learningresource.dao;

import com.smartengineering.backend.learningresource.model.LearningResourceResponse;
import com.smartengineering.backend.learningresource.model.ResourceCompletionStatus;
import com.smartengineering.backend.learningresource.model.ResourceProgressResponse;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.stereotype.Repository;

import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.List;
import java.util.logging.Logger;

@Repository
@org.springframework.context.annotation.Profile("!roadmap")
public class LearningResourceDAO {

    private static final String FIND_RESOURCES_FOR_USER = """
            SELECT lr.resource_id, lr.resource_title, lr.resource_type,
                   lr.resource_url, lr.description, lr.difficulty,
                   lr.is_verified, s.subject_name, s.subject_code,
                   s.description AS subject_description,
                   lr.skill_id, sk.skill_name, sk.skill_category,
                   COALESCE(p.is_bookmarked, 0) AS is_bookmarked,
                   COALESCE(p.completion_status, 'NOT_STARTED')
                       AS completion_status,
                   p.last_accessed
            FROM learning_resources lr
            LEFT JOIN branch_semester_subjects s
                ON lr.subject_id = s.subject_id
            LEFT JOIN skills sk
                ON lr.skill_id = sk.skill_id
            LEFT JOIN student_resource_progress p
                ON lr.resource_id = p.resource_id
                AND p.user_id = ?
            ORDER BY lr.resource_title
            """;

    private static final String UPSERT_PROGRESS = """
            INSERT INTO student_resource_progress
                (user_id, resource_id, is_bookmarked,
                 completion_status, last_accessed, completed_at)
            VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP,
                   CASE WHEN ? = 'COMPLETED' THEN CURRENT_TIMESTAMP ELSE NULL END)
            ON DUPLICATE KEY UPDATE
                is_bookmarked = VALUES(is_bookmarked),
                completion_status = VALUES(completion_status),
                last_accessed = CURRENT_TIMESTAMP,
                completed_at = CASE
                    WHEN VALUES(completion_status) = 'COMPLETED'
                         AND completed_at IS NULL
                        THEN CURRENT_TIMESTAMP
                    ELSE completed_at END
            """;

    private static final String UPSERT_PROGRESS_WITHOUT_COMPLETED_AT = """
            INSERT INTO student_resource_progress
                (user_id, resource_id, is_bookmarked,
                 completion_status, last_accessed)
            VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
            ON DUPLICATE KEY UPDATE
                is_bookmarked = VALUES(is_bookmarked),
                completion_status = VALUES(completion_status),
                last_accessed = CURRENT_TIMESTAMP
            """;

    private static final String FIND_PROGRESS = """
            SELECT is_bookmarked, completion_status, last_accessed
            FROM student_resource_progress
            WHERE user_id = ? AND resource_id = ?
            """;

    private static final Logger LOGGER =
            Logger.getLogger(LearningResourceDAO.class.getName());

    private final JdbcTemplate jdbcTemplate;

    public LearningResourceDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<LearningResourceResponse> findAllForUser(long userId) {
        return jdbcTemplate.query(
                FIND_RESOURCES_FOR_USER,
                (resultSet, rowNumber) -> {
                    boolean verifiedValue = resultSet.getBoolean("is_verified");
                    Boolean verified = resultSet.wasNull()
                            ? null
                            : verifiedValue;

                    return new LearningResourceResponse(
                            resultSet.getInt("resource_id"),
                            resultSet.getString("resource_title"),
                            resultSet.getString("resource_type"),
                            resultSet.getString("resource_url"),
                            resultSet.getString("description"),
                            resultSet.getString("difficulty"),
                            verified,
                            resultSet.getString("subject_name"),
                            resultSet.getString("subject_code"),
                            resultSet.getString("subject_description"),
                            resultSet.getObject("skill_id", Integer.class),
                            resultSet.getString("skill_name"),
                            resultSet.getString("skill_category"),
                            null,
                            resultSet.getBoolean("is_bookmarked"),
                            resultSet.getString("completion_status"),
                            resultSet.getString("last_accessed")
                    );
                },
                userId
        );
    }

    public boolean userExists(long userId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE user_id = ?",
                Integer.class,
                userId
        );
        return count != null && count > 0;
    }

    public boolean resourceExists(int resourceId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM learning_resources WHERE resource_id = ?",
                Integer.class,
                resourceId
        );
        return count != null && count > 0;
    }

    public Integer findSkillId(int resourceId) {
        List<Integer> ids = jdbcTemplate.query("""
                SELECT skill_id FROM learning_resources WHERE resource_id = ?
                """, (rs, row) -> rs.getObject("skill_id", Integer.class), resourceId);
        return ids.isEmpty() ? null : ids.get(0);
    }

    public Integer findSubjectId(int resourceId) {
        List<Integer> ids = jdbcTemplate.query("""
                SELECT subject_id FROM learning_resources WHERE resource_id = ?
                """, (rs, row) -> rs.getObject("subject_id", Integer.class), resourceId);
        return ids.isEmpty() ? null : ids.get(0);
    }

    public ResourceProgressResponse saveProgress(
            long userId,
            int resourceId,
            boolean isBookmarked,
            ResourceCompletionStatus completionStatus) {

        if (hasCompletedAtColumn()) {
            jdbcTemplate.update(
                    UPSERT_PROGRESS,
                    userId,
                    resourceId,
                    isBookmarked,
                    completionStatus.name(),
                    completionStatus.name()
            );
        } else {
            LOGGER.warning(
                    "student_resource_progress.completed_at is missing; "
                            + "saving resource progress without a completion timestamp."
            );
            jdbcTemplate.update(
                    UPSERT_PROGRESS_WITHOUT_COMPLETED_AT,
                    userId,
                    resourceId,
                    isBookmarked,
                    completionStatus.name()
            );
        }

        return jdbcTemplate.queryForObject(
                FIND_PROGRESS,
                (resultSet, rowNumber) -> new ResourceProgressResponse(
                        resultSet.getBoolean("is_bookmarked"),
                        resultSet.getString("completion_status"),
                        resultSet.getString("last_accessed")
                ),
                userId,
                resourceId
        );
    }

    private boolean hasCompletedAtColumn() {
        Boolean columnExists = jdbcTemplate.execute(
                (ConnectionCallback<Boolean>) connection -> {
                    DatabaseMetaData metadata = connection.getMetaData();
                    try (ResultSet columns = metadata.getColumns(
                            connection.getCatalog(),
                            null,
                            null,
                            null
                    )) {
                        while (columns.next()) {
                            if ("student_resource_progress".equalsIgnoreCase(
                                        columns.getString("TABLE_NAME"))
                                    && "completed_at".equalsIgnoreCase(
                                        columns.getString("COLUMN_NAME"))) {
                                return true;
                            }
                        }
                    }
                    return false;
                }
        );
        return Boolean.TRUE.equals(columnExists);
    }
}
