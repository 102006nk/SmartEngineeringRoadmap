package com.roadmap.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.roadmap.model.StudyTask;
import com.roadmap.service.StudySchedulerService;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {
    private final StudySchedulerService studySchedulerService;

    public TaskController(StudySchedulerService studySchedulerService) {
        this.studySchedulerService = studySchedulerService;
    }

    @GetMapping
    public List<StudyTask> getTasks(@RequestParam int userId) {
        return studySchedulerService.getTasksByUserId(userId);
    }

    @PutMapping("/{taskId}/status")
    public void updateStatus(@PathVariable int taskId,
                             @RequestParam int userId,
                             @RequestParam String status) {
        studySchedulerService.updateTaskStatus(taskId, userId, status);
    }

    @GetMapping("/completed/count")
    public int completedCount(@RequestParam int userId) {
        return studySchedulerService.getCompletedTasksCount(userId);
    }

    @GetMapping("/pending/count")
    public int pendingCount(@RequestParam int userId) {
        return studySchedulerService.getPendingTasksCount(userId);
    }
}
