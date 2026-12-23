package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.StudySchedule;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudyScheduleSupportTest {

    @Test
    void filtersMondayToSundayAndOrdersByDateThenStartTime() {
        LocalDate monday = LocalDate.of(2026, 12, 14);
        List<StudySchedule> schedules = List.of(
                schedule(1, monday.plusDays(2), "10:00"),
                schedule(2, monday.minusDays(1), "09:00"),
                schedule(3, monday.plusDays(6), "08:00"),
                schedule(4, monday, "14:00"),
                schedule(5, monday, "09:00"),
                schedule(6, monday.plusDays(7), "09:00")
        );

        assertEquals(
                List.of(5L, 4L, 1L, 3L),
                StudyScheduleSupport.forWeek(schedules, monday).stream()
                        .map(StudySchedule::scheduleId)
                        .toList()
        );
    }

    @Test
    void findsTheMondayForAnyWeekday() {
        assertEquals(
                LocalDate.of(2026, 12, 14),
                StudyScheduleSupport.weekStart(LocalDate.of(2026, 12, 16))
        );
        assertEquals(
                LocalDate.of(2026, 12, 14),
                StudyScheduleSupport.weekStart(LocalDate.of(2026, 12, 20))
        );
        assertEquals(
                "Mon, Dec 14",
                StudyScheduleSupport.dayDateText(
                        LocalDate.of(2026, 12, 14)
                )
        );
        assertTrue(StudyScheduleSupport.forWeek(
                List.of(),
                LocalDate.of(2026, 12, 14)
        ).isEmpty());
    }

    @Test
    void formatsDurationsAndHandlesInvalidTimes() {
        assertEquals(
                "2 hours",
                StudyScheduleSupport.durationText(
                        LocalTime.of(9, 0),
                        LocalTime.of(11, 0)
                )
        );
        assertEquals(
                "1 hr 30 min",
                StudyScheduleSupport.durationText(
                        LocalTime.of(9, 0),
                        LocalTime.of(10, 30)
                )
        );
        assertEquals(
                "45 min",
                StudyScheduleSupport.durationText(
                        LocalTime.of(9, 0),
                        LocalTime.of(9, 45)
                )
        );
        assertEquals(
                "Duration unavailable",
                StudyScheduleSupport.durationText(
                        LocalTime.of(10, 0),
                        LocalTime.of(9, 0)
                )
        );
    }

    @Test
    void mapsOnlySupportedStatusesAndRejectsIncompleteRecords() {
        assertEquals("Pending", StudyScheduleSupport.statusLabel("PENDING"));
        assertEquals(
                "In progress",
                StudyScheduleSupport.statusLabel("IN_PROGRESS")
        );
        assertEquals(
                "Completed",
                StudyScheduleSupport.statusLabel("COMPLETED")
        );
        assertEquals(
                "Unknown",
                StudyScheduleSupport.statusLabel("UNSUPPORTED")
        );
        assertFalse(StudyScheduleSupport.isDisplayable(null));
        assertFalse(StudyScheduleSupport.isDisplayable(
                new StudySchedule(
                        1,
                        2,
                        "Missing time",
                        null,
                        LocalDate.now(),
                        null,
                        null,
                        "PENDING",
                        LocalDateTime.now()
                )
        ));
        assertTrue(StudyScheduleSupport.isDisplayable(
                schedule(10, LocalDate.now(), "09:00")
        ));
    }

    private StudySchedule schedule(
            long id,
            LocalDate date,
            String start) {
        return new StudySchedule(
                id,
                7,
                "Study session " + id,
                null,
                date,
                LocalTime.parse(start),
                LocalTime.parse(start).plusHours(1),
                "PENDING",
                null
        );
    }
}
