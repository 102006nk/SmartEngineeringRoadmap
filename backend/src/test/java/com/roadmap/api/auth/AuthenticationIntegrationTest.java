package com.roadmap.api.auth;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roadmap.security.JwtService;
import com.roadmap.util.PasswordUtil;
import com.smartengineering.backend.BackendApplication;

@SpringBootTest(classes = BackendApplication.class)
@AutoConfigureMockMvc
class AuthenticationIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void resetUsersAndUserOwnedData() {
        jdbcTemplate.update("DELETE FROM study_tasks");
        jdbcTemplate.update("DELETE FROM student_resource_progress");
        jdbcTemplate.update("DELETE FROM roadmap_items WHERE roadmap_id <> 7");
        jdbcTemplate.update("DELETE FROM roadmaps WHERE roadmap_id <> 7");
        jdbcTemplate.update("DELETE FROM student_profiles WHERE user_id <> 42");
        jdbcTemplate.update("DELETE FROM users WHERE user_id <> 42");
        jdbcTemplate.update("UPDATE users SET password_hash = ? WHERE user_id = 42",
                PasswordUtil.hashPassword("student-password"));
    }

    @Test
    void registersHashesPasswordAndRejectsDuplicateEmail() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"New Student","email":"new.student@example.test","password":"password-123"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        int userId = response.get("userId").asInt();
        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM users WHERE user_id = ?", String.class, userId);
        assertNotEquals("password-123", passwordHash);
        assertTrue(PasswordUtil.verifyPassword("password-123", passwordHash));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Duplicate","email":"new.student@example.test","password":"password-123"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsBlankNameAndShortPasswordDuringRegistration() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"   ","email":"blank-name@example.test","password":"password-123"}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Valid Name","email":"short-password@example.test","password":"short"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginIssuesJwtAndRejectsInvalidCredentials() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"student42@example.test","password":"student-password"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(42))
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertTrue(jwtService.parseToken(response.get("token").asText()).userId() == 42);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"student42@example.test","password":"wrong-password"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsAnonymousRequestsAndScopesTasksAndBookmarksToAuthenticatedUser()
            throws Exception {
        mockMvc.perform(get("/api/resources"))
                .andExpect(status().isUnauthorized());

        String firstToken = registerAndGetToken("first@example.test");
        String secondToken = registerAndGetToken("second@example.test");
        int firstUserId = userIdFor("first@example.test");
        int secondUserId = userIdFor("second@example.test");
        addProfile(firstUserId);
        addProfile(secondUserId);

        Integer firstProfileId = jdbcTemplate.queryForObject(
                "SELECT profile_id FROM student_profiles WHERE user_id = ?",
                Integer.class, firstUserId);
        assertNotEquals(firstUserId, firstProfileId);

        addTask(firstUserId, 80, "First user's task");
        addTask(firstUserId, 82, "First user's second task");
        addTask(secondUserId, 81, "Second user's task");
        jdbcTemplate.update("""
                INSERT INTO student_resource_progress
                    (user_id, resource_id, is_bookmarked, completion_status)
                VALUES (?, 1, TRUE, 'NOT_STARTED'), (?, 1, FALSE, 'NOT_STARTED')
                """, firstUserId, secondUserId);

        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].userId").value(firstUserId))
                .andExpect(jsonPath("$[0].taskTitle").value("First user's task"));

        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer " + secondToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].userId").value(secondUserId));

        mockMvc.perform(get("/api/study-schedule/upcoming")
                        .header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].userId").value(firstUserId));

        mockMvc.perform(get("/api/study-schedule/upcoming")
                        .header("Authorization", "Bearer " + secondToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].userId").value(secondUserId));

        mockMvc.perform(get("/api/tasks/pending/count")
                        .header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(2));

        mockMvc.perform(get("/api/resources")
                        .header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/resource-progress/bookmarks")
                        .header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/resource-progress/bookmarks")
                        .header("Authorization", "Bearer " + secondToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private String registerAndGetToken(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("Test Student", email, "password-123"))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("token").asText();
    }

    private int userIdFor(String email) {
        return jdbcTemplate.queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Integer.class, email);
    }

    private void addProfile(int userId) {
        jdbcTemplate.update("""
                INSERT INTO student_profiles (user_id, branch_id, semester_id, daily_study_hours)
                VALUES (?, 1, 5, 2.50)
                """, userId);
    }

    private void addTask(int userId, int roadmapId, String title) {
        jdbcTemplate.update("""
                INSERT INTO roadmaps (roadmap_id, user_id, roadmap_title, status)
                VALUES (?, ?, ?, 'ACTIVE')
                """, roadmapId, userId, title + " Roadmap");
        jdbcTemplate.update("""
                INSERT INTO study_tasks
                    (user_id, roadmap_id, subject_id, task_title, scheduled_date, status)
                VALUES (?, ?, 1, ?, ?, 'PENDING')
                """, userId, roadmapId, title, LocalDate.now());
    }
}
