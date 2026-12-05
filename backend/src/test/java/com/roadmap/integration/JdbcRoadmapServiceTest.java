package com.roadmap.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
                    is_active BOOLEAN NOT NULL
                )
                """);
        jdbcTemplate.execute("""
                CREATE TABLE roadmap_items (
                    roadmap_item_id INTEGER PRIMARY KEY,
                    roadmap_id INTEGER NOT NULL,
                    item_title VARCHAR(150) NOT NULL,
                    description VARCHAR(500),
                    subject_id INTEGER,
                    estimated_minutes INTEGER NOT NULL,
                    priority VARCHAR(20),
                    item_status VARCHAR(20) NOT NULL
                )
                """);
        jdbcTemplate.update("INSERT INTO roadmaps VALUES (7, 42, TRUE), (8, 99, TRUE)");
        jdbcTemplate.update("""
                INSERT INTO roadmap_items
                    (roadmap_item_id, roadmap_id, item_title, description, subject_id, estimated_minutes, priority, item_status)
                VALUES (1, 7, 'Review graph theory', 'Study graph traversal', 5, 45, 'HIGH', 'PENDING'),
                       (2, 7, 'Completed item', 'Already done', 5, 30, 'LOW', 'COMPLETED'),
                       (3, 8, 'Another learner roadmap', 'Not visible', 8, 20, 'MEDIUM', 'PENDING')
                """);
        StudentProfileService profileService = new StudentProfileService() {
            @Override
            public StudentProfile getStudentProfile() {
                return new StudentProfile(42, 1, 5, 2);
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
                "Review graph theory", "Study graph traversal", 5, 45, "HIGH")),
                roadmapService.getPendingRoadmapItems());
        assertTrue(roadmapService.getRoadmapItemsByRoadmapId(8).isEmpty());
    }
}
