package com.smartengineering.backend.auth;

import java.sql.Statement;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
@org.springframework.context.annotation.Profile("!roadmap")
public class UserAccountDAO {

    private final JdbcTemplate jdbcTemplate;

    public UserAccountDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<UserAccount> findByEmail(String email) {
        return jdbcTemplate.query(
                        """
                                SELECT user_id, name, email, password_hash, role
                                FROM users
                                WHERE email = ?
                                """,
                        (resultSet, rowNumber) -> new UserAccount(
                                resultSet.getLong("user_id"),
                                resultSet.getString("name"),
                                resultSet.getString("email"),
                                resultSet.getString("password_hash"),
                                resultSet.getString("role")
                        ),
                        email
                )
                .stream()
                .findFirst();
    }

    public Optional<UserAccount> findByUserId(long userId) {
        return jdbcTemplate.query(
                        """
                                SELECT user_id, name, email, password_hash, role
                                FROM users
                                WHERE user_id = ?
                                """,
                        (resultSet, rowNumber) -> new UserAccount(
                                resultSet.getLong("user_id"),
                                resultSet.getString("name"),
                                resultSet.getString("email"),
                                resultSet.getString("password_hash"),
                                resultSet.getString("role")),
                        userId)
                .stream()
                .findFirst();
    }

    boolean existsByEmail(String email) {
        Boolean exists = jdbcTemplate.queryForObject(
                """
                        SELECT EXISTS (
                            SELECT 1
                            FROM users
                            WHERE email = ?
                        )
                        """,
                Boolean.class,
                email
        );
        return Boolean.TRUE.equals(exists);
    }

    void insertAdmin(
            String name,
            String email,
            String passwordHash) {
        jdbcTemplate.update(
                """
                        INSERT INTO users (name, email, password_hash, role)
                        VALUES (?, ?, ?, 'ADMIN')
                        """,
                name,
                email,
                passwordHash
        );
    }

    public UserAccount insert(
            String name,
            String email,
            String passwordHash) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(
                    """
                            INSERT INTO users (name, email, password_hash)
                            VALUES (?, ?, ?)
                            """,
                    Statement.RETURN_GENERATED_KEYS
            );
            statement.setString(1, name);
            statement.setString(2, email);
            statement.setString(3, passwordHash);
            return statement;
        }, keyHolder);

        Number generatedId = generatedKey(keyHolder);
        if (generatedId == null) {
            throw new IllegalStateException(
                    "The database did not return a user ID."
            );
        }
        return findByEmail(email).orElseThrow(() -> new IllegalStateException(
                "The registered account could not be loaded."
        ));
    }

    private static Number generatedKey(KeyHolder keyHolder) {
        if (keyHolder.getKeys() != null) {
            for (Object value : keyHolder.getKeys().values()) {
                if (value instanceof Number number) {
                    return number;
                }
            }
        }
        for (java.util.Map<String, Object> keys : keyHolder.getKeyList()) {
            for (Object value : keys.values()) {
                if (value instanceof Number number) {
                    return number;
                }
            }
        }
        return null;
    }

    public record UserAccount(
            long userId,
            String name,
            String email,
            String passwordHash,
            String role
    ) {
    }
}
