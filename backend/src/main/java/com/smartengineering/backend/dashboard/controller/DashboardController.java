package com.smartengineering.backend.dashboard.controller;

import com.smartengineering.backend.auth.AuthenticatedUser;
import com.smartengineering.backend.dashboard.model.DashboardSummary;
import com.smartengineering.backend.dashboard.model.ProgressSummary;
import com.smartengineering.backend.dashboard.service.DashboardService;
import com.smartengineering.backend.dashboard.service.ProgressService;
import com.smartengineering.backend.tracking.StudyStreakService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/dashboard")
@org.springframework.context.annotation.Profile("!roadmap")
public class DashboardController {

    private final DashboardService dashboardService;
    private final ProgressService progressService;
    private final StudyStreakService studyStreakService;

    public DashboardController(
            DashboardService dashboardService,
            ProgressService progressService,
            StudyStreakService studyStreakService) {

        this.dashboardService = dashboardService;
        this.progressService = progressService;
        this.studyStreakService = studyStreakService;
    }

    @GetMapping("/{userId}/streak")
    public StudyStreakService.StudyStreakResponse getStreak(
            @PathVariable long userId,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return studyStreakService.getStreak(requireCurrentUser(userId, currentUser));
    }

    // Get complete dashboard summary
    @GetMapping("/{userId}")
    public DashboardSummary getDashboardSummary(
            @PathVariable long userId,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {

        return dashboardService.getDashboardSummary(
                requireCurrentUser(userId, currentUser)
        );
    }

    // Get roadmap progress
    @GetMapping("/{userId}/roadmap")
    public ProgressSummary getRoadmapProgress(
            @PathVariable long userId,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {

        return progressService.getRoadmapProgress(
                requireCurrentUser(userId, currentUser)
        );
    }

    // Get study task progress
    @GetMapping("/{userId}/tasks")
    public ProgressSummary getTaskProgress(
            @PathVariable long userId,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {

        return progressService.getTaskProgress(
                requireCurrentUser(userId, currentUser)
        );
    }

    // Get learning resource progress
    @GetMapping("/{userId}/resources")
    public ProgressSummary getResourceProgress(
            @PathVariable long userId,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {

        return progressService.getResourceProgress(
                requireCurrentUser(userId, currentUser)
        );
    }

    private long requireCurrentUser(
            long requestedUserId,
            AuthenticatedUser currentUser) {
        if (requestedUserId != currentUser.userId()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User resource was not found."
            );
        }
        return currentUser.userId();
    }
}