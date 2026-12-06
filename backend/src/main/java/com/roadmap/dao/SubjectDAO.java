package com.roadmap.dao;

import com.roadmap.model.Subject;
import com.roadmap.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@org.springframework.context.annotation.Profile("roadmap")
public class SubjectDAO {
    private static final String SUBJECT_COLUMNS =
            "subject_id, branch_id, semester_id, subject_code, subject_name, credits, description";

    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public SubjectDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public SubjectDAO() {
        this.jdbcTemplate = null;
    }

    public List<Subject> getSubjectsByBranchAndSemester(int branchId, int semesterId)
            throws SQLException {
        String sql = "SELECT " + SUBJECT_COLUMNS
                + " FROM branch_semester_subjects WHERE branch_id = ? AND semester_id = ?"
                + " ORDER BY subject_name";
        List<Subject> subjects = new ArrayList<>();

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, branchId);
            statement.setInt(2, semesterId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    subjects.add(mapSubject(resultSet));
                }
            }
        }
        return subjects;
    }

    public Subject getSubjectById(int subjectId) throws SQLException {
        String sql = "SELECT " + SUBJECT_COLUMNS
                + " FROM branch_semester_subjects WHERE subject_id = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, subjectId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? mapSubject(resultSet) : null;
            }
        }
    }

    public List<Subject> findByBranchAndSemester(int branchId, int semesterId) {
        if (jdbcTemplate == null) {
            throw new IllegalStateException("JdbcTemplate is required for repository queries");
        }
        String sql = "SELECT " + SUBJECT_COLUMNS
                + " FROM branch_semester_subjects WHERE branch_id = ? AND semester_id = ?"
                + " ORDER BY subject_name";
        return jdbcTemplate.query(sql, (resultSet, rowNum) -> mapSubject(resultSet),
                branchId, semesterId);
    }

    private Subject mapSubject(ResultSet resultSet) throws SQLException {
        Subject subject = new Subject();
        subject.setSubjectId(resultSet.getInt("subject_id"));
        subject.setBranchId(resultSet.getInt("branch_id"));
        subject.setSemesterId(resultSet.getInt("semester_id"));
        subject.setSubjectCode(resultSet.getString("subject_code"));
        subject.setSubjectName(resultSet.getString("subject_name"));
        subject.setCredits(resultSet.getBigDecimal("credits"));
        subject.setDescription(resultSet.getString("description"));
        return subject;
    }
}
