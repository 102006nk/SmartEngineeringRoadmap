package com.smartengineering.backend.studyschedule.dao;

import com.smartengineering.backend.studyschedule.model.StudySchedule;
import com.smartengineering.backend.studyschedule.model.StudyScheduleRequest;
import com.smartengineering.backend.studyschedule.model.StudyScheduleStatus;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
@org.springframework.context.annotation.Profile("!roadmap")
public class StudyScheduleDAO {

    private static final String SELECT_COLUMNS = """
            SELECT schedule_id, user_id, title, description, study_date,
                   start_time, end_time, status, created_at
            FROM study_schedules
            """;

    private final JdbcTemplate jdbcTemplate;

    public StudyScheduleDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean userExists(long userId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE user_id = ?",
                Integer.class,
                userId
        );
        return count != null && count > 0;
    }

    public List<StudySchedule> findAllForUser(long userId) {
        return jdbcTemplate.query(
                SELECT_COLUMNS + """
                        WHERE user_id = ?
                        ORDER BY study_date, start_time, schedule_id
                        """,
                this::mapSchedule,
                userId
        );
    }

    public List<StudySchedule> findForDate(long userId, java.time.LocalDate date) {
        return jdbcTemplate.query(
                SELECT_COLUMNS + """
                        WHERE user_id = ? AND study_date = ?
                        ORDER BY start_time, schedule_id
                        """,
                this::mapSchedule,
                userId,
                date
        );
    }

    public Optional<StudySchedule> findByUserAndId(
            long userId,
            long scheduleId) {
        return jdbcTemplate.query(
                        SELECT_COLUMNS + """
                                WHERE user_id = ? AND schedule_id = ?
                                """,
                        this::mapSchedule,
                        userId,
                        scheduleId
                )
                .stream()
                .findFirst();
    }

    public boolean hasOverlap(
            long userId,
            java.time.LocalDate date,
            java.time.LocalTime startTime,
            java.time.LocalTime endTime,
            long excludedScheduleId) {
        Integer count = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*)
                        FROM study_schedules
                        WHERE user_id = ?
                          AND study_date = ?
                          AND schedule_id <> ?
                          AND start_time < ?
                          AND end_time > ?
                        """,
                Integer.class,
                userId,
                date,
                excludedScheduleId,
                endTime,
                startTime
        );
        return count != null && count > 0;
    }

    public StudySchedule insert(
            long userId,
            StudyScheduleRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        PreparedStatementCreator statementCreator = connection -> {
            var statement = connection.prepareStatement(
                    """
                            INSERT INTO study_schedules
                                (user_id, title, description, study_date,
                                 start_time, end_time, status)
                            VALUES (?, ?, ?, ?, ?, ?, ?)
                            """,
                    new String[]{"SCHEDULE_ID"}
            );
            statement.setLong(1, userId);
            statement.setString(2, request.title().trim());
            statement.setString(3, request.description());
            statement.setObject(4, request.studyDate());
            statement.setObject(5, request.startTime());
            statement.setObject(6, request.endTime());
            statement.setString(7, StudyScheduleStatus.PENDING.name());
            return statement;
        };
        jdbcTemplate.update(statementCreator, keyHolder);

        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException(
                    "The database did not return a study schedule ID."
            );
        }
        return findByUserAndId(userId, generatedId.longValue())
                .orElseThrow(() -> new IllegalStateException(
                        "The created study schedule could not be loaded."
                ));
    }

    public Optional<StudySchedule> update(
            long userId,
            long scheduleId,
            StudyScheduleRequest request) {
        jdbcTemplate.update(
                """
                        UPDATE study_schedules
                        SET title = ?, description = ?, study_date = ?,
                            start_time = ?, end_time = ?
                        WHERE user_id = ? AND schedule_id = ?
                        """,
                request.title().trim(),
                request.description(),
                request.studyDate(),
                request.startTime(),
                request.endTime(),
                userId,
                scheduleId
        );
        return findByUserAndId(userId, scheduleId);
    }

    public Optional<StudySchedule> updateStatus(
            long userId,
            long scheduleId,
            StudyScheduleStatus status) {
        jdbcTemplate.update(
                """
                        UPDATE study_schedules
                        SET status = ?,
                            completed_at = CASE
                                WHEN ? = 'COMPLETED' AND completed_at IS NULL
                                    THEN CURRENT_TIMESTAMP
                                ELSE completed_at END
                        WHERE user_id = ? AND schedule_id = ?
                        """,
                status.name(),
                status.name(),
                userId,
                scheduleId
        );
        return findByUserAndId(userId, scheduleId);
    }

    public boolean delete(long userId, long scheduleId) {
        return jdbcTemplate.update(
                """
                        DELETE FROM study_schedules
                        WHERE user_id = ? AND schedule_id = ?
                        """,
                userId,
                scheduleId
        ) > 0;
    }

    private StudySchedule mapSchedule(
            java.sql.ResultSet resultSet,
            int rowNumber) throws java.sql.SQLException {
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        return new StudySchedule(
                resultSet.getLong("schedule_id"),
                resultSet.getLong("user_id"),
                resultSet.getString("title"),
                resultSet.getString("description"),
                resultSet.getDate("study_date").toLocalDate(),
                resultSet.getTime("start_time").toLocalTime(),
                resultSet.getTime("end_time").toLocalTime(),
                StudyScheduleStatus.valueOf(resultSet.getString("status")),
                createdAt == null ? null : createdAt.toLocalDateTime()
        );
    }
}
