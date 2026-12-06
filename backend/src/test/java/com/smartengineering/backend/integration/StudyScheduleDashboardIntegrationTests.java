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
        long scheduleId = readJson(created.body())
                .path("scheduleId")
                .asLong();
        assertTrue(scheduleId > 0);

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
