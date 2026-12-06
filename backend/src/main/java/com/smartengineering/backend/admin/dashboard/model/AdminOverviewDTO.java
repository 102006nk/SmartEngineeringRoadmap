package com.smartengineering.backend.admin.dashboard.model;

public record AdminOverviewDTO(
        long totalUsers,
        long totalBranches,
        long totalSemesters,
        long totalSubjects,
        long totalCareerPaths,
        long totalSkills,
        long totalLearningResources
) {
}
