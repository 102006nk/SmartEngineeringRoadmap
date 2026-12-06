package com.roadmap.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import com.roadmap.model.StudentResourceProgress;

class StudentResourceProgressDAOTest {
    private JdbcTemplate jdbcTemplate;
    private StudentResourceProgressDAO progressDAO;

    @BeforeEach
    void setUp() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:progress;MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("DROP TABLE IF EXISTS student_resource_progress");
        jdbcTemplate.execute("""
                CREATE TABLE student_resource_progress (
                    progress_id INTEGER AUTO_INCREMENT PRIMARY KEY,
                    user_id INTEGER NOT NULL,
                    resource_id INTEGER NOT NULL,
                    is_bookmarked BOOLEAN,
                    completion_status VARCHAR(20),
                    last_accessed TIMESTAMP,
                    CONSTRAINT uq_student_resource UNIQUE (user_id, resource_id)
                )
                """);
        progressDAO = new StudentResourceProgressDAO(jdbcTemplate);
    }

    @Test
    void bookmarkAndStatusUpsertsPreserveTheOtherProgressField() {
        progressDAO.upsert(12, 4, true, null);
        progressDAO.upsert(12, 4, null, "COMPLETED");

        StudentResourceProgress progress = progressDAO.findByUserId(12).get(0);
        assertTrue(progress.isBookmarked());
        assertEquals("COMPLETED", progress.getCompletionStatus());
        assertEquals(1, progressDAO.countCompletedByUserId(12));

        progressDAO.upsert(12, 4, false, null);
        assertEquals(false, progressDAO.findBookmarkedByUserId(12).size() > 0);
    }
}
