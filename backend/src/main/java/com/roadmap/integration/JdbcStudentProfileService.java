package com.roadmap.integration;

import java.math.BigDecimal;
import java.util.List;
import java.util.OptionalInt;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.dao.SubjectDAO;
import com.roadmap.model.Subject;

@Service
@org.springframework.context.annotation.Profile("roadmap")
public class JdbcStudentProfileService implements StudentProfileService {
    private final JdbcTemplate jdbcTemplate;
    private final SubjectDAO subjectDAO;
    private final ObjectProvider<AuthenticatedStudentIdProvider> authenticatedStudentIdProvider;

    public JdbcStudentProfileService(
            JdbcTemplate jdbcTemplate,
            SubjectDAO subjectDAO,
            ObjectProvider<AuthenticatedStudentIdProvider> authenticatedStudentIdProvider) {
        this.jdbcTemplate = jdbcTemplate;
        this.subjectDAO = subjectDAO;
        this.authenticatedStudentIdProvider = authenticatedStudentIdProvider;
    }

    @Override
    public StudentProfile getStudentProfile() {
        int userId = currentUserId();
        List<StudentProfile> profiles = jdbcTemplate.query("""
                SELECT user_id, branch_id, semester_id, daily_study_hours
                FROM student_profiles
                WHERE user_id = ?
                """, (rs, rowNum) -> new StudentProfile(
                rs.getInt("user_id"),
                rs.getObject("branch_id", Integer.class),
                rs.getObject("semester_id", Integer.class),
                rs.getBigDecimal("daily_study_hours")), userId);
        return profiles.isEmpty() ? null : profiles.get(0);
    }

    @Override
    public BigDecimal getDailyStudyHours() {
        int userId = currentUserId();
        List<BigDecimal> hours = jdbcTemplate.query("""
                SELECT daily_study_hours
                FROM student_profiles
                WHERE user_id = ?
                """, (rs, rowNum) -> rs.getBigDecimal("daily_study_hours"), userId);
        return hours.isEmpty() ? null : hours.get(0);
    }

    @Override
    public List<Subject> getStudentSubjects() {
        StudentProfile profile = getStudentProfile();
        if (profile == null || profile.branchId() == null || profile.semesterId() == null) {
            return List.of();
        }
        return subjectDAO.findByBranchAndSemester(profile.branchId(), profile.semesterId());
    }

    private int currentUserId() {
        AuthenticatedStudentIdProvider provider = authenticatedStudentIdProvider.getIfAvailable();
        if (provider == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The authentication module has not registered an AuthenticatedStudentIdProvider");
        }
        OptionalInt userId = provider.getCurrentStudentId();
        if (userId.isEmpty() || userId.getAsInt() <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "An authenticated student identity is required");
        }
        return userId.getAsInt();
    }
}
