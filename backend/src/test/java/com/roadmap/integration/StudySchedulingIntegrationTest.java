package com.roadmap.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.model.StudyTask;
import com.roadmap.service.StudySchedulerService;
import com.smartengineering.backend.BackendApplication;

@SpringBootTest(classes = BackendApplication.class)
@Import(StudySchedulingIntegrationTest.TestIdentityConfiguration.class)
class StudySchedulingIntegrationTest {
    @Autowired
    private StudySchedulerService studySchedulerService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void removeGeneratedTasks() {
        jdbcTemplate.update("DELETE FROM study_tasks WHERE user_id = 42");
        jdbcTemplate.update("""
                UPDATE student_profiles
                SET branch_id = 1, semester_id = 5, daily_study_hours = 2.50
                WHERE user_id = 42
                """);
        jdbcTemplate.update("""
                UPDATE roadmap_items
                SET status = 'PENDING', subject_id = NULL, estimated_minutes = NULL
                WHERE item_id = 1
                """);
    }

    @Test
    void automaticallyMapsLegacyRoadmapItemsBeforeScheduling() {
        assertEquals(3, studySchedulerService.generateSchedule());

        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM roadmap_items WHERE item_id = 1 AND subject_id = 2",
                Integer.class));
        assertEquals(135, jdbcTemplate.queryForObject(
                "SELECT estimated_minutes FROM roadmap_items WHERE item_id = 1",
                Integer.class));
        List<StudyTask> tasks = studySchedulerService.getTasksByUserId(42);
        assertEquals(3, tasks.size());
        assertEquals(1, tasks.stream().map(StudyTask::getRoadmapItemId).distinct().count());
    }

    @Test
    void includesInProgressRoadmapItemsInScheduling() {
        jdbcTemplate.update(
                "UPDATE roadmap_items SET status = 'IN_PROGRESS' WHERE item_id = 1");

        assertEquals(3, studySchedulerService.generateSchedule());

        assertEquals(3, studySchedulerService.getTasksByUserId(42).size());
    }

    @Test
    void reportsWhenTheProfileHasNoCatalogSubjects() {
        jdbcTemplate.update("UPDATE student_profiles SET branch_id = 2 WHERE user_id = 42");

        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, studySchedulerService::generateSchedule);

        assertEquals(409, exception.getStatusCode().value());
        assertEquals("No subjects are configured for your profile branch and semester. "
                        + "Add subjects to branch_semester_subjects before scheduling.",
                exception.getReason());
        assertEquals(0, studySchedulerService.getTasksByUserId(42).size());
    }

    @Test
    void reportsNullDailyStudyHoursWithoutThrowingAnUnexpectedError() {
        jdbcTemplate.update("""
                UPDATE student_profiles SET daily_study_hours = NULL WHERE user_id = 42
                """);

        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, studySchedulerService::generateSchedule);

        assertEquals(409, exception.getStatusCode().value());
        assertEquals("Student daily study hours must be greater than 0 and no more than 24",
                exception.getReason());
        assertEquals(0, studySchedulerService.getTasksByUserId(42).size());
    }

    @org.springframework.boot.test.context.TestConfiguration(proxyBeanMethods = false)
    static class TestIdentityConfiguration {
        @Bean
        @Primary
        AuthenticatedStudentIdProvider authenticatedStudentIdProvider() {
            return new TestAuthenticatedStudentIdProvider();
        }
    }
}
