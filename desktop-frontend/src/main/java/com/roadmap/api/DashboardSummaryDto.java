package com.roadmap.api;

import java.math.BigDecimal;

public record DashboardSummaryDto(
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
