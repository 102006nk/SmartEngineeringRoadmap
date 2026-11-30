package com.smartengineering.desktop.model;

public record ResourceProgress(
        boolean isBookmarked,
        String completionStatus,
        String lastAccessed
) {
}
