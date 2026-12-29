package com.smartengineering.backend.tracking;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
public class StudyStreakService {
    private final JdbcTemplate jdbcTemplate;

    public StudyStreakService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public StudyStreakResponse getStreak(long userId) {
        List<LocalDate> dates = jdbcTemplate.query("""
                SELECT DISTINCT DATE(completed_at) AS activity_date
                FROM study_activity_history
                WHERE user_id = ?
                ORDER BY activity_date
                """, (rs, row) -> rs.getDate("activity_date").toLocalDate(), userId);
        return calculate(dates, LocalDate.now(ZoneId.systemDefault()));
    }

    static StudyStreakResponse calculate(List<LocalDate> dates, LocalDate today) {
        if (dates == null || dates.isEmpty()) {
            return new StudyStreakResponse(0, 0, null);
        }
        List<LocalDate> ordered = dates.stream().distinct().sorted().toList();
        int longest = 0;
        int run = 0;
        LocalDate previous = null;
        for (LocalDate date : ordered) {
            run = previous != null && date.equals(previous.plusDays(1)) ? run + 1 : 1;
            longest = Math.max(longest, run);
            previous = date;
        }
        LocalDate latest = ordered.get(ordered.size() - 1);
        int current = 0;
        if (latest.equals(today) || latest.equals(today.minusDays(1))) {
            current = 1;
            LocalDate cursor = latest;
            for (int i = ordered.size() - 2; i >= 0; i--) {
                if (ordered.get(i).equals(cursor.minusDays(1))) {
                    current++;
                    cursor = ordered.get(i);
                } else {
                    break;
                }
            }
        }
        return new StudyStreakResponse(current, longest, latest);
    }

    public record StudyStreakResponse(int currentStreak, int longestStreak, LocalDate lastStudyDate) {
    }
}
