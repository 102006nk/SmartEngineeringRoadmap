package com.smartengineering.backend.career.dao;

import com.smartengineering.backend.career.model.Career;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@org.springframework.context.annotation.Profile("!roadmap")
public class CareerDAO {

    private static final String FIND_ALL_CAREERS = """
            SELECT career_id, career_name, description
            FROM careers
            ORDER BY career_name
            """;

    private final JdbcTemplate jdbcTemplate;

    public CareerDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Career> findAll() {
        return jdbcTemplate.query(
                FIND_ALL_CAREERS,
                (resultSet, rowNumber) -> new Career(
                        resultSet.getInt("career_id"),
                        resultSet.getString("career_name"),
                        resultSet.getString("description")
                )
        );
    }
}
