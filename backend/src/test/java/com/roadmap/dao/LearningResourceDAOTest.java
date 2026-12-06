package com.roadmap.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.model.LearningResource;
import com.roadmap.service.LearningResourceService;

class LearningResourceDAOTest {
    private JdbcTemplate jdbcTemplate;
    private LearningResourceDAO learningResourceDAO;

    @BeforeEach
    void setUp() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:resources;MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbcTemplate = new JdbcTemplate(dataSource);
        createResourceTable(true);
        jdbcTemplate.update("""
                INSERT INTO learning_resources
                    (resource_id, subject_id, skill_id, resource_title, resource_type,
                     resource_url, description, difficulty, is_verified)
                VALUES (1, 2, 7, 'Java arrays', 'VIDEO', NULL, 'Array basics', 'BEGINNER', TRUE),
                       (2, 2, 8, 'Java streams', 'COURSE', NULL, 'Stream operations', 'ADVANCED', TRUE),
                       (3, 3, 7, 'Data structures', 'BOOK', NULL, 'Array and list concepts', 'BEGINNER', FALSE)
                """);
        learningResourceDAO = new LearningResourceDAO(jdbcTemplate);
    }

    @Test
    void combinesSubjectSkillDifficultyAndSearchFilters() {
        List<LearningResource> resources =
                learningResourceDAO.findFiltered(2, 7, "beginner", "array");

        assertEquals(1, resources.size());
        assertEquals(1, resources.get(0).getResourceId());
        assertEquals(7, resources.get(0).getSkillId());
    }

    @Test
    void filtersByDifficultyAndSearchWithoutOtherFilters() {
        List<LearningResource> resources =
                learningResourceDAO.findFiltered(null, null, "ADVANCED", "Java");

        assertEquals(1, resources.size());
        assertEquals(2, resources.get(0).getResourceId());
    }

    @Test
    void filtersByDatabaseResourceTypeAndRejectsInventedTypes() {
        LearningResourceService service = new LearningResourceService(learningResourceDAO);

        assertEquals(3, service.filterResources(null, null, null, null, "book")
                .get(0).getResourceId());
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.filterResources(null, null, null, null, "PRACTICE"));
        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void reportsWhenSkillFilteringCannotBeSupportedByTheSchema() {
        createResourceTable(false);
        jdbcTemplate.update("""
                INSERT INTO learning_resources
                    (resource_id, subject_id, resource_title, resource_type, difficulty)
                VALUES (4, 2, 'Java arrays', 'VIDEO', 'BEGINNER')
                """);
        learningResourceDAO = new LearningResourceDAO(jdbcTemplate);

        assertNull(learningResourceDAO.findBySubjectId(2).get(0).getSkillId());
        assertThrows(ResourceSkillMappingUnavailableException.class,
                () -> learningResourceDAO.findBySkillId(7));
    }

    private void createResourceTable(boolean includeSkillId) {
        jdbcTemplate.execute("DROP TABLE IF EXISTS learning_resources");
        String skillColumn = includeSkillId ? "skill_id INTEGER, " : "";
        jdbcTemplate.execute("""
                CREATE TABLE learning_resources (
                    resource_id INTEGER PRIMARY KEY,
                    subject_id INTEGER,
                    %s
                    resource_title VARCHAR(200) NOT NULL,
                    resource_type VARCHAR(30) NOT NULL,
                    resource_url VARCHAR(500),
                    description CLOB,
                    difficulty VARCHAR(30),
                    is_verified BOOLEAN
                )
                """.formatted(skillColumn));
    }
}
