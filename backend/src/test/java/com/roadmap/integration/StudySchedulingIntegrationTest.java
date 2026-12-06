package com.roadmap.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.model.StudyTask;
import com.roadmap.service.StudySchedulerService;
import com.smartengineering.backend.BackendApplication;

@SpringBootTest(classes = BackendApplication.class)
@ActiveProfiles("roadmap")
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

    @Test
    void reschedulesPendingTaskAndKeepsItsDurationAndStatus() {
        int taskId = insertTask(
                "Review roadmap", LocalDate.now(), LocalTime.of(9, 0), 45);
        LocalDate newDate = LocalDate.now().plusDays(1);

        studySchedulerService.reschedulePendingTask(
                taskId, 42, newDate, LocalTime.of(10, 0));

        StudyTask task = studySchedulerService.getTasksByUserId(42).get(0);
        assertEquals(newDate, task.getScheduledDate());
        assertEquals(LocalTime.of(10, 0), task.getStartTime());
        assertEquals(LocalTime.of(10, 45), task.getEndTime());
        assertEquals(45, task.getEstimatedMinutes());
        assertEquals("PENDING", task.getStatus());
    }

    @Test
    void rejectsReschedulingIntoAConflictingOrOverLimitDay() {
        LocalDate newDate = LocalDate.now().plusDays(1);
        insertTask("Existing one", newDate, LocalTime.of(9, 0), 45);
        int conflictingTask = insertTask(
                "Conflicting task", LocalDate.now(), LocalTime.of(9, 0), 45);

        ResponseStatusException conflict = assertThrows(ResponseStatusException.class,
                () -> studySchedulerService.reschedulePendingTask(
                        conflictingTask, 42, newDate, LocalTime.of(9, 30)));
        assertEquals(409, conflict.getStatusCode().value());

        insertTask("Existing two", newDate, LocalTime.of(10, 0), 45);
        insertTask("Existing three", newDate, LocalTime.of(11, 0), 45);
        int overLimitTask = insertTask(
                "Over limit", LocalDate.now(), LocalTime.of(9, 0), 45);
        ResponseStatusException overLimit = assertThrows(ResponseStatusException.class,
                () -> studySchedulerService.reschedulePendingTask(
                        overLimitTask, 42, newDate, LocalTime.of(12, 0)));
        assertEquals(409, overLimit.getStatusCode().value());
    }

    @Test
    void completedTasksCannotBeResetToPending() {
        int taskId = insertTask(
                "Completed task", LocalDate.now(), LocalTime.of(9, 0), 45);
        studySchedulerService.updateTaskStatus(taskId, 42, "COMPLETED");

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> studySchedulerService.updateTaskStatus(taskId, 42, "PENDING"));

        assertEquals(409, exception.getStatusCode().value());
        assertEquals("COMPLETED", studySchedulerService.getTasksByUserId(42).get(0).getStatus());
    }

    private int insertTask(String title, LocalDate scheduledDate, LocalTime startTime, int minutes) {
        jdbcTemplate.update("""
                INSERT INTO study_tasks
                    (user_id, roadmap_id, roadmap_item_id, subject_id, task_title,
                     description, scheduled_date, start_time, end_time, estimated_minutes,
                     priority, status)
                VALUES (42, 7, 1, 1, ?, ?, ?, ?, ?, ?, 'HIGH', 'PENDING')
                """, title, title, java.sql.Date.valueOf(scheduledDate),
                java.sql.Time.valueOf(startTime),
                java.sql.Time.valueOf(startTime.plusMinutes(minutes)), minutes);
        return jdbcTemplate.queryForObject(
                "SELECT MAX(task_id) FROM study_tasks WHERE user_id = 42", Integer.class);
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
