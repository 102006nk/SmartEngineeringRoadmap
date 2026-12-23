package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.StudySchedule;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

final class StudyScheduleSupport {

    private static final DateTimeFormatter DAY_DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH);

    private StudyScheduleSupport() {
    }

    static LocalDate weekStart(LocalDate date) {
        return Objects.requireNonNull(date, "date")
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    static List<StudySchedule> forWeek(
            List<StudySchedule> schedules,
            LocalDate weekStart) {
        LocalDate weekEnd = weekStart.plusDays(6);
        return schedules.stream()
                .filter(StudyScheduleSupport::isDisplayable)
                .filter(schedule -> !schedule.studyDate().isBefore(weekStart)
                        && !schedule.studyDate().isAfter(weekEnd))
                .sorted(Comparator.comparing(StudySchedule::studyDate)
                        .thenComparing(StudySchedule::startTime))
                .toList();
    }

    static List<StudySchedule> forDay(
            List<StudySchedule> schedules,
            LocalDate date) {
        return schedules.stream()
                .filter(StudyScheduleSupport::isDisplayable)
                .filter(schedule -> schedule.studyDate().equals(date))
                .sorted(Comparator.comparing(StudySchedule::startTime))
                .toList();
    }

    static boolean isDisplayable(StudySchedule schedule) {
        return schedule != null
                && schedule.scheduleId() > 0
                && schedule.title() != null
                && !schedule.title().isBlank()
                && schedule.studyDate() != null
                && schedule.startTime() != null
                && schedule.endTime() != null
                && schedule.endTime().isAfter(schedule.startTime())
                && schedule.status() != null
                && List.of("PENDING", "IN_PROGRESS", "COMPLETED")
                        .contains(schedule.status());
    }

    static String durationText(LocalTime start, LocalTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            return "Duration unavailable";
        }
        long minutes = Duration.between(start, end).toMinutes();
        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;
        if (hours == 0) {
            return minutes + " min";
        }
        if (remainingMinutes == 0) {
            return hours + (hours == 1 ? " hour" : " hours");
        }
        return hours + " hr " + remainingMinutes + " min";
    }

    static String dayDateText(LocalDate date) {
        return date == null ? "Date unavailable" : DAY_DATE_FORMAT.format(date);
    }

    static String statusLabel(String status) {
        if (status == null) {
            return "Status unavailable";
        }
        return switch (status) {
            case "PENDING" -> "Pending";
            case "IN_PROGRESS" -> "In progress";
            case "COMPLETED" -> "Completed";
            default -> "Unknown";
        };
    }
}
