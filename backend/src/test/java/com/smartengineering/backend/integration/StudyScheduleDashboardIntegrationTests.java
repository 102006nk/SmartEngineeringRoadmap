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
class StudyScheduleDashboardIntegrationTests
        extends ApiIntegrationTestSupport {

    @Test
    void scheduleCrudProgressAuthenticationAndDashboardIntegrate()
            throws Exception {
        Account registeredOwner = registerAccount();
        Account other = registerAccount();
        Account owner = login(registeredOwner);
        String schedulePath =
                "/api/study-schedules/user/" + owner.userId();
        String date = LocalDate.now().toString();
        String scheduleTitle = "Integration schedule " + UUID.randomUUID();

        assertEquals(
                401,
                send(null, "GET", schedulePath, null).statusCode()
        );

        String createBody = scheduleBody(
                scheduleTitle,
                date,
                "22:00:00",
                "23:00:00"
        );
        HttpResponse<String> created = send(
                owner.token(),
                "POST",
                schedulePath,
                createBody
        );
        assertEquals(201, created.statusCode());
        JsonNode createdSchedule = readJson(created.body());
        long scheduleId = createdSchedule.path("scheduleId").asLong();
        assertTrue(scheduleId > 0);
        assertEquals(owner.userId(), createdSchedule.path("userId").asLong());
        assertEquals(scheduleTitle, createdSchedule.path("title").asText());
        assertEquals(
                "Integration schedule",
                createdSchedule.path("description").asText()
        );
        assertEquals(date, createdSchedule.path("studyDate").asText());
        assertEquals("22:00:00", createdSchedule.path("startTime").asText());
        assertEquals("23:00:00", createdSchedule.path("endTime").asText());
        assertEquals("PENDING", createdSchedule.path("status").asText());

        HttpResponse<String> storedSchedule = send(
                owner.token(),
                "GET",
                schedulePath + "/date/" + date,
                null
        );
        assertEquals(200, storedSchedule.statusCode());
        assertTrue(containsSchedule(
                readJson(storedSchedule.body()),
                scheduleId,
                scheduleTitle
        ));

        String updatedTitle = scheduleTitle + " updated";
        HttpResponse<String> updated = send(
                owner.token(),
                "PUT",
                schedulePath + "/" + scheduleId,
                scheduleBody(updatedTitle, date, "19:00:00", "20:00:00")
        );
        assertEquals(200, updated.statusCode());
        JsonNode updatedSchedule = readJson(updated.body());
        assertEquals(updatedTitle, updatedSchedule.path("title").asText());
        assertEquals("19:00:00", updatedSchedule.path("startTime").asText());
        assertEquals("20:00:00", updatedSchedule.path("endTime").asText());
        HttpResponse<String> completed = send(
                owner.token(),
                "PATCH",
                schedulePath + "/" + scheduleId + "/status",
                "{\"status\":\"COMPLETED\"}"
        );
        assertEquals(200, completed.statusCode());

        long roadmapId = createRoadmap(
                owner.userId(),
                "Integration Progress Roadmap " + UUID.randomUUID()
        );
        createStudyTask(
                owner.userId(),
                roadmapId,
                "Completed integration task " + UUID.randomUUID()
        );

        HttpResponse<String> dashboard = send(
                owner.token(),
                "GET",
                "/api/dashboard/" + owner.userId(),
                null
        );
        assertEquals(200, dashboard.statusCode());
        JsonNode dashboardData = readJson(dashboard.body());
        assertEquals(1, dashboardData.path("todayScheduleCount").asInt());
        assertEquals(1, dashboardData.path("completedScheduleCount").asInt());
        assertEquals(1, dashboardData.path("totalTasks").asInt());
        assertEquals(1, dashboardData.path("completedTasks").asInt());

        HttpResponse<String> taskProgress = send(
                owner.token(),
                "GET",
                "/api/dashboard/" + owner.userId() + "/tasks",
                null
        );
        assertEquals(200, taskProgress.statusCode());
        assertEquals(100.0,
                readJson(taskProgress.body())
                        .path("completionPercentage")
                        .asDouble());

        HttpResponse<String> otherSchedules = send(
                other.token(),
                "GET",
                "/api/study-schedules/user/" + other.userId(),
                null
        );
        assertEquals(200, otherSchedules.statusCode());
        assertEquals(0, readJson(otherSchedules.body()).size());
        assertEquals(
                404,
                send(
                        other.token(),
                        "GET",
                        schedulePath,
                        null
                ).statusCode()
        );
        HttpResponse<String> otherDashboard = send(
                other.token(),
                "GET",
                "/api/dashboard/" + other.userId(),
                null
        );
        assertEquals(200, otherDashboard.statusCode());
        assertEquals(
                0,
                readJson(otherDashboard.body()).path("todayScheduleCount").asInt()
        );
        assertEquals(
                0,
                readJson(otherDashboard.body()).path("totalTasks").asInt()
        );

        assertEquals(
                404,
                send(
                        other.token(),
                        "DELETE",
                        schedulePath + "/" + scheduleId,
                        null
                ).statusCode()
        );
        assertEquals(
                404,
                send(
                        other.token(),
                        "PUT",
                        schedulePath + "/" + scheduleId,
                        scheduleBody(
                                "Unauthorized replacement",
                                date,
                                "18:00:00",
                                "19:00:00"
                        )
                ).statusCode()
        );
        assertEquals(
                404,
                send(
                        other.token(),
                        "PATCH",
                        schedulePath + "/" + scheduleId + "/status",
                        "{\"status\":\"COMPLETED\"}"
                ).statusCode()
        );
        JsonNode ownerScheduleAfterRejectedUpdates = readJson(
                send(owner.token(), "GET", schedulePath, null).body()
        );
        assertTrue(containsSchedule(
                ownerScheduleAfterRejectedUpdates,
                scheduleId,
                updatedTitle
        ));
        assertEquals(
                "COMPLETED",
                ownerScheduleAfterRejectedUpdates.get(0)
                        .path("status")
                        .asText()
        );
        assertEquals(
                404,
                send(
                        other.token(),
                        "GET",
                        "/api/dashboard/" + owner.userId(),
                        null
                ).statusCode()
        );
        HttpResponse<String> deleted = send(
                owner.token(),
                "DELETE",
                schedulePath + "/" + scheduleId,
                null
        );
        assertEquals(204, deleted.statusCode());
        assertFalse(containsSchedule(
                readJson(send(owner.token(), "GET", schedulePath, null).body()),
                scheduleId,
                updatedTitle
        ));

        assertEquals(
                204,
                send(
                        owner.token(),
                        "POST",
                        "/api/auth/logout",
                        null
                ).statusCode()
        );
        assertEquals(
                401,
                send(owner.token(), "GET", schedulePath, null).statusCode()
        );
        assertEquals(
                200,
                send(
                        null,
                        "POST",
                        "/api/auth/login",
                        """
                        {"email":"%s","password":"%s"}
                        """.formatted(owner.email(), owner.password())
                ).statusCode()
        );
    }

    @Test
    void dashboardSummaryMatchesTheAuthenticatedUsersDatabaseRecords()
            throws Exception {
        Account owner = registerAccount();
        Account other = registerAccount();
        String suffix = UUID.randomUUID().toString();

        long completedRoadmap = createRoadmap(
                owner.userId(),
                "Completed roadmap " + suffix
        );
        long activeRoadmap = createRoadmap(
                owner.userId(),
                "Active roadmap " + suffix
        );
        long otherRoadmap = createRoadmap(
                other.userId(),
                "Other roadmap " + suffix
        );
        jdbcTemplate.update(
                "UPDATE roadmaps SET status = 'COMPLETED' WHERE roadmap_id = ?",
                completedRoadmap
        );
        insertRoadmapItem(completedRoadmap, "Completed item " + suffix, "COMPLETED");
        insertRoadmapItem(activeRoadmap, "Pending item " + suffix, "PENDING");
        insertRoadmapItem(otherRoadmap, "Other item " + suffix, "COMPLETED");

        createStudyTask(owner.userId(), completedRoadmap, "Completed task " + suffix);
        jdbcTemplate.update(
                """
                        INSERT INTO study_tasks
                            (user_id, roadmap_id, task_title, scheduled_date,
                             status)
                        VALUES (?, ?, ?, CURRENT_DATE, 'PENDING')
                        """,
                owner.userId(),
                activeRoadmap,
                "Pending task " + suffix
        );
        createStudyTask(other.userId(), otherRoadmap, "Other task " + suffix);

        long completedResource = createResource(
                "Completed resource " + suffix,
                "COURSE",
                "https://example.invalid/completed/" + suffix
        );
        long pendingResource = createResource(
                "Pending resource " + suffix,
                "DOCUMENTATION",
                "https://example.invalid/pending/" + suffix
        );
        long otherResource = createResource(
                "Other resource " + suffix,
                "COURSE",
                "https://example.invalid/other/" + suffix
        );
        trackResource(completedResource);
        trackResource(pendingResource);
        trackResource(otherResource);

        assertEquals(
                200,
                send(
                        owner.token(),
                        "PUT",
                        "/api/resources/user/" + owner.userId() + "/"
                                + completedResource + "/progress",
                        """
                        {"isBookmarked":true,"completionStatus":"COMPLETED"}
                        """
                ).statusCode()
        );
        assertEquals(
                200,
                send(
                        owner.token(),
                        "PUT",
                        "/api/resources/user/" + owner.userId() + "/"
                                + pendingResource + "/progress",
                        """
                        {"isBookmarked":false,"completionStatus":"NOT_STARTED"}
                        """
                ).statusCode()
        );
        assertEquals(
                200,
                send(
                        other.token(),
                        "PUT",
                        "/api/resources/user/" + other.userId() + "/"
                                + otherResource + "/progress",
                        """
                        {"isBookmarked":false,"completionStatus":"COMPLETED"}
                        """
                ).statusCode()
        );

        LocalDate today = LocalDate.now();
        long todayCompletedSchedule = createSchedule(
                owner,
                today,
                "Today's completed schedule " + suffix,
                "09:00:00",
                "09:30:00"
        );
        createSchedule(
                owner,
                today,
                "Today's pending schedule " + suffix,
                "10:00:00",
                "10:30:00"
        );
        createSchedule(
                owner,
                today.plusDays(1),
                "Upcoming schedule " + suffix,
                "11:00:00",
                "11:30:00"
        );
        assertEquals(
                200,
                send(
                        owner.token(),
                        "PATCH",
                        "/api/study-schedules/user/" + owner.userId() + "/"
                                + todayCompletedSchedule + "/status",
                        "{\"status\":\"COMPLETED\"}"
                ).statusCode()
        );
        createSchedule(
                other,
                today,
                "Other student's schedule " + suffix,
                "12:00:00",
                "12:30:00"
        );

        HttpResponse<String> response = send(
                owner.token(),
                "GET",
                "/api/dashboard/" + owner.userId(),
                null
        );
        assertEquals(200, response.statusCode());
        JsonNode dashboard = readJson(response.body());

        int totalRoadmaps = countForUser("roadmaps", owner.userId());
        int completedRoadmaps = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM roadmaps WHERE user_id = ? AND status = 'COMPLETED'",
                Integer.class,
                owner.userId()
        );
        int totalTasks = countForUser("study_tasks", owner.userId());
        int completedTasks = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM study_tasks WHERE user_id = ? AND status = 'COMPLETED'",
                Integer.class,
                owner.userId()
        );
        int pendingTasks = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM study_tasks WHERE user_id = ? AND status = 'PENDING'",
                Integer.class,
                owner.userId()
        );
        int totalResources = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM student_resource_progress WHERE user_id = ?",
                Integer.class,
                owner.userId()
        );
        int completedResources = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*) FROM student_resource_progress
                        WHERE user_id = ? AND completion_status = 'COMPLETED'
                        """,
                Integer.class,
                owner.userId()
        );
        int todaySchedules = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*) FROM study_schedules
                        WHERE user_id = ? AND study_date = CURRENT_DATE
                        """,
                Integer.class,
                owner.userId()
        );
        int upcomingSchedules = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*) FROM study_schedules
                        WHERE user_id = ? AND study_date > CURRENT_DATE
                        """,
                Integer.class,
                owner.userId()
        );
        int completedSchedules = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*) FROM study_schedules
                        WHERE user_id = ? AND status = 'COMPLETED'
                        """,
                Integer.class,
                owner.userId()
        );

        assertEquals(totalRoadmaps, dashboard.path("totalRoadmaps").asInt());
        assertEquals(
                completedRoadmaps,
                dashboard.path("completedRoadmaps").asInt()
        );
        assertEquals(totalTasks, dashboard.path("totalTasks").asInt());
        assertEquals(completedTasks, dashboard.path("completedTasks").asInt());
        assertEquals(pendingTasks, dashboard.path("pendingTasks").asInt());
        assertEquals(totalResources, dashboard.path("totalResources").asInt());
        assertEquals(
                completedResources,
                dashboard.path("completedResources").asInt()
        );
        assertEquals(
                todaySchedules,
                dashboard.path("todayScheduleCount").asInt()
        );
        assertEquals(
                upcomingSchedules,
                dashboard.path("upcomingScheduleCount").asInt()
        );
        assertEquals(
                completedSchedules,
                dashboard.path("completedScheduleCount").asInt()
        );

        int totalRoadmapItems = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*) FROM roadmap_items ri
                        JOIN roadmaps r ON r.roadmap_id = ri.roadmap_id
                        WHERE r.user_id = ?
                        """,
                Integer.class,
                owner.userId()
        );
        int completedRoadmapItems = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*) FROM roadmap_items ri
                        JOIN roadmaps r ON r.roadmap_id = ri.roadmap_id
                        WHERE r.user_id = ? AND ri.status = 'COMPLETED'
                        """,
                Integer.class,
                owner.userId()
        );
        double roadmapProgress = percentage(
                completedRoadmapItems,
                totalRoadmapItems
        );
        double taskProgress = percentage(completedTasks, totalTasks);
        double resourceProgress = percentage(
                completedResources,
                totalResources
        );
        double expectedOverallProgress = Math.round(
                ((roadmapProgress + taskProgress + resourceProgress) / 3.0)
                        * 100.0
        ) / 100.0;
        assertEquals(
                expectedOverallProgress,
                dashboard.path("overallProgress").asDouble()
        );
    }

    private void insertRoadmapItem(
            long roadmapId,
            String title,
            String status) {
        jdbcTemplate.update(
                """
                        INSERT INTO roadmap_items
                            (roadmap_id, item_title, sequence_order, status)
                        VALUES (?, ?, 1, ?)
                        """,
                roadmapId,
                title,
                status
        );
    }

    private int countForUser(String table, long userId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + table + " WHERE user_id = ?",
                Integer.class,
                userId
        );
    }

    private double percentage(int completed, int total) {
        return total == 0 ? 0.0 : completed * 100.0 / total;
    }

    private long createSchedule(
            Account account,
            LocalDate date,
            String title,
            String start,
            String end) throws Exception {
        HttpResponse<String> response = send(
                account.token(),
                "POST",
                "/api/study-schedules/user/" + account.userId(),
                scheduleBody(title, date.toString(), start, end)
        );
        assertEquals(201, response.statusCode());
        return readJson(response.body()).path("scheduleId").asLong();
    }

    private String scheduleBody(
            String title,
            String date,
            String start,
            String end) {
        return """
                {
                  "title": "%s",
                  "description": "Integration schedule",
                  "studyDate": "%s",
                  "startTime": "%s",
                  "endTime": "%s"
                }
                """.formatted(title, date, start, end);
    }

    private boolean containsSchedule(
            JsonNode schedules,
            long scheduleId,
            String title) {
        for (JsonNode schedule : schedules) {
            if (schedule.path("scheduleId").asLong() == scheduleId
                    && title.equals(schedule.path("title").asText())) {
                return true;
            }
        }
        return false;
    }
}
