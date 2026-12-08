package com.smartengineering.backend.auth;

import com.smartengineering.backend.auth.UserAccountDAO.UserAccount;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@org.springframework.context.annotation.Profile("!roadmap")
public class GitHubIdentityDAO {
    private final JdbcTemplate jdbcTemplate;

    public GitHubIdentityDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<UserAccount> findAccountBySubject(String subject) {
        List<UserAccount> accounts = jdbcTemplate.query(
                """
                        SELECT u.user_id, u.name, u.email, u.password_hash, u.role
                        FROM github_identities g
                        JOIN users u ON u.user_id = g.user_id
                        WHERE g.github_user_id = ?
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
                "SELECT github_user_id FROM github_identities WHERE user_id = ?",
                (resultSet, rowNumber) ->
                        resultSet.getString("github_user_id"),
                userId);
        return subjects.stream().findFirst();
    }

    public Optional<GitHubConnectionResponse> findConnectionByUserId(
            long userId) {
        List<GitHubConnectionResponse> connections = jdbcTemplate.query(
                """
                        SELECT github_login, email
                        FROM github_identities
                        WHERE user_id = ?
                        """,
                (resultSet, rowNumber) -> new GitHubConnectionResponse(
                        true,
                        resultSet.getString("github_login"),
                        resultSet.getString("email")),
                userId);
        return connections.stream().findFirst();
    }

    public void link(
            long userId,
            String subject,
            String login,
            String email,
            String avatarUrl,
            String encryptedAccessToken) {
        jdbcTemplate.update(
                """
                        INSERT INTO github_identities
                            (github_user_id, user_id, github_login, email,
                             avatar_url, encrypted_access_token)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """,
                subject,
                userId,
                login,
                email,
                avatarUrl,
                encryptedAccessToken);
    }

    public void updateConnectionDetails(
            long userId,
            String login,
            String email,
            String avatarUrl,
            String encryptedToken) {
        jdbcTemplate.update(
                """
                        UPDATE github_identities
                        SET github_login = ?, email = ?, avatar_url = ?,
                            encrypted_access_token = ?
                        WHERE user_id = ?
                        """,
                login,
                email,
                avatarUrl,
                encryptedToken,
                userId);
    }

    public Optional<String> findEncryptedAccessToken(long userId) {
        List<String> tokens = jdbcTemplate.query(
                """
                        SELECT encrypted_access_token
                        FROM github_identities
                        WHERE user_id = ?
                        """,
                (resultSet, rowNumber) ->
                        resultSet.getString("encrypted_access_token"),
                userId);
        return tokens.stream().filter(java.util.Objects::nonNull).findFirst();
    }

    public Optional<String> findAvatarByUserId(long userId) {
        List<String> avatars = jdbcTemplate.query(
                "SELECT avatar_url FROM github_identities WHERE user_id = ?",
                (resultSet, rowNumber) ->
                        resultSet.getString("avatar_url"),
                userId);
        return avatars.stream()
                .filter(value -> value != null && !value.isBlank())
                .findFirst();
    }

    public void unlink(long userId) {
        jdbcTemplate.update(
                "DELETE FROM github_identities WHERE user_id = ?",
                userId);
    }
}
