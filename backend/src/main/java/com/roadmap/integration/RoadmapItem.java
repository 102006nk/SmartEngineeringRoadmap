package com.roadmap.integration;

public record RoadmapItem(int itemId, Integer skillId, String title, String description,
                          Integer subjectId, int estimatedMinutes, String status, String priority) {
}
