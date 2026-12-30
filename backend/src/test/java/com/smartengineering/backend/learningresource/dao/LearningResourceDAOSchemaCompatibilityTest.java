package com.smartengineering.backend.learningresource.dao;

import com.smartengineering.backend.learningresource.model.ResourceCompletionStatus;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Connection;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class LearningResourceDAOSchemaCompatibilityTest {

    @Test
    void savesProgressAndLastAccessedWhenCompletionTimestampColumnIsMissing()
            throws Exception {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL(
                "jdbc:h2:mem:progresswithoutcompletedat;MODE=MySQL;DB_CLOSE_DELAY=-1"
        );

        try (Connection connection = dataSource.getConnection();
                Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE student_resource_progress (
                        progress_id INTEGER AUTO_INCREMENT PRIMARY KEY,
                        user_id INTEGER NOT NULL,
                        resource_id INTEGER NOT NULL,
                        is_bookmarked BOOLEAN DEFAULT FALSE,
                        completion_status VARCHAR(20) DEFAULT 'NOT_STARTED',
                        last_accessed TIMESTAMP,
                        CONSTRAINT uq_student_resource UNIQUE (user_id, resource_id)
                    )
                    """);
        }

        LearningResourceDAO dao = new LearningResourceDAO(
                new JdbcTemplate(dataSource)
        );
        var savedProgress = dao.saveProgress(
                7,
                11,
                false,
                ResourceCompletionStatus.COMPLETED
        );

        assertNotNull(savedProgress.lastAccessed());
        assertEquals("COMPLETED", savedProgress.completionStatus());
    }
}
