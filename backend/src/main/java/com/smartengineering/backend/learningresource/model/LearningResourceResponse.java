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
        Integer skillId,
        String skillName,
        String skillCategory,
        String skillCode,
        boolean isBookmarked,
        String completionStatus,
        String lastAccessed
) {
    public LearningResourceResponse(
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
            String lastAccessed) {
        this(resourceId, resourceTitle, resourceType, resourceUrl,
                description, difficulty, isVerified, subjectName,
                subjectCode, subjectDescription, null, null, null, null,
                isBookmarked, completionStatus, lastAccessed);
    }
}
