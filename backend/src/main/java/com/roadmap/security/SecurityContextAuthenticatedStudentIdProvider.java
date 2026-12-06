package com.roadmap.security;

import java.util.List;
import java.util.OptionalInt;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.roadmap.integration.AuthenticatedStudentIdProvider;

@Component
@org.springframework.context.annotation.Profile("roadmap")
public class SecurityContextAuthenticatedStudentIdProvider
        implements AuthenticatedStudentIdProvider {
    private final JdbcTemplate jdbcTemplate;
    private final AuthenticatedUserIdProvider userIdProvider;

    public SecurityContextAuthenticatedStudentIdProvider(
            JdbcTemplate jdbcTemplate,
            AuthenticatedUserIdProvider userIdProvider) {
        this.jdbcTemplate = jdbcTemplate;
        this.userIdProvider = userIdProvider;
    }

    @Override
    public OptionalInt getCurrentStudentId() {
        int userId = userIdProvider.getAuthenticatedUserId();
        List<Integer> profileUserIds = jdbcTemplate.query(
                "SELECT user_id FROM student_profiles WHERE user_id = ?",
                (rs, rowNum) -> rs.getInt("user_id"),
                userId);
        return profileUserIds.isEmpty()
                ? OptionalInt.empty()
                : OptionalInt.of(profileUserIds.get(0));
    }
}
