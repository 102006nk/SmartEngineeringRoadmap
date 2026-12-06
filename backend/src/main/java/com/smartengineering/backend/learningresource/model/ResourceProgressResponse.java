package com.smartengineering.backend.learningresource.model;

public record ResourceProgressResponse(
        boolean isBookmarked,
        String completionStatus,
        String lastAccessed
) {
}
