package com.smartengineering.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.http.HttpResponse;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AdminModulesIntegrationTests extends ApiIntegrationTestSupport {

    @Test
    void adminEndpointsRejectUnauthenticatedAndStudentRequests() throws Exception {
        Account student = registerAccount();
        String[] paths = {
                "/api/admin/dashboard/overview",
                "/api/admin/users",
                "/api/admin/branches",
                "/api/admin/semesters",
                "/api/admin/subjects",
                "/api/admin/skills",
                "/api/admin/analytics",
                "/api/admin/progress",
                "/api/admin/activity",
                "/api/admin/reports/summary",
                "/api/admin/content/roadmaps",
                "/api/admin/content/resources",
                "/api/admin/reports/analytics.csv"
        };
        for (String path : paths) {
            assertEquals(401, send(null, "GET", path, null).statusCode());
            assertEquals(403, send(student.token(), "GET", path, null).statusCode());
        }
    }

    @Test
    void adminCanCreateAndEditUsersAndCannotRemoveTheFinalAdmin() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );

        HttpResponse<String> create = send(
                admin.token(),
                "POST",
                "/api/admin/users",
                "{\"name\":\"Created Student\",\"email\":\"created-admin-test@example.invalid\","
                        + "\"password\":\"Journey!Password2026\",\"role\":\"STUDENT\"}"
        );
        assertEquals(200, create.statusCode());
        long createdUserId = readJson(create.body()).asLong();

        HttpResponse<String> update = send(
                admin.token(),
                "PUT",
                "/api/admin/users/" + createdUserId,
                "{\"name\":\"Updated Student\",\"email\":\"updated-admin-test@example.invalid\"}"
        );
        assertEquals(200, update.statusCode());
        assertEquals(
                "Updated Student",
                jdbcTemplate.queryForObject(
                        "SELECT name FROM users WHERE user_id=?",
                        String.class,
                        createdUserId
                )
        );

        HttpResponse<String> finalAdminDemotion = send(
                admin.token(),
                "PUT",
                "/api/admin/users/" + admin.userId() + "/role",
                "{\"role\":\"STUDENT\"}"
        );
        assertEquals(409, finalAdminDemotion.statusCode());

        HttpResponse<String> finalAdminRemoval = send(
                admin.token(),
                "DELETE",
                "/api/admin/users/" + admin.userId(),
                null
        );
        assertEquals(409, finalAdminRemoval.statusCode());

        HttpResponse<String> deleteCreated = send(
                admin.token(),
                "DELETE",
                "/api/admin/users/" + createdUserId,
                null
        );
        assertEquals(200, deleteCreated.statusCode());
    }

    @Test
    void concurrentFinalAdminRemovalAndDemotionAreBothRejected() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );
        jdbcTemplate.update(
                "UPDATE users SET role='STUDENT' WHERE role='ADMIN' AND user_id<>?",
                admin.userId()
        );
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<HttpResponse<String>> removal = executor.submit(() -> {
                ready.countDown();
                start.await();
                return send(
                        admin.token(),
                        "DELETE",
                        "/api/admin/users/" + admin.userId(),
                        null
                );
            });
            Future<HttpResponse<String>> demotion = executor.submit(() -> {
                ready.countDown();
                start.await();
                return send(
                        admin.token(),
                        "PUT",
                        "/api/admin/users/" + admin.userId() + "/role",
                        "{\"role\":\"STUDENT\"}"
                );
            });
            assertTrue(ready.await(10, java.util.concurrent.TimeUnit.SECONDS));
            start.countDown();

            assertEquals(409, removal.get().statusCode());
            assertEquals(409, demotion.get().statusCode());
            assertEquals(
                    "ADMIN",
                    jdbcTemplate.queryForObject(
                            "SELECT role FROM users WHERE user_id=?",
                            String.class,
                            admin.userId()
                    )
            );
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void adminCanManageUsersAndReadRealAnalytics() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );
        Account secondAdmin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                secondAdmin.userId()
        );

        HttpResponse<String> usersResponse =
                send(admin.token(), "GET", "/api/admin/users", null);
        assertEquals(200, usersResponse.statusCode());
        JsonNode users = readJson(usersResponse.body());
        assertTrue(users.isArray());

        HttpResponse<String> analyticsResponse =
                send(admin.token(), "GET", "/api/admin/analytics", null);
        assertEquals(200, analyticsResponse.statusCode());
        JsonNode analytics = readJson(analyticsResponse.body());
        assertEquals(countRows("users"), analytics.path("totalUsers").asLong());
        assertEquals(countRows("careers"), analytics.path("totalCareers").asLong());
        assertEquals(
                countRows("learning_resources"),
                analytics.path("totalResources").asLong()
        );

        HttpResponse<String> roleResponse = send(
                admin.token(),
                "PUT",
                "/api/admin/users/" + admin.userId() + "/role",
                "{\"role\":\"STUDENT\"}"
        );
        assertEquals(200, roleResponse.statusCode());
        assertEquals(
                "STUDENT",
                jdbcTemplate.queryForObject(
                        "SELECT role FROM users WHERE user_id=?",
                        String.class,
                        admin.userId()
                )
        );
    }

    @Test
    void adminCanCreateAndDeleteRealContent() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );
        String resourceJson = """
                {
                  "title":"Integration Module Resource",
                  "type":"WEBSITE",
                  "url":"https://example.invalid/resource",
                  "description":"Integration test resource",
                  "difficulty":"BEGINNER",
                  "verified":false,
                  "skillId":null
                }
                """;
        HttpResponse<String> createResponse = send(
                admin.token(),
                "POST",
                "/api/admin/content/resources",
                resourceJson
        );
        assertEquals(200, createResponse.statusCode());
        int resourceId = readJson(createResponse.body()).asInt();
        trackResource(resourceId);

        HttpResponse<String> duplicateResponse = send(
                admin.token(),
                "POST",
                "/api/admin/content/resources",
                resourceJson
        );
        assertEquals(409, duplicateResponse.statusCode());

        HttpResponse<String> contentResponse =
                send(admin.token(), "GET", "/api/admin/content", null);
        assertEquals(200, contentResponse.statusCode());
        assertTrue(readJson(contentResponse.body()).path("resources").isArray());

        HttpResponse<String> updateResponse = send(
                admin.token(),
                "PUT",
                "/api/admin/content/resources/" + resourceId,
                """
                {
                  "title":"Updated Integration Module Resource",
                  "type":"WEBSITE",
                  "url":"https://example.invalid/updated-resource",
                  "description":"Updated integration test resource",
                  "difficulty":"INTERMEDIATE",
                  "verified":true,
                  "skillId":null
                }
                """
        );
        assertEquals(200, updateResponse.statusCode());
        assertEquals(
                "Updated Integration Module Resource",
                jdbcTemplate.queryForObject(
                        "SELECT resource_title FROM learning_resources WHERE resource_id=?",
                        String.class,
                        resourceId
                )
        );

        HttpResponse<String> deleteResponse = send(
                admin.token(),
                "DELETE",
                "/api/admin/content/resources/" + resourceId,
                null
        );
        assertEquals(200, deleteResponse.statusCode());
        assertEquals(
                0,
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM learning_resources WHERE resource_id=?",
                        Integer.class,
                        resourceId
                )
        );
    }

    @Test
    void subjectCrudAndListSearchRespectMysqlCreditPrecision() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );
        String code = "Q" + System.nanoTime();
        int subjectId = 0;
        try {
            String subject = """
                    {"branchId":1,"semesterId":5,"code":"%s",
                     "name":"Searchable Subject","credits":99.9,
                     "description":"Subject CRUD regression"}
                    """.formatted(code);
            HttpResponse<String> create = send(
                    admin.token(), "POST", "/api/admin/subjects", subject);
            assertEquals(200, create.statusCode(), create.body());
            subjectId = readJson(create.body()).asInt();

            HttpResponse<String> listed =
                    send(admin.token(), "GET", "/api/admin/subjects", null);
            assertEquals(200, listed.statusCode());
            assertTrue(listed.body().contains(code));

            HttpResponse<String> invalidCredits = send(
                    admin.token(),
                    "POST",
                    "/api/admin/subjects",
                    subject.replace("99.9", "100.0")
                            .replace(code, code + "X")
            );
            assertEquals(400, invalidCredits.statusCode());

            HttpResponse<String> update = send(
                    admin.token(),
                    "PUT",
                    "/api/admin/subjects/" + subjectId,
                    subject.replace("Searchable Subject", "Updated Searchable Subject")
                            .replace("99.9", "4.5")
            );
            assertEquals(200, update.statusCode(), update.body());
            HttpResponse<String> updatedList =
                    send(admin.token(), "GET", "/api/admin/subjects", null);
            assertTrue(updatedList.body().contains("Updated Searchable Subject"));

            HttpResponse<String> delete = send(
                    admin.token(), "DELETE", "/api/admin/subjects/" + subjectId, null);
            assertEquals(200, delete.statusCode());
            assertFalse(send(admin.token(), "GET", "/api/admin/subjects", null)
                    .body().contains(code));
        } finally {
            if (subjectId > 0) {
                jdbcTemplate.update(
                        "DELETE FROM branch_semester_subjects WHERE subject_id=?",
                        subjectId
                );
            }
        }
    }

    @Test
    void careersRoadmapsAndRoadmapItemsSupportCrudAndListSearch() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );
        Account student = registerAccount();
        String careerName = "Admin test career " + System.nanoTime();
        HttpResponse<String> careerCreate = send(
                admin.token(),
                "POST",
                "/api/admin/content/careers",
                "{\"name\":\"" + careerName + "\",\"description\":\"Before update\"}"
        );
        assertEquals(200, careerCreate.statusCode(), careerCreate.body());
        int careerId = readJson(careerCreate.body()).asInt();
        trackCareer(careerId);
        int roadmapId = 0;
        int itemId = 0;
        try {
            HttpResponse<String> careerUpdate = send(
                    admin.token(),
                    "PUT",
                    "/api/admin/content/careers/" + careerId,
                    "{\"name\":\"" + careerName
                            + " Updated\",\"description\":\"Updated career\"}"
            );
            assertEquals(200, careerUpdate.statusCode());
            assertTrue(send(admin.token(), "GET", "/api/admin/content", null)
                    .body().contains(careerName + " Updated"));

            String roadmap = """
                    {"userId":%d,"title":"Admin regression roadmap",
                     "careerPath":"%s Updated","description":"Before update",
                     "startDate":"2026-01-01","targetDate":"2026-06-01",
                     "status":"ACTIVE"}
                    """.formatted(student.userId(), careerName);
            HttpResponse<String> roadmapCreate = send(
                    admin.token(), "POST", "/api/admin/content/roadmaps", roadmap);
            assertEquals(200, roadmapCreate.statusCode(), roadmapCreate.body());
            roadmapId = readJson(roadmapCreate.body()).asInt();
            assertTrue(send(
                    admin.token(), "GET", "/api/admin/content/roadmaps", null)
                    .body().contains("Admin regression roadmap"));

            HttpResponse<String> roadmapUpdate = send(
                    admin.token(),
                    "PUT",
                    "/api/admin/content/roadmaps/" + roadmapId,
                    roadmap.replace("Admin regression roadmap", "Updated regression roadmap")
                            .replace("ACTIVE", "PAUSED")
            );
            assertEquals(200, roadmapUpdate.statusCode());

            String item = """
                    {"roadmapId":%d,"skillId":1,"title":"Searchable roadmap item",
                     "description":"Item before update","sequenceOrder":1,
                     "status":"PENDING","targetDate":"2026-05-01",
                     "subjectId":1,"estimatedMinutes":45}
                    """.formatted(roadmapId);
            HttpResponse<String> itemCreate = send(
                    admin.token(),
                    "POST",
                    "/api/admin/content/roadmap-items",
                    item
            );
            assertEquals(200, itemCreate.statusCode(), itemCreate.body());
            itemId = readJson(itemCreate.body()).asInt();
            assertTrue(send(
                    admin.token(),
                    "GET",
                    "/api/admin/content/roadmap-items",
                    null
            ).body().contains("Searchable roadmap item"));

            HttpResponse<String> itemUpdate = send(
                    admin.token(),
                    "PUT",
                    "/api/admin/content/roadmap-items/" + itemId,
                    item.replace("Searchable roadmap item", "Updated roadmap item")
                            .replace("Item before update", "Updated item")
                            .replace("PENDING", "IN_PROGRESS")
            );
            assertEquals(200, itemUpdate.statusCode(), itemUpdate.body());
            assertTrue(send(
                    admin.token(), "GET", "/api/admin/content/roadmap-items", null)
                    .body().contains("Updated roadmap item"));

            assertEquals(200, send(
                    admin.token(),
                    "DELETE",
                    "/api/admin/content/roadmap-items/" + itemId,
                    null
            ).statusCode());
            assertFalse(send(
                    admin.token(),
                    "GET",
                    "/api/admin/content/roadmap-items",
                    null
            ).body().contains("Updated roadmap item"));

            assertEquals(200, send(
                    admin.token(),
                    "DELETE",
                    "/api/admin/content/roadmaps/" + roadmapId,
                    null
            ).statusCode());
            roadmapId = 0;
            assertEquals(200, send(
                    admin.token(),
                    "DELETE",
                    "/api/admin/content/careers/" + careerId,
                    null
            ).statusCode());
        } finally {
            if (itemId > 0) {
                jdbcTemplate.update(
                        "DELETE FROM roadmap_items WHERE item_id=?",
                        itemId
                );
            }
            if (roadmapId > 0) {
                jdbcTemplate.update(
                        "DELETE FROM study_tasks WHERE roadmap_id=?",
                        roadmapId
                );
                jdbcTemplate.update(
                        "DELETE FROM roadmap_items WHERE roadmap_id=?",
                        roadmapId
                );
                jdbcTemplate.update(
                        "DELETE FROM roadmaps WHERE roadmap_id=?",
                        roadmapId
                );
            }
            jdbcTemplate.update(
                    "DELETE FROM careers WHERE career_id=?",
                    careerId
            );
        }
    }

    @Test
    void learningResourcesCrudAndListSearchRejectUnsupportedEnums() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );
        String stamp = Long.toString(System.nanoTime());
        int resourceId = 0;
        try {
            String resource = """
                    {"title":"Searchable resource %s","type":"WEBSITE",
                     "url":"https://example.invalid/%s","description":"Before update",
                     "difficulty":"BEGINNER","verified":false,
                     "skillId":1,"subjectId":1}
                    """.formatted(stamp, stamp);
            HttpResponse<String> create = send(
                    admin.token(),
                    "POST",
                    "/api/admin/content/resources",
                    resource
            );
            assertEquals(200, create.statusCode(), create.body());
            resourceId = readJson(create.body()).asInt();
            trackResource(resourceId);

            HttpResponse<String> list = send(
                    admin.token(), "GET", "/api/admin/content", null);
            assertEquals(200, list.statusCode());
            assertTrue(list.body().contains("Searchable resource " + stamp));

            HttpResponse<String> invalidType = send(
                    admin.token(),
                    "POST",
                    "/api/admin/content/resources",
                    resource.replace("WEBSITE", "PODCAST")
            );
            assertEquals(400, invalidType.statusCode());

            HttpResponse<String> update = send(
                    admin.token(),
                    "PUT",
                    "/api/admin/content/resources/" + resourceId,
                    resource.replace("Searchable resource", "Updated resource")
                            .replace("Before update", "Updated description")
                            .replace("BEGINNER", "ADVANCED")
            );
            assertEquals(200, update.statusCode(), update.body());
            assertTrue(send(admin.token(), "GET", "/api/admin/content", null)
                    .body().contains("Updated resource " + stamp));

            assertEquals(200, send(
                    admin.token(),
                    "DELETE",
                    "/api/admin/content/resources/" + resourceId,
                    null
            ).statusCode());
            resourceId = 0;
            assertFalse(send(admin.token(), "GET", "/api/admin/content", null)
                    .body().contains("Searchable resource " + stamp));
        } finally {
            if (resourceId > 0) {
                jdbcTemplate.update(
                        "DELETE FROM learning_resources WHERE resource_id=?",
                        resourceId
                );
            }
        }
    }

    @Test
    void deletingResourceWithStudentProgressPreservesProgress() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );
        long resourceId = createResource(
                "Protected Progress Resource",
                "WEBSITE",
                "https://example.invalid/protected-progress"
        );
        trackResource(resourceId);
        jdbcTemplate.update("""
                INSERT INTO student_resource_progress
                    (user_id, resource_id, completion_status)
                VALUES (?, ?, 'COMPLETED')
                """, admin.userId(), resourceId);

        HttpResponse<String> response = send(
                admin.token(),
                "DELETE",
                "/api/admin/content/resources/" + resourceId,
                null
        );

        assertEquals(409, response.statusCode());
        assertEquals(
                1,
                jdbcTemplate.queryForObject("""
                        SELECT COUNT(*) FROM student_resource_progress
                        WHERE user_id=? AND resource_id=?
                        """, Integer.class, admin.userId(), resourceId)
        );
        assertEquals(
                1,
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM learning_resources WHERE resource_id=?",
                        Integer.class,
                        resourceId
                )
        );
    }

    @Test
    void adminCanUpdateSupportedContentRecords() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );

        HttpResponse<String> careerCreate = send(
                admin.token(), "POST", "/api/admin/content/careers",
                "{\"name\":\"QA Career\",\"description\":\"Before update\"}"
        );
        assertEquals(200, careerCreate.statusCode());
        int careerId = readJson(careerCreate.body()).asInt();
        HttpResponse<String> duplicateCareer = send(
                admin.token(), "POST", "/api/admin/content/careers",
                "{\"name\":\"QA Career\",\"description\":\"Duplicate\"}"
        );
        assertEquals(409, duplicateCareer.statusCode());
        assertEquals(
                "A career with this name already exists.",
                readJson(duplicateCareer.body()).path("detail").asText()
        );
        HttpResponse<String> careerUpdate = send(
                admin.token(), "PUT", "/api/admin/content/careers/" + careerId,
                "{\"name\":\"QA Engineer\",\"description\":\"Updated career\"}"
        );
        assertEquals(200, careerUpdate.statusCode());
        assertEquals(
                "QA Engineer",
                jdbcTemplate.queryForObject(
                        "SELECT career_name FROM careers WHERE career_id=?",
                        String.class,
                        careerId
                )
        );
        assertEquals(
                200,
                send(admin.token(), "DELETE",
                        "/api/admin/content/careers/" + careerId, null).statusCode()
        );

        HttpResponse<String> skillCreate = send(
                admin.token(), "POST", "/api/admin/skills",
                "{\"name\":\"QA Skill\",\"category\":\"Testing\",\"description\":\"Before update\"}"
        );
        assertEquals(200, skillCreate.statusCode());
        int skillId = readJson(skillCreate.body()).asInt();
        assertEquals(
                200,
                send(admin.token(), "PUT", "/api/admin/skills/" + skillId,
                        "{\"name\":\"QA Automation\",\"category\":\"Testing\",\"description\":\"Updated skill\"}")
                        .statusCode()
        );
        assertEquals(
                "QA Automation",
                jdbcTemplate.queryForObject(
                        "SELECT skill_name FROM skills WHERE skill_id=?",
                        String.class,
                        skillId
                )
        );
        assertEquals(
                200,
                send(admin.token(), "DELETE",
                        "/api/admin/skills/" + skillId, null).statusCode()
        );

        HttpResponse<String> branchCreate = send(
                admin.token(), "POST", "/api/admin/branches",
                "{\"name\":\"QA Branch\",\"code\":\"QA-BRANCH\"}"
        );
        assertEquals(200, branchCreate.statusCode());
        int branchId = readJson(branchCreate.body()).asInt();
        HttpResponse<String> secondBranchCreate = send(
                admin.token(), "POST", "/api/admin/branches",
                "{\"name\":\"QA Second Branch\",\"code\":\"QA-SECOND\"}"
        );
        assertEquals(200, secondBranchCreate.statusCode());
        int secondBranchId = readJson(secondBranchCreate.body()).asInt();
        assertEquals(
                200,
                send(admin.token(), "PUT", "/api/admin/branches/" + branchId,
                        "{\"name\":\"Updated QA Branch\",\"code\":\"QA-UPD\"}")
                        .statusCode()
        );
        assertEquals(
                200,
                send(admin.token(), "DELETE",
                        "/api/admin/branches/" + branchId, null).statusCode()
        );
        assertEquals(
                200,
                send(admin.token(), "DELETE",
                        "/api/admin/branches/" + secondBranchId, null).statusCode()
        );
    }

    @Test
    void adminCanManageReferenceContentAndMapAResource() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );

        HttpResponse<String> branchCreate = send(
                admin.token(),
                "POST",
                "/api/admin/branches",
                "{\"name\":\"Test Branch\",\"code\":\"TEST\"}"
        );
        assertTrue(branchCreate.statusCode() == 200
                || branchCreate.statusCode() == 201);

        HttpResponse<String> branches =
                send(admin.token(), "GET", "/api/admin/branches", null);
        assertEquals(200, branches.statusCode());
        assertTrue(readJson(branches.body()).isArray());

        long skillId = jdbcTemplate.queryForObject(
                "SELECT skill_id FROM skills LIMIT 1",
                Long.class
        );
        long resourceId = createResource(
                "Mapping Test Resource",
                "WEBSITE",
                "https://example.invalid/mapping"
        );
        trackResource(resourceId);

        HttpResponse<String> mapping = send(
                admin.token(),
                "PUT",
                "/api/admin/resources/" + resourceId + "/mapping",
                "{\"skillId\":" + skillId + "}"
        );
        assertEquals(204, mapping.statusCode());
        assertEquals(
                skillId,
                jdbcTemplate.queryForObject(
                        "SELECT skill_id FROM learning_resources WHERE resource_id=?",
                        Long.class,
                        resourceId
                )
        );
    }

    @Test
    void skillNamesAreUniqueIgnoringCase() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );
        String skillName = "Admin test skill " + System.nanoTime();
        Integer skillId = null;
        try {
            HttpResponse<String> created = send(
                    admin.token(),
                    "POST",
                    "/api/admin/skills",
                    """
                    {"name":"%s","category":"Test","description":"Test skill"}
                    """.formatted(skillName)
            );
            assertEquals(200, created.statusCode());
            skillId = readJson(created.body()).asInt();

            HttpResponse<String> duplicate = send(
                    admin.token(),
                    "POST",
                    "/api/admin/skills",
                    """
                    {"name":"%s","category":"Test","description":"Duplicate"}
                    """.formatted(skillName.toLowerCase(java.util.Locale.ROOT))
            );

            assertEquals(409, duplicate.statusCode());
            assertTrue(readJson(duplicate.body()).path("detail").asText()
                    .contains("record with these values already exists"));
        } finally {
            if (skillId != null) {
                jdbcTemplate.update(
                        "DELETE FROM skills WHERE skill_id=?",
                        skillId
                );
            }
        }
    }

    @Test
    void adminCanReadActivityAndCsvReport() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );

        HttpResponse<String> activity =
                send(admin.token(), "GET", "/api/admin/activity", null);
        assertEquals(200, activity.statusCode());
        assertTrue(readJson(activity.body()).isArray());

        HttpResponse<String> report =
                send(admin.token(), "GET", "/api/admin/reports/summary", null);
        assertEquals(200, report.statusCode());
        JsonNode reportJson = readJson(report.body());
        assertTrue(reportJson.has("generatedAt"));
        assertTrue(reportJson.path("analytics").has("totalUsers"));

        HttpResponse<String> csv =
                send(admin.token(), "GET", "/api/admin/reports/users.csv", null);
        assertEquals(200, csv.statusCode());
        assertTrue(csv.body().startsWith("User ID,Name,Email,Role,Created At"));

        HttpResponse<String> analyticsCsv = send(
                admin.token(),
                "GET",
                "/api/admin/reports/analytics.csv",
                null
        );
        assertEquals(200, analyticsCsv.statusCode());
        assertTrue(analyticsCsv.body().startsWith("Metric,Value"));
        assertTrue(analyticsCsv.body().contains("Total Users,"
                + countRows("users")));
    }

    @Test
    void adminCanManageBranchesSemestersSubjectsAndRejectInvalidReferences()
            throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );

        HttpResponse<String> branchCreate = send(
                admin.token(), "POST", "/api/admin/branches",
                "{\"name\":\"Audit Branch\",\"code\":\"AUDIT\"}"
        );
        assertEquals(200, branchCreate.statusCode());
        int branchId = readJson(branchCreate.body()).asInt();
        HttpResponse<String> secondBranchCreate = send(
                admin.token(), "POST", "/api/admin/branches",
                "{\"name\":\"Audit Branch Two\",\"code\":\"AUDIT-TWO\"}"
        );
        assertEquals(200, secondBranchCreate.statusCode());
        int secondBranchId = readJson(secondBranchCreate.body()).asInt();

        HttpResponse<String> invalidBranch = send(
                admin.token(), "POST", "/api/admin/branches",
                "{\"name\":\"\",\"code\":\"AUDIT\"}"
        );
        assertEquals(400, invalidBranch.statusCode());
        assertTrue(readJson(invalidBranch.body()).path("detail").asText()
                .contains("name"));

        HttpResponse<String> semesterCreate = send(
                admin.token(), "POST", "/api/admin/semesters",
                "{\"semesterNumber\":8}"
        );
        assertEquals(200, semesterCreate.statusCode());
        int semesterId = readJson(semesterCreate.body()).asInt();

        HttpResponse<String> duplicateSemester = send(
                admin.token(), "POST", "/api/admin/semesters",
                "{\"semesterNumber\":8}"
        );
        assertEquals(409, duplicateSemester.statusCode());

        HttpResponse<String> duplicateSemesterUpdate = send(
                admin.token(), "PUT", "/api/admin/semesters/" + semesterId,
                "{\"semesterNumber\":5}"
        );
        assertEquals(409, duplicateSemesterUpdate.statusCode());

        HttpResponse<String> invalidSemester = send(
                admin.token(), "POST", "/api/admin/semesters",
                "{\"semesterNumber\":9}"
        );
        assertEquals(400, invalidSemester.statusCode());
        assertTrue(readJson(invalidSemester.body()).path("detail").asText()
                .contains("semesterNumber"));

        HttpResponse<String> subjectCreate = send(
                admin.token(), "POST", "/api/admin/subjects",
                "{\"branchId\":" + branchId + ",\"semesterId\":" + semesterId
                        + ",\"code\":\"AUD-801\",\"name\":\"Audit Subject\","
                        + "\"credits\":3.0,\"description\":\"Audit test\"}"
        );
        assertEquals(200, subjectCreate.statusCode());
        int subjectId = readJson(subjectCreate.body()).asInt();

        assertEquals(
                409,
                send(admin.token(), "POST", "/api/admin/subjects",
                        "{\"branchId\":" + branchId + ",\"semesterId\":" + semesterId
                                + ",\"code\":\"AUD-801\",\"name\":\"Duplicate Subject\","
                                + "\"credits\":3.0,\"description\":\"Duplicate\"}")
                        .statusCode()
        );
        assertEquals(
                1,
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM branches WHERE branch_id=?",
                        Integer.class,
                        secondBranchId
                )
        );
        assertEquals(
                1,
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM semesters WHERE semester_id=5",
                        Integer.class
                )
        );
        assertEquals(
                0,
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM branch_semester_subjects "
                                + "WHERE branch_id=? AND semester_id=5 "
                                + "AND LOWER(subject_code)=LOWER(?)",
                        Integer.class,
                        secondBranchId,
                        "AUD-801"
                )
        );
        HttpResponse<String> subjectUpdate = send(
                admin.token(), "PUT", "/api/admin/subjects/" + subjectId,
                "{\"branchId\":" + secondBranchId + ",\"semesterId\":5,"
                        + "\"code\":\"AUD-801\",\"name\":\"Updated Audit Subject\","
                        + "\"credits\":4.0,\"description\":\"Updated audit test\"}"
        );
        assertTrue(
                subjectUpdate.statusCode() == 200,
                "Subject update failed: " + subjectUpdate.body()
        );
        assertEquals(
                secondBranchId,
                jdbcTemplate.queryForObject(
                        "SELECT branch_id FROM branch_semester_subjects "
                                + "WHERE subject_id=?",
                        Integer.class,
                        subjectId
                )
        );

        assertEquals(
                400,
                send(admin.token(), "POST", "/api/admin/subjects",
                        "{\"branchId\":999999,\"semesterId\":" + semesterId
                                + ",\"code\":\"BAD-1\",\"name\":\"Bad Subject\","
                                + "\"credits\":3.0,\"description\":\"\"}")
                        .statusCode()
        );
        long linkedResourceId = createResource(
                "Subject Dependency Resource",
                "WEBSITE",
                "https://example.invalid/subject-dependency"
        );
        trackResource(linkedResourceId);
        jdbcTemplate.update(
                "UPDATE learning_resources SET subject_id=? WHERE resource_id=?",
                subjectId,
                linkedResourceId
        );
        assertEquals(
                409,
                send(admin.token(), "DELETE",
                        "/api/admin/subjects/" + subjectId, null).statusCode()
        );
        assertEquals(
                200,
                send(admin.token(), "DELETE",
                        "/api/admin/content/resources/" + linkedResourceId, null)
                        .statusCode()
        );
        assertEquals(
                200,
                send(admin.token(), "DELETE",
                        "/api/admin/subjects/" + subjectId, null).statusCode()
        );
        assertEquals(
                200,
                send(admin.token(), "DELETE",
                        "/api/admin/branches/" + branchId, null).statusCode()
        );
        assertEquals(
                200,
                send(admin.token(), "DELETE",
                        "/api/admin/branches/" + secondBranchId, null).statusCode()
        );
        assertEquals(
                200,
                send(admin.token(), "DELETE",
                        "/api/admin/semesters/" + semesterId, null).statusCode()
        );
    }

    @Test
    void adminCanManageRoadmapsAndRejectInvalidRelationships() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );
        Account student = registerAccount();
        long careerId = createCareer(
                "Admin Audit Career",
                "Career used by admin roadmap tests."
        );
        trackCareer(careerId);

        String createJson = """
                {
                  "userId":%d,
                  "title":"Admin Audit Roadmap",
                  "careerPath":"Admin Audit Career",
                  "description":"Roadmap created by the admin module.",
                  "startDate":"2026-01-01",
                  "targetDate":"2026-06-01",
                  "status":"ACTIVE"
                }
                """.formatted(student.userId());
        HttpResponse<String> create = send(
                admin.token(), "POST", "/api/admin/content/roadmaps", createJson
        );
        assertEquals(200, create.statusCode());
        int roadmapId = readJson(create.body()).asInt();

        HttpResponse<String> update = send(
                admin.token(), "PUT",
                "/api/admin/content/roadmaps/" + roadmapId,
                createJson.replace("ACTIVE", "PAUSED")
                        .replace("Admin Audit Roadmap", "Updated Audit Roadmap")
        );
        assertEquals(200, update.statusCode());
        assertEquals(
                "Updated Audit Roadmap",
                jdbcTemplate.queryForObject(
                        "SELECT roadmap_title FROM roadmaps WHERE roadmap_id=?",
                        String.class,
                        roadmapId
                )
        );

        assertEquals(
                200,
                send(admin.token(), "PUT",
                        "/api/admin/content/careers/" + careerId,
                        "{\"name\":\"Renamed Admin Audit Career\",\"description\":\"Renamed career\"}")
                        .statusCode()
        );
        assertEquals(
                "Renamed Admin Audit Career",
                jdbcTemplate.queryForObject(
                        "SELECT career_path FROM roadmaps WHERE roadmap_id=?",
                        String.class,
                        roadmapId
                )
        );

        HttpResponse<String> missingCareer = send(
                admin.token(),
                "POST",
                "/api/admin/content/roadmaps",
                createJson.replace(
                        "\"careerPath\":\"Admin Audit Career\"",
                        "\"careerPath\":\"Missing Career\""
                )
        );
        assertEquals(400, missingCareer.statusCode());
        assertEquals(
                "The selected career does not exist.",
                readJson(missingCareer.body()).path("detail").asText()
        );
        assertEquals(
                400,
                send(admin.token(), "POST", "/api/admin/content/roadmaps",
                        createJson.replace(
                                "\"targetDate\":\"2026-06-01\"",
                                "\"targetDate\":\"2025-06-01\""
                        ))
                        .statusCode()
        );
        assertEquals(
                409,
                send(admin.token(), "DELETE",
                        "/api/admin/content/careers/" + careerId, null)
                        .statusCode()
        );
        assertEquals(
                200,
                send(admin.token(), "DELETE",
                        "/api/admin/content/roadmaps/" + roadmapId, null)
                        .statusCode()
        );
        assertEquals(
                200,
                send(admin.token(), "DELETE",
                        "/api/admin/content/careers/" + careerId, null)
                        .statusCode()
        );
    }

    @Test
    void resourceUpdateAndMappingRejectUnknownReferences() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );
        long resourceId = createResource(
                "Reference Validation Resource",
                "WEBSITE",
                "https://example.invalid/reference-validation"
        );
        trackResource(resourceId);
        long skillId = jdbcTemplate.queryForObject(
                "SELECT skill_id FROM skills LIMIT 1",
                Long.class
        );

        HttpResponse<String> missingSkill = send(
                admin.token(),
                "PUT",
                "/api/admin/content/resources/" + resourceId,
                "{\"title\":\"Invalid Mapping\",\"type\":\"WEBSITE\","
                        + "\"url\":\"https://example.invalid\","
                        + "\"description\":\"\",\"difficulty\":\"BEGINNER\","
                        + "\"verified\":false,\"skillId\":999999,"
                        + "\"subjectId\":null}"
        );
        assertEquals(400, missingSkill.statusCode());
        assertEquals(
                "Skill not found.",
                readJson(missingSkill.body()).path("detail").asText()
        );
        assertEquals(
                400,
                send(admin.token(), "PUT",
                        "/api/admin/content/resources/" + resourceId,
                        "{\"title\":\"Invalid URL\",\"type\":\"WEBSITE\","
                                + "\"url\":\"not-a-url\","
                                + "\"description\":\"\",\"difficulty\":\"BEGINNER\","
                                + "\"verified\":false,\"skillId\":null,"
                                + "\"subjectId\":null}")
                        .statusCode()
        );
        assertEquals(
                404,
                send(admin.token(), "PUT",
                        "/api/admin/resources/" + resourceId + "/mapping",
                        "{\"skillId\":" + skillId + ",\"subjectId\":999999}")
                        .statusCode()
        );
    }

    @Test
    void adminCanReviewStudentTaskAndResourceProgress() throws Exception {
        Account admin = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role='ADMIN' WHERE user_id=?",
                admin.userId()
        );
        Account student = registerAccount();
        long roadmapId = createRoadmap(student.userId(), "Progress review");
        createStudyTask(student.userId(), roadmapId, "Completed task");
        long resourceId = createResource(
                "Progress review resource",
                "WEBSITE",
                "https://example.invalid/progress-review"
        );
        trackResource(resourceId);
        jdbcTemplate.update("""
                INSERT INTO student_resource_progress
                    (user_id, resource_id, completion_status, last_accessed)
                VALUES (?, ?, 'COMPLETED', CURRENT_TIMESTAMP)
                """, student.userId(), resourceId);

        HttpResponse<String> response =
                send(admin.token(), "GET", "/api/admin/progress", null);

        assertEquals(200, response.statusCode());
        JsonNode studentRecord = null;
        for (JsonNode record : readJson(response.body())) {
            if (record.path("userId").asLong() == student.userId()) {
                studentRecord = record;
                break;
            }
        }
        assertTrue(studentRecord != null);
        assertEquals(1, studentRecord.path("totalTasks").asLong());
        assertEquals(1, studentRecord.path("completedTasks").asLong());
        assertEquals(1, studentRecord.path("trackedResources").asLong());
        assertEquals(1, studentRecord.path("completedResources").asLong());
        assertFalse(studentRecord.path("lastResourceAccessed").isNull());
    }

    private long countRows(String tableName) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + tableName,
                Long.class
        );
        return count == null ? 0 : count;
    }
}
