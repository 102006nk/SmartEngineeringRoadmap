package com.smartengineering.roadmap.api;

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
