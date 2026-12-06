package com.smartengineering.roadmap.api;

import java.time.LocalDate;

public record RoadmapItemDto(
        int itemId,
        int roadmapId,
        Integer skillId,
        String skillName,
        String itemTitle,
        String itemDescription,
        int sequenceOrder,
        String status,
        LocalDate targetDate,
        Integer subjectId,
        String subjectName,
        Integer estimatedMinutes) {
}
