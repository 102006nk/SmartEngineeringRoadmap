package com.roadmap.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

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
    }

    @Test
    void generatesAndRetrievesTasksForTestStudent42() {
        assertEquals(1, studySchedulerService.generateSchedule());

        List<StudyTask> tasks = studySchedulerService.getTasksByUserId(42);
        assertEquals(1, tasks.size());
        assertEquals("Review graph algorithms", tasks.get(0).getTaskTitle());
        assertEquals(42, tasks.get(0).getUserId());
        assertEquals(7, tasks.get(0).getRoadmapId());
        assertFalse(tasks.get(0).getStartTime() == null);
        assertFalse(tasks.get(0).getEndTime() == null);
    }

    @org.springframework.boot.test.context.TestConfiguration(proxyBeanMethods = false)
    static class TestIdentityConfiguration {
        @Bean
        AuthenticatedStudentIdProvider authenticatedStudentIdProvider() {
            return new TestAuthenticatedStudentIdProvider();
        }
    }
}
