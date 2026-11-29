package com.roadmap.integration;

public record RoadmapItem(String title, String description, Integer subjectId,
                          int estimatedMinutes, String priority) {}
