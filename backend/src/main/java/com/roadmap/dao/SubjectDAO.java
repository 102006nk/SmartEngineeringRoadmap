package com.roadmap.dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.roadmap.model.Subject;

@Repository
public class SubjectDAO {
    private final JdbcTemplate jdbcTemplate;

    public SubjectDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Subject> findByBranchAndSemester(int branchId, int semesterId) {
        String sql = """
                SELECT subject_id, branch_id, semester_id, subject_code, subject_name, credits, description
                FROM branch_semester_subjects
                WHERE branch_id = ? AND semester_id = ?
                ORDER BY subject_name
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> mapSubject(rs), branchId, semesterId);
    }

    private Subject mapSubject(ResultSet rs) throws SQLException {
        Subject subject = new Subject();
        subject.setSubjectId(rs.getInt("subject_id"));
        subject.setBranchId(rs.getObject("branch_id", Integer.class));
        subject.setSemesterId(rs.getObject("semester_id", Integer.class));
        subject.setSubjectCode(rs.getString("subject_code"));
        subject.setSubjectName(rs.getString("subject_name"));
        subject.setCredits(rs.getObject("credits", Integer.class));
        subject.setDescription(rs.getString("description"));
        return subject;
    }
}
