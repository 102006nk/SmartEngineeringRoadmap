package com.smartengineering.backend.studyschedule.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public record StudyScheduleRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 2000) String description,
        @NotNull LocalDate studyDate,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime
) {
}
