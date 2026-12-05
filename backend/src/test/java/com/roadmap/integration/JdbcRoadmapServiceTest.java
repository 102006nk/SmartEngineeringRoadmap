package com.roadmap.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class JdbcRoadmapServiceTest {
    private JdbcTemplate jdbcTemplate;
    private RoadmapService roadmapService;

    @BeforeEach
    void setUp() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:roadmap-service;MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("DROP TABLE IF EXISTS roadmap_items");
        jdbcTemplate.execute("DROP TABLE IF EXISTS roadmaps");
        jdbcTemplate.execute("""
                CREATE TABLE roadmaps (
                    roadmap_id INTEGER PRIMARY KEY,
                    user_id INTEGER NOT NULL,
                    roadmap_title VARCHAR(150) NOT NULL,
                    status VARCHAR(20) NOT NULL
                )
                """);
        jdbcTemplate.execute("""
                CREATE TABLE roadmap_items (
                    item_id INTEGER PRIMARY KEY,
                    roadmap_id INTEGER NOT NULL,
                    skill_id INTEGER,
                    item_title VARCHAR(150) NOT NULL,
                    item_description VARCHAR(500),
                    sequence_order INTEGER NOT NULL,
                    status VARCHAR(20) NOT NULL,
                    subject_id INTEGER,
                    estimated_minutes INTEGER
                )
                """);
        jdbcTemplate.update("""
                INSERT INTO roadmaps VALUES
                    (7, 42, 'Student 42 Roadmap', 'ACTIVE'),
                    (8, 99, 'Another Student Roadmap', 'ACTIVE')
                """);
        jdbcTemplate.update("""
                INSERT INTO roadmap_items
                    (item_id, roadmap_id, skill_id, item_title, item_description, sequence_order,
                     status, subject_id, estimated_minutes)
                VALUES (1, 7, 5, 'Review graph theory', 'Study graph traversal', 1, 'PENDING', 9, 75),
                       (2, 7, 6, 'Completed item', 'Already done', 2, 'COMPLETED', NULL, NULL),
                       (3, 8, 8, 'Another learner roadmap', 'Not visible', 1, 'PENDING', NULL, NULL)
                """);
        StudentProfileService profileService = new StudentProfileService() {
            @Override
            public StudentProfile getStudentProfile() {
                return new StudentProfile(42, 1, 5, BigDecimal.valueOf(2));
            }

            @Override
            public java.math.BigDecimal getDailyStudyHours() {
                return java.math.BigDecimal.valueOf(2);
            }

            @Override
            public List<com.roadmap.model.Subject> getStudentSubjects() {
                return List.of();
            }
        };
        roadmapService = new JdbcRoadmapService(jdbcTemplate, profileService);
    }

    @Test
    void returnsOnlyTheAuthenticatedStudentsActiveRoadmapItems() {
        assertEquals(7, roadmapService.getActiveRoadmap());
        assertEquals(List.of(new RoadmapItem(
                "Review graph theory", "Study graph traversal", 9, 75, "MEDIUM")),
                roadmapService.getPendingRoadmapItems());
        assertTrue(roadmapService.getRoadmapItemsByRoadmapId(8).isEmpty());
    }
}
