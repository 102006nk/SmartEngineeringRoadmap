package com.roadmap.dao;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.roadmap.model.StudentResourceProgress;

@Repository
public class StudentResourceProgressDAO {
    private final JdbcTemplate jdbcTemplate;

    public StudentResourceProgressDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void upsert(int userId, int resourceId, Boolean bookmarked, String completionStatus) {
        String sql = """
                INSERT INTO student_resource_progress
                    (user_id, resource_id, is_bookmarked, completion_status, last_accessed)
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    is_bookmarked = COALESCE(VALUES(is_bookmarked), is_bookmarked),
                    completion_status = COALESCE(VALUES(completion_status), completion_status),
                    last_accessed = VALUES(last_accessed)
                """;
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update(sql, userId, resourceId,
                bookmarked,
                completionStatus,
                Timestamp.valueOf(now));
    }

    public List<StudentResourceProgress> findByUserId(int userId) {
        String sql = """
                SELECT progress_id, user_id, resource_id, is_bookmarked,
                       completion_status, last_accessed
                FROM student_resource_progress
                WHERE user_id = ?
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> mapProgress(rs), userId);
    }

    public List<StudentResourceProgress> findBookmarkedByUserId(int userId) {
        String sql = """
                SELECT progress_id, user_id, resource_id, is_bookmarked,
                       completion_status, last_accessed
                FROM student_resource_progress
                WHERE user_id = ? AND is_bookmarked = TRUE
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> mapProgress(rs), userId);
    }

    public int countCompletedByUserId(int userId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM student_resource_progress WHERE user_id = ? AND completion_status = 'COMPLETED'",
                Integer.class, userId);
        return count == null ? 0 : count;
    }

    private StudentResourceProgress mapProgress(java.sql.ResultSet rs) throws java.sql.SQLException {
        StudentResourceProgress progress = new StudentResourceProgress();
        progress.setProgressId(rs.getInt("progress_id"));
        progress.setUserId(rs.getInt("user_id"));
        progress.setResourceId(rs.getInt("resource_id"));
        progress.setBookmarked(rs.getBoolean("is_bookmarked"));
        progress.setCompletionStatus(rs.getString("completion_status"));
        Timestamp timestamp = rs.getTimestamp("last_accessed");
        progress.setLastAccessed(timestamp == null ? null : timestamp.toLocalDateTime());
        return progress;
    }
}
