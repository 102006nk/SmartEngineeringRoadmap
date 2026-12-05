package com.roadmap.api.roadmap;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record GenerateRoadmapRequest(@NotNull @Positive Integer careerId) {
}
