package com.roadmap.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.roadmap.model.StudyTask;
import com.roadmap.security.AuthenticatedUserIdProvider;
import com.roadmap.service.StudySchedulerService;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {
    private final StudySchedulerService studySchedulerService;
    private final AuthenticatedUserIdProvider userIdProvider;

    public TaskController(StudySchedulerService studySchedulerService,
                          AuthenticatedUserIdProvider userIdProvider) {
        this.studySchedulerService = studySchedulerService;
        this.userIdProvider = userIdProvider;
    }

    @GetMapping
    public List<StudyTask> getTasks() {
        return studySchedulerService.getTasksByUserId(currentUserId());
    }

    @PutMapping("/{taskId}/status")
    public void updateStatus(@PathVariable int taskId, @RequestParam String status) {
        studySchedulerService.updateTaskStatus(taskId, currentUserId(), status);
    }

    @GetMapping("/completed/count")
    public int completedCount() {
        return studySchedulerService.getCompletedTasksCount(currentUserId());
    }

    @GetMapping("/pending/count")
    public int pendingCount() {
        return studySchedulerService.getPendingTasksCount(currentUserId());
    }

    private int currentUserId() {
        return userIdProvider.getAuthenticatedUserId();
    }
}
