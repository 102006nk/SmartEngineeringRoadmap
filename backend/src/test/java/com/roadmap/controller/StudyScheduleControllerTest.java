package com.roadmap.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import com.roadmap.integration.StudentProfileService;
import com.roadmap.service.StudySchedulerService;

@ExtendWith(MockitoExtension.class)
class StudyScheduleControllerTest {
    @Mock
    private StudySchedulerService studySchedulerService;

    @Mock
    private ObjectProvider<StudentProfileService> studentProfileServiceProvider;

    private StudyScheduleController controller;

    @BeforeEach
    void setUp() {
        controller = new StudyScheduleController(studySchedulerService, studentProfileServiceProvider);
    }

    @Test
    void delegatesAutomaticGenerationToSchedulerService() {
        when(studySchedulerService.generateSchedule()).thenReturn(2);

        assertEquals(2, controller.generate());

        verify(studySchedulerService).generateSchedule();
    }
}
