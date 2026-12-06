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
class CareerRoadmapIntegrationTests extends ApiIntegrationTestSupport {

    @Test
    void careerCatalogueAndRoadmapsRespectAccountOwnership() throws Exception {
        Account owner = registerAccount();
        Account other = registerAccount();
        String suffix = UUID.randomUUID().toString();
        String careerName = "Integration Career " + suffix;
        String roadmapTitle = "Integration Roadmap " + suffix;
        String itemTitle = "Integration Roadmap Item " + suffix;
        long careerId = createCareer(careerName, "Career API integration.");
        trackCareer(careerId);
        long roadmapId = createRoadmap(owner.userId(), roadmapTitle);
        long otherRoadmapId = createRoadmap(
                other.userId(),
                "Other Roadmap " + suffix
        );
        jdbcTemplate.update(
                """
                        INSERT INTO roadmap_items
                            (roadmap_id, item_title, sequence_order, status)
                        VALUES (?, ?, 1, 'COMPLETED')
                        """,
                roadmapId,
                itemTitle
        );

        HttpResponse<String> careerResponse = send(
                null,
                "GET",
                "/api/careers",
                null
        );
        assertEquals(200, careerResponse.statusCode());
        JsonNode careers = readJson(careerResponse.body());
        assertTrue(containsValue(careers, "careerId", careerId));
        assertTrue(containsValue(careers, "careerName", careerName));

        assertEquals(
                401,
                send(
                        null,
                        "GET",
                        "/api/roadmaps/user/" + owner.userId(),
                        null
                ).statusCode()
        );
        HttpResponse<String> ownerRoadmaps = send(
                owner.token(),
                "GET",
                "/api/roadmaps/user/" + owner.userId(),
                null
        );
        assertEquals(200, ownerRoadmaps.statusCode());
        JsonNode ownerData = readJson(ownerRoadmaps.body());
        JsonNode roadmap = findValue(ownerData, "roadmapId", roadmapId);
        assertEquals(roadmapTitle, roadmap.path("roadmapTitle").asText());
        assertTrue(containsValue(
                roadmap.path("items"),
                "itemTitle",
                itemTitle
        ));
        HttpResponse<String> otherRoadmaps = send(
                other.token(),
                "GET",
                "/api/roadmaps/user/" + other.userId(),
                null
        );
        assertEquals(200, otherRoadmaps.statusCode());
        assertTrue(containsValue(
                readJson(otherRoadmaps.body()),
                "roadmapId",
                otherRoadmapId
        ));
        assertFalse(containsValue(
                readJson(otherRoadmaps.body()),
                "roadmapId",
                roadmapId
        ));
        assertEquals(
                404,
                send(
                        other.token(),
                        "GET",
                        "/api/roadmaps/user/" + owner.userId(),
                        null
                ).statusCode()
        );

        HttpResponse<String> ownerRoadmapProgress = send(
                owner.token(),
                "GET",
                "/api/dashboard/" + owner.userId() + "/roadmap",
                null
        );
        assertEquals(200, ownerRoadmapProgress.statusCode());
        JsonNode ownerProgress = readJson(ownerRoadmapProgress.body());
        assertEquals(1, ownerProgress.path("totalItems").asInt());
        assertEquals(1, ownerProgress.path("completedItems").asInt());
        assertEquals(0, ownerProgress.path("pendingItems").asInt());
        assertEquals(
                100.0,
                ownerProgress.path("completionPercentage").asDouble()
        );

        HttpResponse<String> otherRoadmapProgress = send(
                other.token(),
                "GET",
                "/api/dashboard/" + other.userId() + "/roadmap",
                null
        );
        assertEquals(200, otherRoadmapProgress.statusCode());
        JsonNode otherProgress = readJson(otherRoadmapProgress.body());
        assertEquals(0, otherProgress.path("totalItems").asInt());
        assertEquals(0, otherProgress.path("completedItems").asInt());
        assertEquals(0, otherProgress.path("pendingItems").asInt());
        assertEquals(
                0.0,
                otherProgress.path("completionPercentage").asDouble()
        );
        assertEquals(
                404,
                send(
                        other.token(),
                        "GET",
                        "/api/dashboard/" + owner.userId() + "/roadmap",
                        null
                ).statusCode()
        );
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

    private boolean containsValue(
            JsonNode array,
            String field,
            String expected) {
        for (JsonNode value : array) {
            if (expected.equals(value.path(field).asText())) {
                return true;
            }
        }
        return false;
    }

    private JsonNode findValue(JsonNode array, String field, long expected) {
        for (JsonNode value : array) {
            if (value.path(field).asLong() == expected) {
                return value;
            }
        }
        throw new AssertionError("The requested roadmap was not returned.");
    }
}
