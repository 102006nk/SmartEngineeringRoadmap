package com.smartengineering.backend.learningresource.model;

import jakarta.validation.constraints.NotNull;

public record ResourceProgressUpdateRequest(
        @NotNull Boolean isBookmarked,
        @NotNull ResourceCompletionStatus completionStatus
) {
}
