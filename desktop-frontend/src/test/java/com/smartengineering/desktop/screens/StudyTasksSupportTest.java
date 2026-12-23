package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.service.StudyTaskApiService.StudyTask;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StudyTasksSupportTest {

    @Test
    void summarizesUniqueTasksWithoutCountingInProgressAsPending() {
        StudyTask pending = task(1, "PENDING");
        assertEquals(
                new StudyTasksSupport.Summary(4, 1, 1, 25),
                StudyTasksSupport.calculateSummary(List.of(
                        pending,
                        task(2, "COMPLETED"),
                        task(3, "IN_PROGRESS"),
                        task(4, "CUSTOM"),
                        pending
                ))
        );
    }

    @Test
    void emptyTaskListHasZeroCountsAndProgress() {
        assertEquals(
                new StudyTasksSupport.Summary(0, 0, 0, 0),
                StudyTasksSupport.calculateSummary(List.of())
        );
    }

    @Test
    void formatsStatusesAndMapsOnlySupportedStatusValues() {
        assertEquals("In Progress",
                StudyTasksSupport.displayStatus("in_progress"));
        assertEquals(
                "study-task-status-completed",
                StudyTasksSupport.statusStyleClass("COMPLETED")
        );
        assertEquals(
                "study-task-status-in-progress",
                StudyTasksSupport.statusStyleClass("IN_PROGRESS")
        );
        assertEquals(
                "study-task-status-pending",
                StudyTasksSupport.statusStyleClass("PENDING")
        );
        assertEquals(
                "study-task-status-unknown",
                StudyTasksSupport.statusStyleClass("OVERDUE")
        );
    }

    @Test
    void formatsScheduledAndUnscheduledDueDates() {
        assertEquals(
                "Dec 12, 2026 · 09:05",
                StudyTasksSupport.formatDueDate(task(
                        1,
                        "PENDING",
                        LocalDate.of(2026, 12, 12),
                        LocalTime.of(9, 5)
                ))
        );
        assertEquals(
                "Not scheduled",
                StudyTasksSupport.formatDueDate(task(2, "PENDING"))
        );
    }

    private StudyTask task(int id, String status) {
        return task(id, status, null, null);
    }

    private StudyTask task(
            int id,
            String status,
            LocalDate scheduledDate,
            LocalTime startTime) {
        return new StudyTask(
                id,
                12,
                null,
                null,
                null,
                "Task " + id,
                "Description " + id,
                scheduledDate,
                startTime,
                null,
                null,
                null,
                status
        );
    }
}
