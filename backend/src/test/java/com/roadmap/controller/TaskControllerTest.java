package com.roadmap.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.roadmap.security.AuthenticatedUserIdProvider;
import com.roadmap.service.StudySchedulerService;

@ExtendWith(MockitoExtension.class)
class TaskControllerTest {
    @Mock
    private StudySchedulerService studySchedulerService;

    @Mock
    private AuthenticatedUserIdProvider userIdProvider;

    private TaskController taskController;

    @BeforeEach
    void setUp() {
        taskController = new TaskController(studySchedulerService, userIdProvider);
        when(userIdProvider.getAuthenticatedUserId()).thenReturn(12);
    }

    @Test
    void updatesTaskForTheCurrentStudentInsteadOfAcceptingAClientUserId() {
        taskController.updateStatus(45, "completed");

        verify(studySchedulerService).updateTaskStatus(45, 12, "completed");
    }
}
