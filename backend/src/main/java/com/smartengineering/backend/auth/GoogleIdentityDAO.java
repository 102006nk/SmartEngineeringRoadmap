package com.smartengineering.backend.auth;

import com.smartengineering.backend.auth.UserAccountDAO.UserAccount;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class GoogleIdentityDAO {
    private final JdbcTemplate jdbcTemplate;

    public GoogleIdentityDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<UserAccount> findAccountBySubject(String subject) {
        List<UserAccount> accounts = jdbcTemplate.query(
                """
                        SELECT u.user_id, u.name, u.email, u.password_hash, u.role
                        FROM google_identities g
                        JOIN users u ON u.user_id = g.user_id
                        WHERE g.google_sub = ?
                        """,
                (resultSet, rowNumber) -> new UserAccount(
                        resultSet.getLong("user_id"),
                        resultSet.getString("name"),
                        resultSet.getString("email"),
                        resultSet.getString("password_hash"),
                        resultSet.getString("role")),
                subject);
        return accounts.stream().findFirst();
    }

    public Optional<String> findSubjectByUserId(long userId) {
        List<String> subjects = jdbcTemplate.query(
                "SELECT google_sub FROM google_identities WHERE user_id = ?",
                (resultSet, rowNumber) -> resultSet.getString("google_sub"),
                userId);
        return subjects.stream().findFirst();
    }

    public void link(long userId, String subject, String avatarUrl) {
        jdbcTemplate.update(
                """
                        INSERT INTO google_identities
                            (google_sub, user_id, avatar_url)
                        VALUES (?, ?, ?)
                        """,
                subject,
                userId,
                avatarUrl);
    }

    public void updateAvatar(long userId, String avatarUrl) {
        if (avatarUrl != null && !avatarUrl.isBlank()) {
            jdbcTemplate.update(
                    """
                            UPDATE google_identities
                            SET avatar_url = ?
                            WHERE user_id = ?
                            """,
                    avatarUrl,
                    userId);
        }
    }

    public Optional<String> findAvatarByUserId(long userId) {
        List<String> avatars = jdbcTemplate.query(
                "SELECT avatar_url FROM google_identities WHERE user_id = ?",
                (resultSet, rowNumber) ->
                        resultSet.getString("avatar_url"),
                userId);
        return avatars.stream()
                .filter(value -> value != null && !value.isBlank())
                .findFirst();
    }
}
