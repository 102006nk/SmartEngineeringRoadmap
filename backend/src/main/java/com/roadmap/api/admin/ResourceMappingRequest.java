package com.roadmap.api.admin;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ResourceMappingRequest(
        @NotNull @Positive Integer skillId,
        @Positive Integer subjectId) {
}
