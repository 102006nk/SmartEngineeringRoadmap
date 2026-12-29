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
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roadmap.security.JwtService;
import com.smartengineering.backend.BackendApplication;

@SpringBootTest(classes = BackendApplication.class)
@ActiveProfiles("roadmap")
@AutoConfigureMockMvc
class WorkflowIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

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
                UPDATE student_profiles
                SET branch_id = 1, semester_id = 5, existing_skills = NULL,
                    daily_study_hours = 2.50
                WHERE user_id = 42
                """);
        jdbcTemplate.update("""
                UPDATE roadmap_items
                SET status = 'PENDING', subject_id = NULL, estimated_minutes = NULL
                WHERE item_id = 1
                """);
        jdbcTemplate.update("""
                UPDATE learning_resources
                SET subject_id = 1, skill_id = 10, resource_type = 'COURSE',
                    difficulty = 'INTERMEDIATE', resource_title = 'Algorithms course',
                    description = 'Algorithm study resource.'
                WHERE resource_id = 1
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
                .andExpect(jsonPath("$.length()").value(5))
                .andReturn();
        JsonNode items = objectMapper.readTree(itemsResponse.getResponse().getContentAsString());
        List<Integer> itemIds = new ArrayList<>();
        int expectedTaskCount = 0;
        for (JsonNode item : items) {
            itemIds.add(item.get("itemId").asInt());
            assertTrue(item.hasNonNull("subjectId"));
            assertTrue(item.get("estimatedMinutes").asInt() > 0);
            expectedTaskCount += (item.get("estimatedMinutes").asInt() + 44) / 45;
        }
        assertEquals(List.of(10, 15, 30, 3, 2), items.findValues("skillId").stream()
                .map(JsonNode::asInt).toList());
        int inProgressItemId = itemIds.get(0);
        mockMvc.perform(put("/api/roadmap-items/" + inProgressItemId
                        + "/status?status=IN_PROGRESS")
                        .header("Authorization", studentToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/study-schedule/generate")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(expectedTaskCount));
        assertEquals(expectedTaskCount,
                count("SELECT COUNT(*) FROM study_tasks WHERE user_id = 42"));
        assertEquals(expectedTaskCount, count("""
                SELECT COUNT(*) FROM study_tasks
                WHERE user_id = 42 AND roadmap_item_id IS NOT NULL
                """));
        assertEquals(0, count("""
                SELECT COUNT(*) FROM (
                    SELECT scheduled_date FROM study_tasks
                    WHERE user_id = 42
                    GROUP BY scheduled_date
                    HAVING SUM(estimated_minutes) > 150
                ) over_limit_days
                """));
        assertEquals(0, count("""
                SELECT COUNT(*) FROM study_tasks first_task
                JOIN study_tasks second_task
                  ON first_task.user_id = second_task.user_id
                 AND first_task.scheduled_date = second_task.scheduled_date
                 AND first_task.task_id < second_task.task_id
                 AND first_task.start_time < second_task.end_time
                 AND second_task.start_time < first_task.end_time
                WHERE first_task.user_id = 42
                """));
        mockMvc.perform(post("/api/study-schedule/generate")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(0));
        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].priority").value("HIGH"));

        List<Integer> tasksForItem = jdbcTemplate.query("""
                SELECT task_id FROM study_tasks
                WHERE roadmap_item_id = ? ORDER BY task_id
                """, (rs, rowNum) -> rs.getInt("task_id"), inProgressItemId);
        for (int index = 0; index < tasksForItem.size(); index++) {
            mockMvc.perform(put("/api/tasks/" + tasksForItem.get(index)
                            + "/status?status=COMPLETED")
                            .header("Authorization", studentToken))
                    .andExpect(status().isOk());
            if (index == 0) {
                assertEquals("IN_PROGRESS", jdbcTemplate.queryForObject(
                        "SELECT status FROM roadmap_items WHERE item_id = ?",
                        String.class, inProgressItemId));
            }
        }
        assertEquals("COMPLETED", jdbcTemplate.queryForObject(
                "SELECT status FROM roadmap_items WHERE item_id = ?",
                String.class, inProgressItemId));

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
        mockMvc.perform(get("/api/resource-progress/bookmarks")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/resource-progress")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].completionStatus").value("COMPLETED"));

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Student"))
                .andExpect(jsonPath("$.completedTasks").value(tasksForItem.size()))
                .andExpect(jsonPath("$.completedRoadmapItems").value(1))
                .andExpect(jsonPath("$.totalRoadmapItems").value(5))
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
                .andExpect(jsonPath("$.length()").value(5));
        assertEquals(0, jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM roadmap_items
                WHERE roadmap_id = ? AND skill_id = 10
                """, Integer.class, roadmapId));
    }

    @Test
    void excludesSkillsListedAsExistingInTheStudentProfile() throws Exception {
        jdbcTemplate.update("""
                UPDATE student_profiles
                SET existing_skills = 'SQL' WHERE user_id = 42
                """);

        MvcResult generated = generateRoadmap(1);
        int roadmapId = objectMapper.readTree(generated.getResponse().getContentAsString())
                .get("roadmapId").asInt();

        mockMvc.perform(get("/api/roadmaps/" + roadmapId + "/items")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));
        assertEquals(0, jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM roadmap_items
                WHERE roadmap_id = ? AND skill_id = 2
                """, Integer.class, roadmapId));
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
                assertTrue(roadmap.get("description").asText()
                        .contains("based on its associated skills"));
            }
        }
    }

    @Test
    void roadmapGenerationExplainsWhenProfileHasNoMatchingSubjects() throws Exception {
        jdbcTemplate.update("""
                UPDATE student_profiles
                SET branch_id = 1, semester_id = 6
                WHERE user_id = 42
                """);

        mockMvc.perform(post("/api/roadmaps")
                        .header("Authorization", studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"careerId\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString(
                                "No subjects are configured for your profile branch and semester")));
    }

    @Test
    void repeatedGenerationForTheSameCareerReusesTheActiveRoadmap() throws Exception {
        MvcResult first = generateRoadmap(1);
        MvcResult second = generateRoadmap(1);

        int firstRoadmapId = objectMapper.readTree(first.getResponse().getContentAsString())
                .get("roadmapId").asInt();
        int secondRoadmapId = objectMapper.readTree(second.getResponse().getContentAsString())
                .get("roadmapId").asInt();
        assertEquals(firstRoadmapId, secondRoadmapId);
        assertEquals(1, count("""
                SELECT COUNT(*) FROM roadmaps
                WHERE user_id = 42 AND status = 'ACTIVE'
                """));
    }

    @Test
    void reusesPausedRoadmapAndPreservesCompletedItems() throws Exception {
        MvcResult first = generateRoadmap(1);
        int roadmapId = objectMapper.readTree(first.getResponse().getContentAsString())
                .get("roadmapId").asInt();
        jdbcTemplate.update("""
                UPDATE roadmap_items SET status = 'COMPLETED'
                WHERE roadmap_id = ? AND sequence_order = 1
                """, roadmapId);

        generateRoadmap(2);
        MvcResult resumed = generateRoadmap(1);

        assertEquals(roadmapId, objectMapper.readTree(
                resumed.getResponse().getContentAsString()).get("roadmapId").asInt());
        assertEquals("ACTIVE", jdbcTemplate.queryForObject(
                "SELECT status FROM roadmaps WHERE roadmap_id = ?", String.class, roadmapId));
        assertEquals("COMPLETED", jdbcTemplate.queryForObject("""
                SELECT status FROM roadmap_items
                WHERE roadmap_id = ? AND sequence_order = 1
                """, String.class, roadmapId));
        assertEquals(1, count("""
                SELECT COUNT(*) FROM roadmaps
                WHERE user_id = 42 AND LOWER(career_path) = 'software engineer'
                """));
    }

    @Test
    @Transactional
    void explainsWhenCareerHasNoSkillAssociations() throws Exception {
        jdbcTemplate.update("""
                INSERT INTO careers (career_id, career_name, description)
                VALUES (999, 'Unmapped Career', 'No configured mappings.')
                """);

        mockMvc.perform(post("/api/roadmaps")
                .header("Authorization", studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"careerId\":999}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString(
                                "Ask an administrator to map skills")));
    }

    @Test
    void generatedItemsOnlyUseTheStudentsCurrentBranchAndSemesterSubjects() throws Exception {
        mockMvc.perform(put("/api/profile")
                        .header("Authorization", studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"branchId":2,"semesterId":6,"interests":"design",
                                 "existingSkills":"","careerGoal":"Software Engineer",
                                 "dailyStudyHours":1.00}
                                """))
                .andExpect(status().isOk());

        MvcResult generated = generateRoadmap(1);
        int roadmapId = objectMapper.readTree(generated.getResponse().getContentAsString())
                .get("roadmapId").asInt();
        mockMvc.perform(get("/api/roadmaps/" + roadmapId + "/items")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subjectId").value(4))
                .andExpect(jsonPath("$[1].subjectId").value(4))
                .andExpect(jsonPath("$[0].estimatedMinutes").value(225))
                .andExpect(jsonPath("$[1].estimatedMinutes").value(225));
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

    private MvcResult generateRoadmap(int careerId) throws Exception {
        return mockMvc.perform(post("/api/roadmaps")
                        .header("Authorization", studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"careerId\":" + careerId + "}"))
                .andExpect(status().isCreated())
                .andReturn();
    }

    private int count(String sql) {
        Integer result = jdbcTemplate.queryForObject(sql, Integer.class);
        return result == null ? 0 : result;
    }
}
