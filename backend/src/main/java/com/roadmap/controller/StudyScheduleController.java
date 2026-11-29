package com.roadmap.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.roadmap.integration.RoadmapItem;
import com.roadmap.model.StudyTask;
import com.roadmap.service.StudySchedulerService;

@RestController
@RequestMapping("/api/study-schedule")
public class StudyScheduleController {
    private final StudySchedulerService studySchedulerService;

    public StudyScheduleController(StudySchedulerService studySchedulerService) {
        this.studySchedulerService = studySchedulerService;
    }

    @PostMapping("/generate")
    public int generate(@RequestBody GenerateScheduleRequest request) {
        return studySchedulerService.generateSchedule(
                request.userId(),
                request.roadmapId(),
                request.branchId(),
                request.semesterId(),
                request.dailyStudyHours(),
                request.pendingItems());
    }

    @GetMapping("/today")
    public List<StudyTask> today(@RequestParam int userId) {
        return studySchedulerService.getTodayTasks(userId);
    }

    @GetMapping("/upcoming")
    public List<StudyTask> upcoming(@RequestParam int userId) {
        return studySchedulerService.getUpcomingTasks(userId);
    }

    public record GenerateScheduleRequest(
            int userId,
            Integer roadmapId,
            int branchId,
            int semesterId,
            int dailyStudyHours,
            List<RoadmapItem> pendingItems) {}
}
