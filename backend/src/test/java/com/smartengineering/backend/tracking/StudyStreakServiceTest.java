package com.smartengineering.backend.tracking;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class StudyStreakServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 29);

    @Test
    void firstStudyDayStartsAStreak() {
        StudyStreakService.StudyStreakResponse result =
                StudyStreakService.calculate(List.of(TODAY), TODAY);
        assertEquals(1, result.currentStreak());
        assertEquals(1, result.longestStreak());
        assertEquals(TODAY, result.lastStudyDate());
    }

    @Test
    void consecutiveDaysIncreaseCurrentAndLongestStreak() {
        StudyStreakService.StudyStreakResponse result =
                StudyStreakService.calculate(
                        List.of(TODAY.minusDays(2), TODAY.minusDays(1), TODAY), TODAY);
        assertEquals(3, result.currentStreak());
        assertEquals(3, result.longestStreak());
    }

    @Test
    void missedDayResetsCurrentStreakButPreservesLongest() {
        StudyStreakService.StudyStreakResponse result =
                StudyStreakService.calculate(
                        List.of(TODAY.minusDays(5), TODAY.minusDays(4),
                                TODAY.minusDays(3), TODAY.minusDays(1), TODAY),
                        TODAY);
        assertEquals(2, result.currentStreak());
        assertEquals(3, result.longestStreak());
    }

    @Test
    void yesterdayActivityPreservesCurrentStreak() {
        StudyStreakService.StudyStreakResponse result =
                StudyStreakService.calculate(
                        List.of(TODAY.minusDays(2), TODAY.minusDays(1)), TODAY);
        assertEquals(2, result.currentStreak());
        assertEquals(2, result.longestStreak());
    }

    @Test
    void multipleActivitiesOnOneDayDoNotInflateStreak() {
        StudyStreakService.StudyStreakResponse result =
                StudyStreakService.calculate(
                        List.of(TODAY.minusDays(1), TODAY, TODAY), TODAY);
        assertEquals(2, result.currentStreak());
        assertEquals(2, result.longestStreak());
    }

    @Test
    void noActivityReturnsZeroAndNoLastDate() {
        StudyStreakService.StudyStreakResponse result =
                StudyStreakService.calculate(List.of(), TODAY);
        assertEquals(0, result.currentStreak());
        assertEquals(0, result.longestStreak());
        assertNull(result.lastStudyDate());
    }
}
