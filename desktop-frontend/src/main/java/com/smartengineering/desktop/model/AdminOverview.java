package com.smartengineering.desktop.model;

public record AdminOverview(
        long totalUsers,
        long totalBranches,
        long totalSemesters,
        long totalSubjects,
        long totalCareerPaths,
        long totalSkills,
        long totalLearningResources
) {
    public AdminOverview {
        if (totalUsers < 0
                || totalBranches < 0
                || totalSemesters < 0
                || totalSubjects < 0
                || totalCareerPaths < 0
                || totalSkills < 0
                || totalLearningResources < 0) {
            throw new IllegalArgumentException(
                    "Admin overview counts cannot be negative."
            );
        }
    }
}
