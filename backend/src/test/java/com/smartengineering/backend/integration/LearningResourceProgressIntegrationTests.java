package com.smartengineering.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.http.HttpResponse;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LearningResourceProgressIntegrationTests
        extends ApiIntegrationTestSupport {

    @Test
    void resourceListingProgressAndDashboardStayUserScoped()
            throws Exception {
        Account owner = registerAccount();
        Account other = registerAccount();
        String suffix = UUID.randomUUID().toString();
        String courseTitle = "Integration Course " + suffix;
        String documentationTitle = "Integration Documentation " + suffix;
        long courseId = createResource(
                courseTitle,
                "COURSE",
                "https://example.invalid/course/" + suffix
        );
        long documentationId = createResource(
                documentationTitle,
                "DOCUMENTATION",
                "https://example.invalid/docs/" + suffix
        );
        trackResource(courseId);
        trackResource(documentationId);
        String ownerPath = "/api/resources/user/" + owner.userId();

        assertEquals(
                401,
                send(null, "GET", ownerPath, null).statusCode()
        );
        HttpResponse<String> firstList = send(
                owner.token(),
                "GET",
                ownerPath,
                null
        );
        assertEquals(200, firstList.statusCode());
        JsonNode resources = readJson(firstList.body());
        JsonNode course = findResource(resources, courseId);
        JsonNode documentation = findResource(resources, documentationId);
        assertEquals("COURSE", course.path("resourceType").asText());
        assertEquals(
                "DOCUMENTATION",
                documentation.path("resourceType").asText()
        );
        assertTrue(course.path("resourceUrl").asText().startsWith("https://"));

        HttpResponse<String> update = send(
                owner.token(),
                "PUT",
                ownerPath + "/" + courseId + "/progress",
                """
                {"isBookmarked":true,"completionStatus":"COMPLETED"}
                """
        );
        assertEquals(200, update.statusCode());
        JsonNode courseProgress = readJson(update.body());
        assertTrue(courseProgress.path("lastAccessed").isTextual());
        assertFalse(courseProgress.path("lastAccessed").asText().isBlank());
        assertEquals(
                1,
                jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*) FROM student_resource_progress
                        WHERE user_id = ? AND resource_id = ?
                          AND last_accessed IS NOT NULL
                        """,
                        Integer.class,
                        owner.userId(),
                        courseId
                )
        );

        HttpResponse<String> documentationUpdate = send(
                owner.token(),
                "PUT",
                ownerPath + "/" + documentationId + "/progress",
                """
                {"isBookmarked":false,"completionStatus":"IN_PROGRESS"}
                """
        );
        assertEquals(200, documentationUpdate.statusCode());
        assertFalse(readJson(documentationUpdate.body())
                .path("lastAccessed")
                .asText()
                .isBlank());
        assertEquals(
                1,
                jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*) FROM student_resource_progress
                        WHERE user_id = ? AND resource_id = ?
                          AND last_accessed IS NOT NULL
                        """,
                        Integer.class,
                        owner.userId(),
                        documentationId
                )
        );

        JsonNode updatedCourse = findResource(
                readJson(send(owner.token(), "GET", ownerPath, null).body()),
                courseId
        );
        assertTrue(updatedCourse.path("isBookmarked").asBoolean());
        assertEquals(
                "COMPLETED",
                updatedCourse.path("completionStatus").asText()
        );

        HttpResponse<String> otherList = send(
                other.token(),
                "GET",
                "/api/resources/user/" + other.userId(),
                null
        );
        assertEquals(200, otherList.statusCode());
        assertEquals(
                "NOT_STARTED",
                findResource(readJson(otherList.body()), courseId)
                        .path("completionStatus")
                        .asText()
        );
        assertEquals(
                404,
                send(
                        other.token(),
                        "PUT",
                        ownerPath + "/" + courseId + "/progress",
                        """
                        {"isBookmarked":false,
                         "completionStatus":"NOT_STARTED"}
                        """
                ).statusCode()
        );

        HttpResponse<String> ownerProgress = send(
                owner.token(),
                "GET",
                "/api/dashboard/" + owner.userId() + "/resources",
                null
        );
        assertEquals(200, ownerProgress.statusCode());
        assertEquals(
                2,
                readJson(ownerProgress.body()).path("totalItems").asInt()
        );
        assertEquals(
                1,
                readJson(ownerProgress.body()).path("completedItems").asInt()
        );
        HttpResponse<String> otherProgress = send(
                other.token(),
                "GET",
                "/api/dashboard/" + other.userId() + "/resources",
                null
        );
        assertEquals(200, otherProgress.statusCode());
        assertEquals(
                0,
                readJson(otherProgress.body()).path("totalItems").asInt()
        );
    }

    private JsonNode findResource(JsonNode array, long resourceId) {
        for (JsonNode resource : array) {
            if (resource.path("resourceId").asLong() == resourceId) {
                return resource;
            }
        }
        throw new AssertionError("The requested learning resource was not returned.");
    }
}
