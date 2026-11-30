package com.smartengineering.desktop.model;

public record LearningResource(
        int resourceId,
        String resourceTitle,
        String resourceType,
        String resourceUrl,
        String description,
        String difficulty,
        Boolean isVerified,
        String subjectName,
        String subjectCode,
        String subjectDescription,
        boolean isBookmarked,
        String completionStatus,
        String lastAccessed
) {
    public LearningResource withProgress(
            boolean bookmarked,
            String status,
            String accessedAt) {
        return new LearningResource(
                resourceId,
                resourceTitle,
                resourceType,
                resourceUrl,
                description,
                difficulty,
                isVerified,
                subjectName,
                subjectCode,
                subjectDescription,
                bookmarked,
                status,
                accessedAt
        );
    }
}
