package com.smartengineering.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AdminDashboardIntegrationTests extends ApiIntegrationTestSupport {

    private static final String OVERVIEW_PATH =
            "/api/admin/dashboard/overview";

    @Test
    void unauthenticatedRequestIsUnauthorized() throws Exception {
        assertEquals(
                401,
                send(null, "GET", OVERVIEW_PATH, null).statusCode()
        );
    }

    @Test
    void studentRequestIsForbidden() throws Exception {
        Account student = registerAccount();

        assertEquals(
                403,
                send(student.token(), "GET", OVERVIEW_PATH, null)
                        .statusCode()
        );
    }

    @Test
    void adminReceivesSystemCountsFromTheDatabase() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role = 'ADMIN' WHERE user_id = ?",
                admin.userId()
        );

        HttpResponse<String> response = send(
                admin.token(),
                "GET",
                OVERVIEW_PATH,
                null
        );

        assertEquals(200, response.statusCode());
        JsonNode overview = readJson(response.body());
        assertEquals(countRows("users"), overview.path("totalUsers").asLong());
        assertEquals(
                countRows("branches"),
                overview.path("totalBranches").asLong()
        );
        assertEquals(
                countRows("semesters"),
                overview.path("totalSemesters").asLong()
        );
        assertEquals(
                countRows("branch_semester_subjects"),
                overview.path("totalSubjects").asLong()
        );
        assertEquals(
                countRows("careers"),
                overview.path("totalCareerPaths").asLong()
        );
        assertEquals(
                countRows("skills"),
                overview.path("totalSkills").asLong()
        );
        assertEquals(
                countRows("learning_resources"),
                overview.path("totalLearningResources").asLong()
        );
        assertTrue(overview.hasNonNull("totalUsers"));
        assertTrue(overview.hasNonNull("totalBranches"));
        assertTrue(overview.hasNonNull("totalSemesters"));
        assertTrue(overview.hasNonNull("totalSubjects"));
        assertTrue(overview.hasNonNull("totalCareerPaths"));
        assertTrue(overview.hasNonNull("totalSkills"));
        assertTrue(overview.hasNonNull("totalLearningResources"));
        assertFalse(overview.has("passwordHash"));
        assertFalse(overview.has("accessToken"));
    }

    private long countRows(String tableName) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + tableName,
                Long.class
        );
        if (count == null) {
            throw new IllegalStateException(
                    "The database did not return a row count for "
                            + tableName + "."
            );
        }
        return count;
    }
}
