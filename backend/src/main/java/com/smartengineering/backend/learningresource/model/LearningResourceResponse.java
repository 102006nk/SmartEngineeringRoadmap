package com.smartengineering.backend.learningresource.model;

public record LearningResourceResponse(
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
}
