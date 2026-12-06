package com.smartengineering.roadmap.api;

public record StudyTaskDto(
        int taskId,
        int userId,
        Integer roadmapId,
        Integer roadmapItemId,
        Integer subjectId,
        String taskTitle,
        String description,
        String scheduledDate,
        String startTime,
        String endTime,
        Integer estimatedMinutes,
        String priority,
        String status) {}
