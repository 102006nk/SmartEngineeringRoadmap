package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.service.StudyTaskApiService.StudyTask;

import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

final class StudyTasksSupport {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);

    private StudyTasksSupport() {
    }

    static List<StudyTask> uniqueTasks(List<StudyTask> tasks) {
        Objects.requireNonNull(tasks, "tasks");
        Map<Integer, StudyTask> unique = new LinkedHashMap<>();
        for (StudyTask task : tasks) {
            Objects.requireNonNull(task, "tasks must not contain null");
            unique.putIfAbsent(task.taskId(), task);
        }
        return List.copyOf(unique.values());
    }

    static Summary calculateSummary(List<StudyTask> tasks) {
        List<StudyTask> uniqueTasks = uniqueTasks(tasks);
        int completed = 0;
        int pending = 0;
        for (StudyTask task : uniqueTasks) {
            String status = normalizedStatus(task.status());
            if ("COMPLETED".equals(status)) {
                completed++;
            } else if ("PENDING".equals(status)) {
                pending++;
            }
        }
        int total = uniqueTasks.size();
        int progress = total == 0
                ? 0
                : (int) Math.round(completed * 100.0 / total);
        return new Summary(total, completed, pending, progress);
    }

    static String formatDueDate(StudyTask task) {
        if (task.scheduledDate() == null) {
            return "Not scheduled";
        }
        String date = DATE_FORMAT.format(task.scheduledDate());
        return task.startTime() == null
                ? date
                : date + " · " + TIME_FORMAT.format(task.startTime());
    }

    static String normalizedStatus(String status) {
        return status == null
                ? ""
                : status.trim().toUpperCase(Locale.ROOT);
    }

    static String displayStatus(String status) {
        String normalized = normalizedStatus(status);
        if (normalized.isEmpty()) {
            return "Unknown";
        }
        StringBuilder display = new StringBuilder();
        for (String word : normalized.toLowerCase(Locale.ROOT).split("_")) {
            if (word.isEmpty()) {
                continue;
            }
            if (!display.isEmpty()) {
                display.append(' ');
            }
            display.append(Character.toUpperCase(word.charAt(0)))
                    .append(word.substring(1));
        }
        return display.toString();
    }

    static String statusStyleClass(String status) {
        return switch (normalizedStatus(status)) {
            case "COMPLETED" -> "study-task-status-completed";
            case "IN_PROGRESS" -> "study-task-status-in-progress";
            case "PENDING" -> "study-task-status-pending";
            default -> "study-task-status-unknown";
        };
    }

    record Summary(int total, int completed, int pending, int progressPercent) {
    }
}
