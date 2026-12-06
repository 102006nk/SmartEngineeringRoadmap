package com.roadmap.api.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roadmap.security.JwtService;
import com.roadmap.util.PasswordUtil;
import com.smartengineering.backend.BackendApplication;

@SpringBootTest(classes = BackendApplication.class)
@ActiveProfiles("roadmap")
@AutoConfigureMockMvc
class AuthenticationIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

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

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Valid Name","email":"not-an-email","password":"password-123"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createsAndUpdatesAProfileForTheAuthenticatedStudent() throws Exception {
        String token = registerAndGetToken("profile.student@example.test");
        int userId = userIdFor("profile.student@example.test");

        mockMvc.perform(put("/api/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"branchId":1,"semesterId":5,"interests":"robotics",
                                 "existingSkills":"C++, Python","careerGoal":"Robotics Engineer",
                                 "dailyStudyHours":1.50}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId))
                .andExpect(jsonPath("$.branchId").value(1))
                .andExpect(jsonPath("$.careerGoal").value("Robotics Engineer"))
                .andExpect(jsonPath("$.dailyStudyHours").value(1.50));

        mockMvc.perform(put("/api/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"branchId":1,"semesterId":6,"interests":"embedded",
                                 "existingSkills":"C","careerGoal":"Embedded Engineer",
                                 "dailyStudyHours":2}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId))
                .andExpect(jsonPath("$.semesterId").value(6))
                .andExpect(jsonPath("$.existingSkills").value("C"))
                .andExpect(jsonPath("$.dailyStudyHours").value(2));

        mockMvc.perform(put("/api/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"branchId":1,"semesterId":5,"interests":"robotics",
                                 "existingSkills":"","careerGoal":"Robotics Engineer",
                                 "dailyStudyHours":0.10}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"branchId":999,"semesterId":5,"interests":"",
                                 "existingSkills":"","careerGoal":"Engineer",
                                 "dailyStudyHours":1.00}
                                """))
                .andExpect(status().isBadRequest());

        assertEquals(6, jdbcTemplate.queryForObject(
                "SELECT semester_id FROM student_profiles WHERE user_id = ?",
                Integer.class, userId));
    }

    @Test
    void authenticatesAdminsAndRestrictsAdminRoutesByRole() throws Exception {
        jdbcTemplate.update("""
                INSERT INTO users (name, email, password_hash, role)
                VALUES (?, ?, ?, 'ADMIN')
                """, "Roadmap Admin", "admin@example.test",
                PasswordUtil.hashPassword("admin-password"));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ADMIN@example.test","password":"admin-password"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn();

        String adminToken = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("token").asText();
        String studentToken = "Bearer " + jwtService.issueToken(
                42, "student42@example.test", "STUDENT");
        String request = "{\"skillId\":1,\"subjectId\":1}";
        mockMvc.perform(put("/api/admin/resources/1/mapping")
                        .header("Authorization", studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/admin/resources/1/mapping")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isNoContent());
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
    void studentJwtCanLoadBranchAndSemesterOptions() throws Exception {
        mockMvc.perform(get("/api/reference/branches"))
                .andExpect(status().isUnauthorized());
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"student42@example.test","password":"student-password"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String token = "Bearer " + objectMapper.readTree(
                login.getResponse().getContentAsString()).get("token").asText();

        MvcResult branches = mockMvc.perform(get("/api/reference/branches")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$..id").value(
                        org.hamcrest.Matchers.containsInAnyOrder(1, 2)))
                .andReturn();
        JsonNode branchOptions = objectMapper.readTree(
                branches.getResponse().getContentAsString());
        assertTrue(java.util.stream.StreamSupport.stream(
                        branchOptions.spliterator(), false)
                .anyMatch(option -> option.get("id").asInt() == 1
                        && option.get("name").asText().equals("Computer Engineering")));

        MvcResult semesters = mockMvc.perform(get("/api/reference/semesters")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$..id").value(
                        org.hamcrest.Matchers.containsInAnyOrder(5, 6)))
                .andReturn();
        JsonNode semesterOptions = objectMapper.readTree(
                semesters.getResponse().getContentAsString());
        assertTrue(java.util.stream.StreamSupport.stream(
                        semesterOptions.spliterator(), false)
                .anyMatch(option -> option.get("id").asInt() == 5
                        && option.get("name").asText().equals("Semester 5")));
    }

    @Test
    void rejectsAnonymousRequestsAndScopesTasksAndBookmarksToAuthenticatedUser()
            throws Exception {
        mockMvc.perform(get("/api/resources"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/resources")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/resources")
                        .header("Authorization", "bEaReR "
                                + jwtService.issueToken(42, "student42@example.test", "STUDENT")))
                .andExpect(status().isOk());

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
