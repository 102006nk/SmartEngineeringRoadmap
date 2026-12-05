package com.roadmap.api.roadmap;

import java.time.LocalDate;

public record RoadmapDto(
        int roadmapId,
        int userId,
        String roadmapTitle,
        String careerPath,
        String description,
        LocalDate startDate,
        LocalDate targetDate,
        String status) {
}
