package com.roadmap.api.profile;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record StudentSkillRequest(
        @NotNull @Pattern(regexp = "BEGINNER|INTERMEDIATE|ADVANCED") String proficiency,
        @NotNull @Pattern(regexp = "NOT_STARTED|LEARNING|COMPLETED") String learningStatus) {
}
