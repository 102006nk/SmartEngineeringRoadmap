package com.smartengineering.roadmap.api;

public record StudentResourceProgressDto(
        int progressId,
        int userId,
        int resourceId,
        boolean bookmarked,
        String completionStatus,
        String lastAccessed) {}
