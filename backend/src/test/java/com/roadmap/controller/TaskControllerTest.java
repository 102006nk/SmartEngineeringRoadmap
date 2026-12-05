package com.roadmap.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import com.roadmap.integration.StudentProfile;
import com.roadmap.integration.StudentProfileService;
import com.roadmap.service.StudySchedulerService;

@ExtendWith(MockitoExtension.class)
class TaskControllerTest {
    @Mock
    private StudySchedulerService studySchedulerService;

    @Mock
    private ObjectProvider<StudentProfileService> studentProfileServiceProvider;

    @Mock
    private StudentProfileService studentProfileService;

    private TaskController taskController;

    @BeforeEach
    void setUp() {
        taskController = new TaskController(studySchedulerService, studentProfileServiceProvider);
        when(studentProfileServiceProvider.getIfAvailable()).thenReturn(studentProfileService);
        when(studentProfileService.getStudentProfile())
                .thenReturn(new StudentProfile(12, 3, 2, BigDecimal.valueOf(4)));
    }

    @Test
    void updatesTaskForTheCurrentStudentInsteadOfAcceptingAClientUserId() {
        taskController.updateStatus(45, "completed");

        verify(studySchedulerService).updateTaskStatus(45, 12, "completed");
    }
}
