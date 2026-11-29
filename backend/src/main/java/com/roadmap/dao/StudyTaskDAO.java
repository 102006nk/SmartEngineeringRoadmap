package com.roadmap.dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.roadmap.model.StudyTask;

@Repository
public class StudyTaskDAO {
    private final JdbcTemplate jdbcTemplate;

    public StudyTaskDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean existsDuplicate(int userId, Integer roadmapId, String taskTitle, LocalDate scheduledDate) {
        if (roadmapId == null) {
            Integer count = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM study_tasks
                    WHERE user_id = ? AND roadmap_id IS NULL AND task_title = ? AND scheduled_date = ?
                    """, Integer.class, userId, taskTitle, Date.valueOf(scheduledDate));
            return count != null && count > 0;
        }
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM study_tasks
                WHERE user_id = ? AND roadmap_id = ? AND task_title = ? AND scheduled_date = ?
                """, Integer.class, userId, roadmapId, taskTitle, Date.valueOf(scheduledDate));
        return count != null && count > 0;
    }

    public void insert(StudyTask task) {
        String sql = """
                INSERT INTO study_tasks
                    (user_id, roadmap_id, subject_id, task_title, description,
                     scheduled_date, start_time, end_time, estimated_minutes, priority, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')
                """;
        jdbcTemplate.update(sql,
                task.getUserId(),
                task.getRoadmapId(),
                task.getSubjectId(),
                task.getTaskTitle(),
                task.getDescription(),
                Date.valueOf(task.getScheduledDate()),
                Time.valueOf(task.getStartTime()),
                Time.valueOf(task.getEndTime()),
                task.getEstimatedMinutes(),
                task.getPriority());
    }

    public boolean updateStatus(int taskId, int userId, String status) {
        return jdbcTemplate.update(
                "UPDATE study_tasks SET status = ? WHERE task_id = ? AND user_id = ?",
                status, taskId, userId) == 1;
    }

    public List<StudyTask> findByUserId(int userId) {
        return jdbcTemplate.query(baseSelect() + " WHERE user_id = ? ORDER BY scheduled_date, start_time",
                (rs, rowNum) -> mapTask(rs), userId);
    }

    public List<StudyTask> findTodayByUserId(int userId) {
        return jdbcTemplate.query(baseSelect() +
                " WHERE user_id = ? AND scheduled_date = CURRENT_DATE ORDER BY start_time",
                (rs, rowNum) -> mapTask(rs), userId);
    }

    public List<StudyTask> findUpcomingByUserId(int userId) {
        return jdbcTemplate.query(baseSelect() +
                " WHERE user_id = ? AND scheduled_date >= CURRENT_DATE ORDER BY scheduled_date, start_time",
                (rs, rowNum) -> mapTask(rs), userId);
    }

    public int countByStatus(int userId, String status) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM study_tasks WHERE user_id = ? AND status = ?",
                Integer.class, userId, status);
        return count == null ? 0 : count;
    }

    private String baseSelect() {
        return """
                SELECT task_id, user_id, roadmap_id, subject_id, task_title, description,
                       scheduled_date, start_time, end_time, estimated_minutes, priority, status
                FROM study_tasks
                """;
    }

    private StudyTask mapTask(ResultSet rs) throws SQLException {
        StudyTask task = new StudyTask();
        task.setTaskId(rs.getInt("task_id"));
        task.setUserId(rs.getInt("user_id"));
        task.setRoadmapId(rs.getObject("roadmap_id", Integer.class));
        task.setSubjectId(rs.getObject("subject_id", Integer.class));
        task.setTaskTitle(rs.getString("task_title"));
        task.setDescription(rs.getString("description"));
        task.setScheduledDate(rs.getDate("scheduled_date").toLocalDate());
        task.setStartTime(rs.getTime("start_time").toLocalTime());
        task.setEndTime(rs.getTime("end_time").toLocalTime());
        task.setEstimatedMinutes(rs.getObject("estimated_minutes", Integer.class));
        task.setPriority(rs.getString("priority"));
        task.setStatus(rs.getString("status"));
        return task;
    }
}
