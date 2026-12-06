package com.roadmap.api.dashboard;

import java.math.BigDecimal;

public record DashboardSummary(
        String name,
        boolean profileComplete,
        String branchName,
        Integer semesterNumber,
        BigDecimal dailyStudyHours,
        String activeRoadmapTitle,
        int requiredSkills,
        int completedRoadmapItems,
        int totalRoadmapItems,
        int completedTasks,
        int pendingTasks,
        int completedResources,
        int bookmarkedResources) {
}
