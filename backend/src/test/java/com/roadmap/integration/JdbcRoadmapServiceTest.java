package com.roadmap.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import com.roadmap.api.roadmap.RoadmapItemPlanner;
import com.roadmap.model.Subject;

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
        jdbcTemplate.execute("DROP TABLE IF EXISTS skills");
        jdbcTemplate.execute("DROP TABLE IF EXISTS branch_semester_subjects");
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
        jdbcTemplate.execute("""
                CREATE TABLE skills (
                    skill_id INTEGER PRIMARY KEY,
                    skill_name VARCHAR(100),
                    skill_category VARCHAR(100),
                    description VARCHAR(500)
                )
                """);
        jdbcTemplate.execute("""
                CREATE TABLE branch_semester_subjects (
                    subject_id INTEGER PRIMARY KEY,
                    branch_id INTEGER NOT NULL,
                    semester_id INTEGER NOT NULL,
                    subject_code VARCHAR(30),
                    subject_name VARCHAR(150),
                    credits DECIMAL(3, 1),
                    description VARCHAR(500)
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
                       (3, 8, 8, 'Another learner roadmap', 'Not visible', 1, 'PENDING', NULL, NULL),
                       (4, 7, 6, 'Review databases', 'Database practice', 3, 'IN_PROGRESS', NULL, NULL)
                """);
        jdbcTemplate.update("""
                INSERT INTO skills VALUES
                    (5, 'Data Structures and Algorithms', 'Computer Science', 'Algorithm practice'),
                    (6, 'SQL', 'Database', 'Database query language')
                """);
        jdbcTemplate.update("""
                INSERT INTO branch_semester_subjects
                VALUES (9, 1, 5, 'CS501', 'Data Structures', 4.0, 'Algorithms and data structures')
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
                return List.of(new Subject(
                        9, 1, 5, "CS501", "Data Structures", BigDecimal.valueOf(4),
                        "Algorithms and data structures"));
            }
        };
        roadmapService = new JdbcRoadmapService(
                jdbcTemplate, profileService, new RoadmapItemPlanner());
    }

    @Test
    void returnsOnlyTheAuthenticatedStudentsActiveRoadmapItems() {
        assertEquals(7, roadmapService.getActiveRoadmap());
        assertEquals(List.of(
                new RoadmapItem(
                        1, 5, "Review graph theory", "Study graph traversal",
                        9, 75, "PENDING", "MEDIUM"),
                new RoadmapItem(
                        4, 6, "Review databases", "Database practice",
                        9, 180, "IN_PROGRESS", "MEDIUM")),
                roadmapService.getPendingRoadmapItems());
        assertEquals(9, jdbcTemplate.queryForObject(
                "SELECT subject_id FROM roadmap_items WHERE item_id = 4", Integer.class));
        assertEquals(180, jdbcTemplate.queryForObject(
                "SELECT estimated_minutes FROM roadmap_items WHERE item_id = 4", Integer.class));
        assertTrue(roadmapService.getRoadmapItemsByRoadmapId(8).isEmpty());
    }
}
