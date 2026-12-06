package com.roadmap.api.task;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;

public record RescheduleTaskRequest(
        @NotNull @FutureOrPresent LocalDate scheduledDate,
        @NotNull LocalTime startTime) {
}
