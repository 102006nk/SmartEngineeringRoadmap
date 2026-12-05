package com.smartengineering.roadmap.api;

public record LearningResourceDto(
        int resourceId,
        Integer subjectId,
        Integer skillId,
        String resourceTitle,
        String resourceType,
        String resourceUrl,
        String description,
        String difficulty,
        boolean verified) {}
