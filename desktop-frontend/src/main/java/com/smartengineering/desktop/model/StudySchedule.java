package com.smartengineering.desktop.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record StudySchedule(
        long scheduleId,
        long userId,
        String title,
        String description,
        LocalDate studyDate,
        LocalTime startTime,
        LocalTime endTime,
        String status,
        LocalDateTime createdAt
) {
}
