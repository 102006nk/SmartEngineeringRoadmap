package com.smartengineering.backend.admin.dashboard.dao;

import com.smartengineering.backend.admin.dashboard.model.AdminOverviewDTO;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@org.springframework.context.annotation.Profile("!roadmap")
public class AdminDashboardDAO {

    private static final String FIND_OVERVIEW = """
            SELECT
                (SELECT COUNT(*) FROM users) AS total_users,
                (SELECT COUNT(*) FROM branches) AS total_branches,
                (SELECT COUNT(*) FROM semesters) AS total_semesters,
                (SELECT COUNT(*) FROM branch_semester_subjects)
                    AS total_subjects,
                (SELECT COUNT(*) FROM careers) AS total_career_paths,
                (SELECT COUNT(*) FROM skills) AS total_skills,
                (SELECT COUNT(*) FROM learning_resources)
                    AS total_learning_resources
            """;

    private final JdbcTemplate jdbcTemplate;

    public AdminDashboardDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public AdminOverviewDTO findOverview() {
        return jdbcTemplate.queryForObject(
                FIND_OVERVIEW,
                (resultSet, rowNumber) -> new AdminOverviewDTO(
                        resultSet.getLong("total_users"),
                        resultSet.getLong("total_branches"),
                        resultSet.getLong("total_semesters"),
                        resultSet.getLong("total_subjects"),
                        resultSet.getLong("total_career_paths"),
                        resultSet.getLong("total_skills"),
                        resultSet.getLong("total_learning_resources")
                )
        );
    }
}
