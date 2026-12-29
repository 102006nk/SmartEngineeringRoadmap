package com.roadmap.dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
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

    public boolean lockRoadmapForSchedule(int userId, int roadmapId) {
        List<Integer> rows = jdbcTemplate.query("""
                SELECT roadmap_id
                FROM roadmaps
                WHERE roadmap_id = ? AND user_id = ?
                FOR UPDATE
                """, (rs, rowNum) -> rs.getInt("roadmap_id"), roadmapId, userId);
        return !rows.isEmpty();
    }

    public Integer findRoadmapIdForUser(int taskId, int userId) {
        List<Integer> roadmapIds = jdbcTemplate.query("""
                SELECT roadmap_id FROM study_tasks
                WHERE task_id = ? AND user_id = ?
                """, (rs, rowNum) -> rs.getInt("roadmap_id"), taskId, userId);
        return roadmapIds.isEmpty() ? null : roadmapIds.get(0);
    }

    public StudyTask findByIdForUpdate(int taskId, int userId) {
        List<StudyTask> tasks = jdbcTemplate.query(baseSelect() + """
                WHERE task_id = ? AND user_id = ?
                FOR UPDATE
                """, (rs, rowNum) -> mapTask(rs), taskId, userId);
        return tasks.isEmpty() ? null : tasks.get(0);
    }

    public List<StudyTask> findScheduledTasksForDateForUpdate(
            int userId, LocalDate scheduledDate, int excludedTaskId) {
        return jdbcTemplate.query(baseSelect() + """
                WHERE user_id = ? AND scheduled_date = ? AND task_id <> ?
                  AND (status IS NULL OR status <> 'COMPLETED')
                ORDER BY start_time, task_id
                FOR UPDATE
                """, (rs, rowNum) -> mapTask(rs),
                userId, Date.valueOf(scheduledDate), excludedTaskId);
    }

    public boolean updateSchedule(
            int taskId, int userId, LocalDate scheduledDate, LocalTime startTime, LocalTime endTime) {
        return jdbcTemplate.update("""
                UPDATE study_tasks
                SET scheduled_date = ?, start_time = ?, end_time = ?
                WHERE task_id = ? AND user_id = ? AND status = 'PENDING'
                """,
                Date.valueOf(scheduledDate), Time.valueOf(startTime), Time.valueOf(endTime),
                taskId, userId) == 1;
    }

    public boolean existsDuplicate(int userId, int roadmapId, String taskTitle,
                                   Integer subjectId, String description) {
        List<Integer> rows = jdbcTemplate.query("""
                SELECT task_id
                FROM study_tasks
                WHERE user_id = ? AND roadmap_id = ? AND task_title = ?
                  AND (subject_id = ? OR (subject_id IS NULL AND ? IS NULL))
                  AND (description = ? OR (description IS NULL AND ? IS NULL))
                LIMIT 1
                FOR UPDATE
                """, (rs, rowNum) -> rs.getInt("task_id"),
                userId, roadmapId, taskTitle, subjectId, subjectId, description, description);
        return !rows.isEmpty();
    }

    public void insert(StudyTask task) {
        String sql = """
                INSERT INTO study_tasks
                    (user_id, roadmap_id, roadmap_item_id, subject_id, task_title, description,
                     scheduled_date, start_time, end_time, estimated_minutes, priority, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')
                """;
        jdbcTemplate.update(sql,
                task.getUserId(),
                task.getRoadmapId(),
                task.getRoadmapItemId(),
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
                """
                UPDATE study_tasks
                SET status = ?,
                    completed_at = CASE
                        WHEN ? = 'COMPLETED' AND completed_at IS NULL
                            THEN CURRENT_TIMESTAMP
                        ELSE completed_at END
                WHERE task_id = ? AND user_id = ?
                """,
                status, status, taskId, userId) == 1;
    }

    public Integer findRoadmapItemId(int taskId, int userId) {
        List<Integer> itemIds = jdbcTemplate.query("""
                SELECT st.roadmap_item_id
                FROM study_tasks st
                JOIN roadmap_items ri ON ri.item_id = st.roadmap_item_id
                                      AND ri.roadmap_id = st.roadmap_id
                JOIN roadmaps r ON r.roadmap_id = ri.roadmap_id
                               AND r.user_id = st.user_id
                WHERE st.task_id = ? AND st.user_id = ? AND st.roadmap_item_id IS NOT NULL
                """, (rs, rowNum) -> rs.getInt("roadmap_item_id"), taskId, userId);
        return itemIds.isEmpty() ? null : itemIds.get(0);
    }

    public Integer findSkillIdForRoadmapItem(Integer roadmapItemId) {
        if (roadmapItemId == null) {
            return null;
        }
        List<Integer> ids = jdbcTemplate.query("""
                SELECT skill_id FROM roadmap_items WHERE item_id = ?
                """, (rs, row) -> rs.getObject("skill_id", Integer.class), roadmapItemId);
        return ids.isEmpty() ? null : ids.get(0);
    }

    public void synchronizeRoadmapItemStatus(int roadmapItemId, int userId) {
        List<ItemProgress> progressRows = jdbcTemplate.query("""
                SELECT ri.estimated_minutes,
                       COALESCE(SUM(CASE WHEN st.status = 'COMPLETED'
                           THEN COALESCE(st.estimated_minutes, 0) ELSE 0 END), 0)
                           AS completed_minutes,
                       COALESCE(SUM(CASE WHEN st.status IN ('IN_PROGRESS', 'COMPLETED')
                           THEN 1 ELSE 0 END), 0) AS started_tasks
                FROM roadmap_items ri
                JOIN roadmaps r ON r.roadmap_id = ri.roadmap_id AND r.user_id = ?
                LEFT JOIN study_tasks st ON st.roadmap_item_id = ri.item_id
                                         AND st.user_id = r.user_id
                                         AND st.roadmap_id = ri.roadmap_id
                WHERE ri.item_id = ?
                GROUP BY ri.item_id, ri.estimated_minutes
                """, (rs, rowNum) -> new ItemProgress(
                rs.getObject("estimated_minutes", Integer.class),
                rs.getInt("completed_minutes"),
                rs.getInt("started_tasks")), userId, roadmapItemId);
        if (progressRows.isEmpty()) {
            return;
        }
        ItemProgress progress = progressRows.get(0);
        String status = progress.estimatedMinutes() != null
                && progress.completedMinutes() >= progress.estimatedMinutes()
                ? "COMPLETED"
                : progress.startedTasks() > 0 ? "IN_PROGRESS" : "PENDING";
        jdbcTemplate.update(
                "UPDATE roadmap_items SET status = ? WHERE item_id = ?",
                status, roadmapItemId);
    }

    public List<StudyTask> findByUserId(int userId) {
        return jdbcTemplate.query(baseSelect() + " WHERE user_id = ? ORDER BY scheduled_date, start_time, task_id",
                (rs, rowNum) -> mapTask(rs), userId);
    }

    public List<StudyTask> findByUserIdForSchedule(int userId) {
        return jdbcTemplate.query(baseSelect()
                        + " WHERE user_id = ? ORDER BY scheduled_date, start_time, task_id FOR UPDATE",
                (rs, rowNum) -> mapTask(rs), userId);
    }

    public List<StudyTask> findTodayByUserId(int userId) {
        return jdbcTemplate.query(baseSelect() +
                " WHERE user_id = ? AND scheduled_date = CURRENT_DATE ORDER BY start_time, task_id",
                (rs, rowNum) -> mapTask(rs), userId);
    }

    public List<StudyTask> findUpcomingByUserId(int userId) {
        return jdbcTemplate.query(baseSelect() +
                " WHERE user_id = ? AND scheduled_date >= CURRENT_DATE ORDER BY scheduled_date, start_time, task_id",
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
                       roadmap_item_id,
                       scheduled_date, start_time, end_time, estimated_minutes, priority, status
                FROM study_tasks
                """;
    }

    private StudyTask mapTask(ResultSet rs) throws SQLException {
        StudyTask task = new StudyTask();
        task.setTaskId(rs.getInt("task_id"));
        task.setUserId(rs.getInt("user_id"));
        task.setRoadmapId(rs.getObject("roadmap_id", Integer.class));
        task.setRoadmapItemId(rs.getObject("roadmap_item_id", Integer.class));
        task.setSubjectId(rs.getObject("subject_id", Integer.class));
        task.setTaskTitle(rs.getString("task_title"));
        task.setDescription(rs.getString("description"));
        task.setScheduledDate(rs.getDate("scheduled_date").toLocalDate());
        Time startTime = rs.getTime("start_time");
        Time endTime = rs.getTime("end_time");
        task.setStartTime(startTime == null ? null : startTime.toLocalTime());
        task.setEndTime(endTime == null ? null : endTime.toLocalTime());
        task.setEstimatedMinutes(rs.getObject("estimated_minutes", Integer.class));
        task.setPriority(rs.getString("priority"));
        task.setStatus(rs.getString("status"));
        return task;
    }

    private record ItemProgress(Integer estimatedMinutes, int completedMinutes, int startedTasks) {
    }
}
