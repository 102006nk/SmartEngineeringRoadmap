package com.roadmap.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import com.roadmap.model.StudyTask;

class StudyTaskDAOTest {
    private JdbcTemplate jdbcTemplate;
    private StudyTaskDAO studyTaskDAO;

    @BeforeEach
    void setUp() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:tasks;MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("DROP TABLE IF EXISTS roadmaps");
        jdbcTemplate.execute("""
                CREATE TABLE roadmaps (
                    roadmap_id INTEGER PRIMARY KEY,
                    user_id INTEGER NOT NULL
                )
                """);
        jdbcTemplate.update("INSERT INTO roadmaps (roadmap_id, user_id) VALUES (6, 11)");
        jdbcTemplate.execute("DROP TABLE IF EXISTS roadmap_items");
        jdbcTemplate.execute("""
                CREATE TABLE roadmap_items (
                    item_id INTEGER PRIMARY KEY,
                    roadmap_id INTEGER NOT NULL,
                    estimated_minutes INTEGER,
                    status VARCHAR(20) NOT NULL
                )
                """);
        jdbcTemplate.execute("DROP TABLE IF EXISTS study_tasks");
        jdbcTemplate.execute("""
                CREATE TABLE study_tasks (
                    task_id INTEGER AUTO_INCREMENT PRIMARY KEY,
                    user_id INTEGER NOT NULL,
                    roadmap_id INTEGER NOT NULL,
                    roadmap_item_id INTEGER,
                    subject_id INTEGER,
                    task_title VARCHAR(150) NOT NULL,
                    description CLOB,
                    scheduled_date DATE NOT NULL,
                    start_time TIME,
                    end_time TIME,
                    estimated_minutes INTEGER,
                    priority VARCHAR(20),
                    status VARCHAR(20),
                    completed_at TIMESTAMP
                )
                """);
        studyTaskDAO = new StudyTaskDAO(jdbcTemplate);
    }

    @Test
    void duplicateDetectionUsesTheRoadmapItemIdentityAcrossDates() {
        StudyTask task = task(11, LocalDate.of(2026, 12, 1), LocalTime.of(9, 0), LocalTime.of(9, 45));
        studyTaskDAO.insert(task);

        assertTrue(studyTaskDAO.existsDuplicate(11, 6, "Review", null, "Review roadmap material"));
        assertFalse(studyTaskDAO.existsDuplicate(11, 6, "Review", 9, "Review roadmap material"));
        assertFalse(studyTaskDAO.existsDuplicate(11, 6, "Review", null, "Different roadmap item"));
    }

    @Test
    void roadmapScheduleLockChecksOwnership() {
        assertTrue(studyTaskDAO.lockRoadmapForSchedule(11, 6));
        assertFalse(studyTaskDAO.lockRoadmapForSchedule(12, 6));
    }

    @Test
    void statusUpdateRequiresMatchingTaskOwnerAndReadsAreOrderedByDateAndTime() {
        StudyTask late = task(11, LocalDate.of(2026, 12, 2), LocalTime.of(11, 0), LocalTime.of(11, 45));
        StudyTask early = task(11, LocalDate.of(2026, 12, 1), LocalTime.of(9, 0), LocalTime.of(9, 45));
        StudyTask middle = task(11, LocalDate.of(2026, 12, 1), LocalTime.of(10, 0), LocalTime.of(10, 45));
        studyTaskDAO.insert(late);
        studyTaskDAO.insert(early);
        studyTaskDAO.insert(middle);

        List<StudyTask> tasks = studyTaskDAO.findByUserId(11);
        assertEquals(List.of("Review", "Review", "Review"),
                tasks.stream().map(StudyTask::getTaskTitle).toList());
        assertEquals(List.of(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1),
                        LocalDate.of(2026, 12, 2)),
                tasks.stream().map(StudyTask::getScheduledDate).toList());
        assertEquals(List.of(LocalTime.of(9, 0), LocalTime.of(10, 0), LocalTime.of(11, 0)),
                tasks.stream().map(StudyTask::getStartTime).toList());

        int taskId = jdbcTemplate.queryForObject(
                "SELECT task_id FROM study_tasks WHERE user_id = ? AND scheduled_date = ? AND start_time = ?",
                Integer.class, 11, java.sql.Date.valueOf(early.getScheduledDate()),
                java.sql.Time.valueOf(early.getStartTime()));
        assertFalse(studyTaskDAO.updateStatus(taskId, 12, "COMPLETED"));
        assertTrue(studyTaskDAO.updateStatus(taskId, 11, "COMPLETED"));
        assertEquals("COMPLETED", studyTaskDAO.findByUserId(11).get(0).getStatus());
    }

    @Test
    void roadmapItemCompletesOnlyAfterAllRequiredTaskMinutesAreComplete() {
        jdbcTemplate.update("""
                INSERT INTO roadmap_items (item_id, roadmap_id, estimated_minutes, status)
                VALUES (7, 6, 90, 'PENDING')
                """);
        StudyTask first = task(
                11, LocalDate.of(2026, 12, 1), LocalTime.of(9, 0), LocalTime.of(9, 0).plusMinutes(45));
        StudyTask second = task(
                11, LocalDate.of(2026, 12, 2), LocalTime.of(9, 0), LocalTime.of(9, 0).plusMinutes(45));
        first.setRoadmapItemId(7);
        second.setRoadmapItemId(7);
        studyTaskDAO.insert(first);
        studyTaskDAO.insert(second);
        List<Integer> taskIds = jdbcTemplate.query(
                "SELECT task_id FROM study_tasks WHERE roadmap_item_id = ? ORDER BY task_id",
                (rs, rowNum) -> rs.getInt("task_id"), 7);

        assertTrue(studyTaskDAO.updateStatus(taskIds.get(0), 11, "COMPLETED"));
        studyTaskDAO.synchronizeRoadmapItemStatus(7, 11);
        assertEquals("IN_PROGRESS", jdbcTemplate.queryForObject(
                "SELECT status FROM roadmap_items WHERE item_id = 7", String.class));

        assertTrue(studyTaskDAO.updateStatus(taskIds.get(1), 11, "COMPLETED"));
        studyTaskDAO.synchronizeRoadmapItemStatus(7, 11);
        assertEquals("COMPLETED", jdbcTemplate.queryForObject(
                "SELECT status FROM roadmap_items WHERE item_id = 7", String.class));

        studyTaskDAO.updateStatus(taskIds.get(0), 11, "PENDING");
        studyTaskDAO.synchronizeRoadmapItemStatus(7, 11);
        assertEquals("IN_PROGRESS", jdbcTemplate.queryForObject(
                "SELECT status FROM roadmap_items WHERE item_id = 7", String.class));
    }

    private StudyTask task(int userId, LocalDate date, LocalTime start, LocalTime end) {
        StudyTask task = new StudyTask();
        task.setUserId(userId);
        task.setRoadmapId(6);
        task.setTaskTitle("Review");
        task.setDescription("Review roadmap material");
        task.setScheduledDate(date);
        task.setStartTime(start);
        task.setEndTime(end);
        task.setEstimatedMinutes(45);
        task.setPriority("MEDIUM");
        task.setStatus("PENDING");
        return task;
    }
}
