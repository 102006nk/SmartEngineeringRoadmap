package com.roadmap.api.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roadmap.security.JwtService;
import com.smartengineering.backend.BackendApplication;

@SpringBootTest(classes = BackendApplication.class)
@AutoConfigureMockMvc
class WorkflowIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    private String studentToken;

    @BeforeEach
    void resetWorkflowData() {
        studentToken = "Bearer " + jwtService.issueToken(
                42, "student42@example.test", "STUDENT");
        jdbcTemplate.update("DELETE FROM study_tasks");
        jdbcTemplate.update("DELETE FROM student_resource_progress");
        jdbcTemplate.update("DELETE FROM student_skills WHERE user_id = 42");
        jdbcTemplate.update("DELETE FROM roadmap_items WHERE roadmap_id <> 7");
        jdbcTemplate.update("DELETE FROM roadmaps WHERE roadmap_id <> 7");
        jdbcTemplate.update("""
                UPDATE roadmaps SET status = 'ACTIVE' WHERE roadmap_id = 7
                """);
        jdbcTemplate.update("""
                UPDATE roadmap_items
                SET status = 'PENDING', subject_id = NULL, estimated_minutes = NULL
                WHERE item_id = 1
                """);
    }

    @Test
    void completesProfileCareerRoadmapScheduleResourceAndDashboardWorkflow() throws Exception {
        mockMvc.perform(get("/api/profile").header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(42))
                .andExpect(jsonPath("$.profileId").value(org.hamcrest.Matchers.not(42)));

        mockMvc.perform(put("/api/profile")
                        .header("Authorization", studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"branchId":1,"semesterId":5,"interests":"software",
                                 "existingSkills":"Java","careerGoal":"Software Engineer",
                                 "dailyStudyHours":2.50}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(42));
        assertEquals(1, count("SELECT COUNT(*) FROM student_profiles WHERE user_id = 42"));

        mockMvc.perform(get("/api/careers/1/skills")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].skillName").value("Data Structures and Algorithms"));

        MvcResult generated = mockMvc.perform(post("/api/roadmaps")
                        .header("Authorization", studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"careerId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();
        int roadmapId = objectMapper.readTree(generated.getResponse().getContentAsString())
                .get("roadmapId").asInt();

        MvcResult itemsResponse = mockMvc.perform(get("/api/roadmaps/" + roadmapId + "/items")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn();
        JsonNode items = objectMapper.readTree(itemsResponse.getResponse().getContentAsString());
        List<Integer> itemIds = new ArrayList<>();
        for (JsonNode item : items) {
            int itemId = item.get("itemId").asInt();
            itemIds.add(itemId);
            mockMvc.perform(put("/api/roadmap-items/" + itemId + "/configuration")
                            .header("Authorization", studentToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"subjectId":1,"estimatedMinutes":45}
                                    """))
                    .andExpect(status().isNoContent());
        }

        mockMvc.perform(post("/api/study-schedule/generate")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(2));
        assertEquals(2, count("SELECT COUNT(*) FROM study_tasks WHERE user_id = 42"));
        assertEquals(2, count("""
                SELECT COUNT(*) FROM study_tasks
                WHERE user_id = 42 AND subject_id = 1 AND estimated_minutes = 45
                """));
        mockMvc.perform(post("/api/study-schedule/generate")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(0));
        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].priority").value("HIGH"));

        int firstTaskId = jdbcTemplate.queryForObject(
                "SELECT task_id FROM study_tasks WHERE user_id = 42 ORDER BY task_id LIMIT 1",
                Integer.class);
        mockMvc.perform(put("/api/tasks/" + firstTaskId + "/status?status=COMPLETED")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/resources?subjectId=1&skillId=10&difficulty=INTERMEDIATE"
                        + "&type=COURSE&search=Algorithms")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(put("/api/resource-progress/1/bookmark")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/resource-progress/1/status?status=COMPLETED")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Student"))
                .andExpect(jsonPath("$.completedTasks").value(1))
                .andExpect(jsonPath("$.completedResources").value(1))
                .andExpect(jsonPath("$.bookmarkedResources").value(1));

        mockMvc.perform(get("/api/roadmaps/" + roadmapId + "/items")
                        .header("Authorization", otherStudentToken()))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/roadmap-items/" + itemIds.get(0) + "/status?status=COMPLETED")
                        .header("Authorization", otherStudentToken()))
                .andExpect(status().isNotFound());
    }

    @Test
    void excludesCompletedStudentSkillsFromGeneratedRoadmap() throws Exception {
        jdbcTemplate.update("""
                INSERT INTO student_skills (user_id, skill_id, proficiency, learning_status)
                VALUES (42, 10, 'INTERMEDIATE', 'COMPLETED')
                """);

        MvcResult generated = mockMvc.perform(post("/api/roadmaps")
                        .header("Authorization", studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"careerId\":1}"))
                .andExpect(status().isCreated())
                .andReturn();
        int roadmapId = objectMapper.readTree(generated.getResponse().getContentAsString())
                .get("roadmapId").asInt();

        mockMvc.perform(get("/api/roadmaps/" + roadmapId + "/items")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].skillId").value(2));
    }

    @Test
    void generatesRoadmapsForCareerNamesFromTheDatabaseCatalog() throws Exception {
        for (int careerId : List.of(2, 3, 4)) {
            MvcResult generated = mockMvc.perform(post("/api/roadmaps")
                            .header("Authorization", studentToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"careerId\":" + careerId + "}"))
                    .andExpect(status().isCreated())
                    .andReturn();
            JsonNode roadmap = objectMapper.readTree(
                    generated.getResponse().getContentAsString());
            int roadmapId = roadmap.get("roadmapId").asInt();

            mockMvc.perform(get("/api/roadmaps/" + roadmapId + "/items")
                            .header("Authorization", studentToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThan(0)));
            if (careerId == 4) {
                assertTrue(roadmap.get("description").asText().contains("Starter roadmap"));
            }
        }
    }

    @Test
    void restrictsResourceMappingToAdministrators() throws Exception {
        mockMvc.perform(put("/api/admin/resources/1/mapping")
                        .header("Authorization", studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillId\":2,\"subjectId\":1}"))
                .andExpect(status().isForbidden());

        String adminToken = "Bearer " + jwtService.issueToken(
                42, "student42@example.test", "ADMIN");
        mockMvc.perform(put("/api/admin/resources/1/mapping")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillId\":2,\"subjectId\":1}"))
                .andExpect(status().isNoContent());
        assertEquals(2, jdbcTemplate.queryForObject(
                "SELECT skill_id FROM learning_resources WHERE resource_id = 1", Integer.class));
    }

    private String otherStudentToken() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE email = 'other@example.test'", Integer.class);
        if (count == null || count == 0) {
            jdbcTemplate.update("""
                    INSERT INTO users (name, email, password_hash, role)
                    VALUES ('Other Student', 'other@example.test', 'hash', 'STUDENT')
                    """);
        }
        int userId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM users WHERE email = 'other@example.test'", Integer.class);
        return "Bearer " + jwtService.issueToken(userId, "other@example.test", "STUDENT");
    }

    private int count(String sql) {
        Integer result = jdbcTemplate.queryForObject(sql, Integer.class);
        return result == null ? 0 : result;
    }
}
