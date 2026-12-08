package com.smartengineering.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StudentWorkflowIntegrationTests extends ApiIntegrationTestSupport {

    @Test
    void defaultAuthenticationSupportsStudentWorkflowAndIsolatesAccounts()
            throws Exception {
        Account owner = registerAccount();
        Account other = registerAccount();

        assertEquals(
                401,
                send(null, "GET", "/api/profile", null).statusCode()
        );
        assertEquals(
                401,
                send(null, "GET", "/api/reference/branches", null).statusCode()
        );

        HttpResponse<String> branches = send(
                owner.token(),
                "GET",
                "/api/reference/branches",
                null
        );
        HttpResponse<String> semesters = send(
                owner.token(),
                "GET",
                "/api/reference/semesters",
                null
        );
        HttpResponse<String> subjects = send(
                owner.token(),
                "GET",
                "/api/reference/subjects?branchId=1&semesterId=5",
                null
        );
        assertEquals(200, branches.statusCode());
        assertEquals(200, semesters.statusCode());
        assertEquals(200, subjects.statusCode());
        assertTrue(readJson(branches.body()).size() > 0);
        assertTrue(readJson(semesters.body()).size() > 0);
        assertTrue(readJson(subjects.body()).size() > 0);
        assertEquals(
                "CS501",
                readJson(subjects.body()).get(0).path("subjectCode").asText()
        );

        HttpResponse<String> savedProfile = send(
                owner.token(),
                "PUT",
                "/api/profile",
                """
                {
                  "branchId": 1,
                  "semesterId": 5,
                  "interests": "distributed systems",
                  "existingSkills": "",
                  "careerGoal": "Software Engineer",
                  "dailyStudyHours": 2.00
                }
                """
        );
        assertEquals(200, savedProfile.statusCode());
        assertEquals(
                owner.userId(),
                readJson(savedProfile.body()).path("userId").asLong()
        );
        HttpResponse<String> ownerProfile = send(
                owner.token(),
                "GET",
                "/api/profile",
                null
        );
        assertEquals(200, ownerProfile.statusCode());
        assertEquals(
                owner.userId(),
                readJson(ownerProfile.body()).path("userId").asLong()
        );
        HttpResponse<String> otherProfile = send(
                other.token(),
                "GET",
                "/api/profile",
                null
        );
        assertEquals(200, otherProfile.statusCode());
        assertTrue(otherProfile.body().isBlank()
                || "null".equals(otherProfile.body().trim()));

        HttpResponse<String> skills = send(
                owner.token(),
                "GET",
                "/api/careers/1/skills",
                null
        );
        assertEquals(200, skills.statusCode());
        assertTrue(readJson(skills.body()).size() > 0);

        String generationRequest = "{\"careerId\":1}";
        HttpResponse<String> generatedRoadmap = send(
                owner.token(),
                "POST",
                "/api/roadmaps",
                generationRequest
        );
        assertEquals(201, generatedRoadmap.statusCode());
        long roadmapId = readJson(generatedRoadmap.body())
                .path("roadmapId")
                .asLong();
        assertTrue(roadmapId > 0);

        HttpResponse<String> ownerRoadmaps = send(
                owner.token(),
                "GET",
                "/api/roadmaps/user/" + owner.userId(),
                null
        );
        assertEquals(200, ownerRoadmaps.statusCode());
        assertTrue(containsValue(
                readJson(ownerRoadmaps.body()),
                "roadmapId",
                roadmapId
        ));
        JsonNode retrievedRoadmap = readJson(ownerRoadmaps.body()).get(0);
        assertFalse(retrievedRoadmap.path("items").isEmpty());
        int roadmapItemCount = retrievedRoadmap.path("items").size();
        int storedRoadmapCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM roadmaps WHERE user_id = ?",
                Integer.class,
                owner.userId()
        );
        int storedRoadmapItemCount = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*) FROM roadmap_items
                        WHERE roadmap_id = ?
                        """,
                Integer.class,
                roadmapId
        );
        assertEquals(1, storedRoadmapCount);
        assertEquals(roadmapItemCount, storedRoadmapItemCount);

        HttpResponse<String> regeneratedRoadmap = send(
                owner.token(),
                "POST",
                "/api/roadmaps",
                generationRequest
        );
        assertEquals(201, regeneratedRoadmap.statusCode());
        assertEquals(
                roadmapId,
                readJson(regeneratedRoadmap.body()).path("roadmapId").asLong()
        );
        assertEquals(
                1,
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM roadmaps WHERE user_id = ?",
                        Integer.class,
                        owner.userId()
                )
        );
        assertEquals(
                roadmapItemCount,
                jdbcTemplate.queryForObject(
                        """
                                SELECT COUNT(*) FROM roadmap_items
                                WHERE roadmap_id = ?
                                """,
                        Integer.class,
                        roadmapId
                )
        );

        assertEquals(
                404,
                send(
                        other.token(),
                        "GET",
                        "/api/roadmaps/user/" + owner.userId(),
                        null
                ).statusCode()
        );

        HttpResponse<String> generatedTasks = send(
                owner.token(),
                "POST",
                "/api/study-schedule/generate",
                null
        );
        assertEquals(200, generatedTasks.statusCode());
        int generatedTaskCount = Integer.parseInt(
                generatedTasks.body().trim()
        );
        assertTrue(generatedTaskCount > 0);
        HttpResponse<String> ownerTasks = send(
                owner.token(),
                "GET",
                "/api/tasks",
                null
        );
        assertEquals(200, ownerTasks.statusCode());
        JsonNode tasks = readJson(ownerTasks.body());
        assertFalse(tasks.isEmpty());
        JsonNode task = tasks.get(0);
        int taskId = task.path("taskId").asInt();
        assertEquals(owner.userId(), task.path("userId").asLong());

        LocalDate scheduledDate = LocalDate.now().plusMonths(3);
        HttpResponse<String> taskScheduled = send(
                owner.token(),
                "PUT",
                "/api/tasks/" + taskId + "/schedule",
                """
                {"scheduledDate":"%s","startTime":"09:30"}
                """.formatted(scheduledDate)
        );
        assertEquals(
                204,
                taskScheduled.statusCode(),
                taskScheduled.body()
        );
        assertEquals(
                200,
                send(
                        owner.token(),
                        "PUT",
                        "/api/tasks/" + taskId +
                                "/status?status=COMPLETED",
                        null
                ).statusCode()
        );

        HttpResponse<String> otherTasks = send(
                other.token(),
                "GET",
                "/api/tasks",
                null
        );
        assertEquals(200, otherTasks.statusCode());
        assertTrue(readJson(otherTasks.body()).isEmpty());
        assertEquals(
                404,
                send(
                        other.token(),
                        "PUT",
                        "/api/tasks/" + taskId +
                                "/status?status=COMPLETED",
                        null
                ).statusCode()
        );

        long resourceId = createResource(
                "Workflow resource " + UUID.randomUUID(),
                "COURSE",
                "https://example.invalid/workflow"
        );
        trackResource(resourceId);
        String resourcePath = "/api/resources/user/" + owner.userId() +
                "/" + resourceId + "/progress";
        HttpResponse<String> resourceProgress = send(
                owner.token(),
                "PUT",
                resourcePath,
                """
                {"isBookmarked":true,"completionStatus":"COMPLETED"}
                """
        );
        assertEquals(200, resourceProgress.statusCode());
        assertTrue(readJson(resourceProgress.body())
                .path("isBookmarked").asBoolean());
        assertEquals(
                404,
                send(
                        other.token(),
                        "PUT",
                        resourcePath,
                        """
                        {"isBookmarked":false,"completionStatus":"NOT_STARTED"}
                        """
                ).statusCode()
        );
        assertEquals(
                403,
                send(
                        owner.token(),
                        "GET",
                        "/api/admin/dashboard/overview",
                        null
                ).statusCode()
        );
    }

    @Test
    void taskReadsHandleMissingRoadmapEmptyRoadmapAndUnscheduledWork()
            throws Exception {
        Account owner = registerAccount();
        Account other = registerAccount();

        assertEquals(
                401,
                send(null, "GET", "/api/tasks", null).statusCode()
        );
        HttpResponse<String> emptyTasks = send(
                owner.token(),
                "GET",
                "/api/tasks",
                null
        );
        assertEquals(200, emptyTasks.statusCode());
        assertTrue(readJson(emptyTasks.body()).isEmpty());
        assertEquals(
                409,
                send(
                        owner.token(),
                        "POST",
                        "/api/study-schedule/generate",
                        null
                ).statusCode()
        );

        saveProfile(owner);
        long roadmapId = createRoadmap(owner.userId(), "Empty integration roadmap");
        HttpResponse<String> noItemTasks = send(
                owner.token(),
                "GET",
                "/api/tasks",
                null
        );
        assertEquals(200, noItemTasks.statusCode());
        assertTrue(readJson(noItemTasks.body()).isEmpty());
        HttpResponse<String> noItemGeneration = send(
                owner.token(),
                "POST",
                "/api/study-schedule/generate",
                null
        );
        assertEquals(200, noItemGeneration.statusCode());
        assertEquals("0", noItemGeneration.body().trim());

        Integer subjectId = jdbcTemplate.queryForObject(
                """
                        SELECT subject_id
                        FROM branch_semester_subjects
                        WHERE branch_id = 1 AND semester_id = 5
                        ORDER BY subject_id
                        LIMIT 1
                        """,
                Integer.class
        );
        jdbcTemplate.update(
                """
                        INSERT INTO roadmap_items
                            (roadmap_id, item_title, item_description, sequence_order,
                             status, subject_id, estimated_minutes)
                        VALUES (?, ?, ?, 1, 'PENDING', ?, 90)
                        """,
                roadmapId,
                "Integration task item",
                "Practice the mapped subject",
                subjectId
        );

        HttpResponse<String> generatedTasks = send(
                owner.token(),
                "POST",
                "/api/study-schedule/generate",
                null
        );
        assertEquals(200, generatedTasks.statusCode());
        assertTrue(Integer.parseInt(generatedTasks.body().trim()) > 0);

        HttpResponse<String> ownerTasks = send(
                owner.token(),
                "GET",
                "/api/tasks",
                null
        );
        assertEquals(200, ownerTasks.statusCode());
        assertFalse(readJson(ownerTasks.body()).isEmpty());
        assertEquals(
                owner.userId(),
                readJson(ownerTasks.body()).get(0).path("userId").asLong()
        );
        assertTrue(readJson(send(
                other.token(),
                "GET",
                "/api/tasks",
                null
        ).body()).isEmpty());
    }

    @Test
    void missingBranchSemesterSubjectsRemainEmptyAndBlockRoadmapGeneration()
            throws Exception {
        Account owner = registerAccount();

        HttpResponse<String> subjects = send(
                owner.token(),
                "GET",
                "/api/reference/subjects?branchId=1&semesterId=6",
                null
        );
        assertEquals(200, subjects.statusCode());
        assertTrue(readJson(subjects.body()).isEmpty());

        HttpResponse<String> savedProfile = send(
                owner.token(),
                "PUT",
                "/api/profile",
                """
                {
                  "branchId": 1,
                  "semesterId": 6,
                  "interests": "distributed systems",
                  "existingSkills": "",
                  "careerGoal": "Software Engineer",
                  "dailyStudyHours": 2.00
                }
                """
        );
        assertEquals(200, savedProfile.statusCode(), savedProfile.body());

        HttpResponse<String> roadmap = send(
                owner.token(),
                "POST",
                "/api/roadmaps",
                "{\"careerId\":1}"
        );
        assertEquals(409, roadmap.statusCode());
        assertTrue(readJson(roadmap.body())
                .path("message").asText()
                .contains("No subjects are configured"));
        assertTrue(readJson(send(
                owner.token(),
                "GET",
                "/api/roadmaps/user/" + owner.userId(),
                null
        ).body()).isEmpty());
    }

    @Test
    void roadmapGenerationWithoutSavedProfileReturnsActionableConflict()
            throws Exception {
        Account owner = registerAccount();
        assertEquals(
                200,
                send(owner.token(), "GET", "/api/tasks", null).statusCode()
        );

        HttpResponse<String> response = send(
                owner.token(),
                "POST",
                "/api/roadmaps",
                "{\"careerId\":1}"
        );
        assertEquals(409, response.statusCode());
        assertTrue(readJson(response.body())
                .path("message").asText()
                .contains("Complete your student profile"));
        assertTrue(readJson(send(
                owner.token(),
                "GET",
                "/api/roadmaps/user/" + owner.userId(),
                null
        ).body()).isEmpty());
    }

    private void saveProfile(Account account) throws Exception {
        HttpResponse<String> savedProfile = send(
                account.token(),
                "PUT",
                "/api/profile",
                """
                {
                  "branchId": 1,
                  "semesterId": 5,
                  "interests": "distributed systems",
                  "existingSkills": "",
                  "careerGoal": "Software Engineer",
                  "dailyStudyHours": 2.00
                }
                """
        );
        assertEquals(200, savedProfile.statusCode(), savedProfile.body());
    }

    private boolean containsValue(
            JsonNode array,
            String field,
            long expected) {
        for (JsonNode value : array) {
            if (value.path(field).asLong() == expected) {
                return true;
            }
        }
        return false;
    }
}
