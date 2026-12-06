package com.roadmap.api.auth;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.security.JwtService;
import com.roadmap.util.PasswordUtil;

@Service
@org.springframework.context.annotation.Profile("roadmap")
public class AuthApiService {
    private final JdbcTemplate jdbcTemplate;
    private final JwtService jwtService;

    public AuthApiService(JdbcTemplate jdbcTemplate, JwtService jwtService) {
        this.jdbcTemplate = jdbcTemplate;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest request) {
        String name = request.name() == null ? "" : request.name().trim();
        String email = request.email() == null ? "" : normalizeEmail(request.email());
        if (name.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Name cannot be empty");
        }
        if (email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Email cannot be empty");
        }
        if (request.password() == null || request.password().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Password cannot be empty");
        }
        if (request.password().length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Password must be at least 8 characters");
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Password must not exceed 72 UTF-8 bytes");
        }
        if (emailExists(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Email is already registered");
        }

        KeyHolder keyHolder = new GeneratedKeyHolder();
        try {
            jdbcTemplate.update(connection -> {
                var statement = connection.prepareStatement(
                        "INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, ?)",
                        new String[] {"user_id"});
                statement.setString(1, name);
                statement.setString(2, email);
                statement.setString(3, PasswordUtil.hashPassword(request.password()));
                statement.setString(4, "STUDENT");
                return statement;
            }, keyHolder);
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Email is already registered", exception);
        }

        Number generatedId = keyHolder.getKey();
        if (generatedId == null || generatedId.intValue() <= 0) {
            throw new IllegalStateException("Database did not return the generated user_id");
        }
        int userId = generatedId.intValue();
        return response(userId, name, email, "STUDENT");
    }

    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        List<AuthUser> users = jdbcTemplate.query("""
                SELECT user_id, name, email, password_hash, role
                FROM users
                WHERE email = ?
                """, (rs, rowNum) -> new AuthUser(
                rs.getInt("user_id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getString("role")), email);
        if (users.isEmpty() || !PasswordUtil.verifyPassword(
                request.password(), users.get(0).passwordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Invalid email or password");
        }
        AuthUser user = users.get(0);
        return response(user.userId(), user.name(), user.email(), user.role());
    }

    private boolean emailExists(String email) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE email = ?", Integer.class, email);
        return count != null && count > 0;
    }

    private AuthResponse response(int userId, String name, String email, String role) {
        return new AuthResponse(jwtService.issueToken(userId, email, role),
                userId, name, email, role);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private record AuthUser(
            int userId,
            String name,
            String email,
            String passwordHash,
            String role) {
    }
}
