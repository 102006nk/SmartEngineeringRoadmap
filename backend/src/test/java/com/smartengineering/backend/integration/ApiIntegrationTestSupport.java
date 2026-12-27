package com.smartengineering.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.backend.auth.SessionTokenService;

import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

abstract class ApiIntegrationTestSupport {

    protected static final String TEST_PASSWORD = "Journey!TestPassword2026";

    @LocalServerPort
    protected int port;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    private SessionTokenService sessionTokenService;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final List<Long> userIds = new ArrayList<>();
    private final List<Long> resourceIds = new ArrayList<>();
    private final List<Long> careerIds = new ArrayList<>();
    private final List<Long> skillIds = new ArrayList<>();
    private final List<String> tokens = new ArrayList<>();

    protected Account registerAccount() throws Exception {
        String email = "integration-" + UUID.randomUUID() + "@example.invalid";
        String body = objectMapper.writeValueAsString(Map.of(
                "name", "Integration Test",
                "email", email,
                "password", TEST_PASSWORD
        ));
        HttpResponse<String> response = send(
                null,
                "POST",
                "/api/auth/register",
                body
        );
        assertEquals(201, response.statusCode());

        JsonNode responseBody = readJson(response.body());
        long userId = responseBody.path("user").path("userId").asLong();
        String token = responseBody.path("accessToken").asText();
        assertTrue(userId > 0);
        assertFalse(token.isBlank());
        userIds.add(userId);
        tokens.add(token);
        return new Account(userId, email, TEST_PASSWORD, token);
    }

    protected Account login(Account account) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "email", account.email(),
                "password", account.password()
        ));
        HttpResponse<String> response = send(
                null,
                "POST",
                "/api/auth/login",
                body
        );
        assertEquals(200, response.statusCode());
        JsonNode responseBody = readJson(response.body());
        assertEquals(
                account.userId(),
                responseBody.path("user").path("userId").asLong()
        );
        String token = responseBody.path("accessToken").asText();
        assertFalse(token.isBlank());
        tokens.add(token);
        return new Account(
                account.userId(),
                account.email(),
                account.password(),
                token
        );
    }

    protected HttpResponse<String> send(
            String token,
            String method,
            String path,
            String body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json");
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            request.header("Content-Type", "application/json")
                    .method(
                            method,
                            HttpRequest.BodyPublishers.ofString(body)
                    );
        }
        return httpClient.send(
                request.build(),
                HttpResponse.BodyHandlers.ofString()
        );
    }

    protected JsonNode readJson(String value) throws IOException {
        return objectMapper.readTree(value);
    }

    protected long createCareer(String name, String description) {
        return insertId(
                "CAREER_ID",
                "INSERT INTO careers (career_name, description) VALUES (?, ?)",
                name,
                description
        );
    }

    protected long createRoadmap(long userId, String title) {
        return insertId(
                "ROADMAP_ID",
                "INSERT INTO roadmaps (user_id, roadmap_title) VALUES (?, ?)",
                userId,
                title
        );
    }

    protected long createResource(
            String title,
            String type,
            String url) {
        return insertId(
                "RESOURCE_ID",
                """
                        INSERT INTO learning_resources
                            (resource_title, resource_type, resource_url,
                             description, difficulty)
                        VALUES (?, ?, ?, 'Integration test resource',
                                'BEGINNER')
                        """,
                title,
                type,
                url
        );
    }

    protected long createStudyTask(
            long userId,
            long roadmapId,
            String title) {
        return jdbcTemplate.update(
                """
                        INSERT INTO study_tasks
                            (user_id, roadmap_id, task_title, scheduled_date,
                             status)
                        VALUES (?, ?, ?, CURRENT_DATE, 'COMPLETED')
                        """,
                userId,
                roadmapId,
                title
        );
    }

    protected void trackResource(long resourceId) {
        resourceIds.add(resourceId);
    }

    protected void trackCareer(long careerId) {
        careerIds.add(careerId);
    }

    protected void trackSkill(long skillId) {
        skillIds.add(skillId);
    }

    private long insertId(
            String generatedKeyColumn,
            String sql,
            Object... values) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(
                    sql,
                    new String[]{generatedKeyColumn}
            );
            for (int index = 0; index < values.length; index++) {
                statement.setObject(index + 1, values[index]);
            }
            return statement;
        }, keyHolder);
        Number id = keyHolder.getKey();
        if (id == null) {
            throw new AssertionError("The test record ID was not generated.");
        }
        return id.longValue();
    }

    @AfterEach
    void cleanUpTestData() {
        for (Long userId : userIds) {
            jdbcTemplate.update(
                    "DELETE FROM student_resource_progress WHERE user_id = ?",
                    userId
            );
            jdbcTemplate.update(
                    "DELETE FROM study_schedules WHERE user_id = ?",
                    userId
            );
            jdbcTemplate.update(
                    "DELETE FROM study_tasks WHERE user_id = ?",
                    userId
            );
            jdbcTemplate.update(
                    "DELETE FROM student_skills WHERE user_id = ?",
                    userId
            );
            jdbcTemplate.update(
                    "DELETE FROM student_profiles WHERE user_id = ?",
                    userId
            );
            jdbcTemplate.update(
                    """
                            DELETE FROM roadmap_items
                            WHERE roadmap_id IN (
                                SELECT roadmap_id FROM roadmaps WHERE user_id = ?
                            )
                            """,
                    userId
            );
            jdbcTemplate.update(
                    "DELETE FROM roadmaps WHERE user_id = ?",
                    userId
            );
            jdbcTemplate.update(
                    "DELETE FROM users WHERE user_id = ?",
                    userId
            );
        }
        for (Long resourceId : resourceIds) {
            jdbcTemplate.update(
                    "DELETE FROM student_resource_progress WHERE resource_id = ?",
                    resourceId
            );
            jdbcTemplate.update(
                    "DELETE FROM learning_resources WHERE resource_id = ?",
                    resourceId
            );
        }
        for (Long careerId : careerIds) {
            jdbcTemplate.update(
                    "DELETE FROM career_skills WHERE career_id = ?",
                    careerId
            );
            jdbcTemplate.update(
                    "DELETE FROM careers WHERE career_id = ?",
                    careerId
            );
        }
        for (Long skillId : skillIds) {
            jdbcTemplate.update(
                    "DELETE FROM career_skills WHERE skill_id = ?",
                    skillId
            );
            jdbcTemplate.update(
                    """
                            DELETE FROM student_resource_progress
                            WHERE resource_id IN (
                                SELECT resource_id FROM learning_resources
                                WHERE skill_id = ?
                            )
                            """,
                    skillId
            );
            jdbcTemplate.update(
                    "DELETE FROM learning_resources WHERE skill_id = ?",
                    skillId
            );
            jdbcTemplate.update(
                    "DELETE FROM roadmap_items WHERE skill_id = ?",
                    skillId
            );
            jdbcTemplate.update(
                    "DELETE FROM student_skills WHERE skill_id = ?",
                    skillId
            );
            jdbcTemplate.update(
                    "DELETE FROM skills WHERE skill_id = ?",
                    skillId
            );
        }
        tokens.forEach(sessionTokenService::revoke);
    }

    protected record Account(
            long userId,
            String email,
            String password,
            String token) {
    }
}
