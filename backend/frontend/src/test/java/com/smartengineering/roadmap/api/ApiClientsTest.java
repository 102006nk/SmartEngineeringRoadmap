package com.smartengineering.roadmap.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

class ApiClientsTest {
    private static final String RESOURCES = """
            [{"resourceId":7,"subjectId":5,"skillId":null,"resourceTitle":"Graph algorithms",
              "resourceType":"VIDEO","resourceUrl":"https://example.test/graphs",
              "description":"Graph fundamentals","difficulty":"BEGINNER","verified":true}]
            """;
    private static final String PROGRESS = """
            [{"progressId":9,"userId":42,"resourceId":7,"bookmarked":true,
              "completionStatus":"IN_PROGRESS","lastAccessed":null}]
            """;
    private static final String TASKS = """
            [{"taskId":31,"userId":42,"roadmapId":4,"subjectId":5,
              "taskTitle":"Review graphs","description":"Traversal practice",
              "scheduledDate":"2026-12-02","startTime":"09:00:00","endTime":"09:45:00",
              "estimatedMinutes":45,"priority":"HIGH","status":"PENDING"}]
            """;
    private static final String AUTH_RESPONSE = """
            {"token":"test-jwt","userId":42,"name":"Test Student",
             "email":"student@example.test","role":"STUDENT"}
            """;

    private final List<String> requests = new CopyOnWriteArrayList<>();
    private final List<String> authorizationHeaders = new CopyOnWriteArrayList<>();
    private HttpServer server;
    private BackendHttpClient httpClient;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().toString();
            requests.add(method + " " + path);
            authorizationHeaders.add(Objects.toString(
                    exchange.getRequestHeaders().getFirst("Authorization"), "<none>"));
            String body = "";
            int status = 200;
            if (path.equals("/api/auth/login")) {
                body = AUTH_RESPONSE;
            } else if (path.startsWith("/api/resources")) {
                body = RESOURCES;
            } else if (path.equals("/api/resource-progress") || path.endsWith("/bookmarks")) {
                body = PROGRESS;
            } else if (path.endsWith("/completed/count")) {
                body = path.startsWith("/api/tasks") ? "4" : "3";
            } else if (path.endsWith("/pending/count")) {
                body = "6";
            } else if (path.equals("/api/tasks") || path.endsWith("/today") || path.endsWith("/upcoming")) {
                body = TASKS;
            } else if (path.equals("/api/study-schedule/generate")) {
                body = "2";
            } else if (path.startsWith("/api/resource-progress/") || path.startsWith("/api/tasks/")) {
                status = 204;
            } else {
                status = 404;
                body = "not found";
            }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            if (status == 204) {
                exchange.sendResponseHeaders(status, -1);
            } else {
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
            exchange.close();
        });
        server.start();
        httpClient = new BackendHttpClient(URI.create("http://127.0.0.1:" + server.getAddress().getPort()));
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void clientsUseTheExistingControllerRoutesAndQueryNames() {
        LearningResourcesApiClient resources = new LearningResourcesApiClient(httpClient);
        BookmarksApiClient bookmarks = new BookmarksApiClient(httpClient);
        ResourceProgressApiClient progress = new ResourceProgressApiClient(httpClient);
        StudyScheduleApiClient schedule = new StudyScheduleApiClient(httpClient);
        StudyTasksApiClient tasks = new StudyTasksApiClient(httpClient);

        assertEquals(7, resources.getResources(null, null, null, "trees & graphs").join().get(0).resourceId());
        resources.getResources(5, 6, "ADVANCED", "trees & graphs").join();
        resources.getBySkill(6).join();
        assertEquals(9, bookmarks.getBookmarks().join().get(0).progressId());
        assertEquals(1, progress.getProgress().join().size());
        assertEquals(3, progress.getCompletedCount().join());
        bookmarks.addBookmark(7).join();
        bookmarks.removeBookmark(7).join();
        progress.setCompletionStatus(7, "COMPLETED").join();
        assertEquals(2, schedule.generate().join());
        assertEquals(1, schedule.getToday().join().size());
        assertEquals(1, schedule.getUpcoming().join().size());
        assertEquals(31, tasks.getTasks().join().get(0).taskId());
        assertEquals(4, tasks.getCompletedCount().join());
        assertEquals(6, tasks.getPendingCount().join());
        tasks.updateStatus(31, "COMPLETED").join();

        assertTrue(requests.contains("GET /api/resources?search=trees+%26+graphs"));
        assertTrue(requests.contains(
                "GET /api/resources?subjectId=5&skillId=6&difficulty=ADVANCED&search=trees+%26+graphs"));
        assertTrue(requests.contains("GET /api/resources/by-skill/6"));
        assertTrue(requests.contains("GET /api/resource-progress/bookmarks"));
        assertTrue(requests.contains("GET /api/resource-progress"));
        assertTrue(requests.contains("PUT /api/resource-progress/7/bookmark"));
        assertTrue(requests.contains("DELETE /api/resource-progress/7/bookmark"));
        assertTrue(requests.contains("PUT /api/resource-progress/7/status?status=COMPLETED"));
        assertTrue(requests.contains("POST /api/study-schedule/generate"));
        assertTrue(requests.contains("GET /api/study-schedule/today"));
        assertTrue(requests.contains("GET /api/study-schedule/upcoming"));
        assertTrue(requests.contains("GET /api/tasks"));
        assertTrue(requests.contains("GET /api/tasks/completed/count"));
        assertTrue(requests.contains("GET /api/tasks/pending/count"));
        assertTrue(requests.contains("PUT /api/tasks/31/status?status=COMPLETED"));
    }

    @Test
    void surfacesNonSuccessResponsesAsBackendErrors() {
        CompletionException exception = assertThrows(CompletionException.class,
                () -> httpClient.get("/not-a-route", String.class).join());

        BackendApiException apiException = (BackendApiException) exception.getCause();
        assertEquals(404, apiException.getStatusCode());
    }

    @Test
    void authenticatesWithoutATokenThenAddsBearerTokenToProtectedRequests() {
        AuthApiClient authApi = new AuthApiClient(httpClient);
        StudyTasksApiClient tasksApi = new StudyTasksApiClient(httpClient);

        AuthResponse response = authApi.login("student@example.test", "password").join();
        assertEquals(42, response.userId());
        assertEquals("<none>", authorizationHeaders.get(0));

        httpClient.setBearerToken(response.token());
        assertEquals(31, tasksApi.getTasks().join().get(0).taskId());
        assertTrue(authorizationHeaders.contains("Bearer test-jwt"));
    }
}
