package com.smartengineering.backend.studyschedule.model;

import jakarta.validation.constraints.NotNull;

public record StudyScheduleStatusUpdateRequest(
        @NotNull StudyScheduleStatus status
) {
}
