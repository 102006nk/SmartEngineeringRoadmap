package com.roadmap.controller;

import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.integration.StudentProfile;
import com.roadmap.integration.StudentProfileService;
import com.roadmap.model.StudyTask;
import com.roadmap.service.StudySchedulerService;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {
    private final StudySchedulerService studySchedulerService;
    private final ObjectProvider<StudentProfileService> studentProfileServiceProvider;

    public TaskController(StudySchedulerService studySchedulerService,
                          ObjectProvider<StudentProfileService> studentProfileServiceProvider) {
        this.studySchedulerService = studySchedulerService;
        this.studentProfileServiceProvider = studentProfileServiceProvider;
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
        StudentProfileService profileService = studentProfileServiceProvider.getIfAvailable();
        if (profileService == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Student profile integration is not configured");
        }
        StudentProfile profile = profileService.getStudentProfile();
        if (profile == null || profile.userId() <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "No authenticated student profile");
        }
        return profile.userId();
    }
}
