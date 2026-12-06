package com.smartengineering.backend.roadmap.model;

import java.util.List;

public record RoadmapResponse(
        int roadmapId,
        String roadmapTitle,
        String careerPath,
        String description,
        String startDate,
        String targetDate,
        String status,
        List<Item> items
) {
    public record Item(
            String itemTitle,
            String itemDescription,
            int sequenceOrder,
            String status,
            String targetDate,
            Skill skill
    ) {
    }

    public record Skill(
            int skillId,
            String skillName,
            String skillCategory,
            String description
    ) {
    }
}
