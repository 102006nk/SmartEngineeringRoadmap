package com.smartengineering.roadmap.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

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
    private static final String PROFILE = """
            {"profileId":3,"userId":42,"branchId":1,"semesterId":5,
             "interests":"AI","existingSkills":"Java","careerGoal":"Software Engineer",
             "dailyStudyHours":2.50}
            """;
    private static final String CAREERS = """
            [{"careerId":1,"careerName":"Software Engineer",
              "description":"Build reliable software systems"}]
            """;
    private static final String SKILLS = """
            [{"skillId":80,"skillName":"Data Structures and Algorithms",
              "skillCategory":"Technical","description":"Core problem-solving skills"}]
            """;
    private static final String STUDENT_SKILLS = """
            [{"skillId":80,"skillName":"Data Structures and Algorithms",
              "skillCategory":"Technical","proficiency":"INTERMEDIATE",
              "learningStatus":"LEARNING"}]
            """;
    private static final String ROADMAP = """
            {"roadmapId":4,"userId":42,"roadmapTitle":"Software Engineer Learning Roadmap",
             "careerPath":"Software Engineer","description":"Personalized roadmap",
             "startDate":"2026-12-05","targetDate":"2027-06-05","status":"ACTIVE"}
            """;
    private static final String ROADMAP_ITEMS = """
            [{"itemId":21,"roadmapId":4,"skillId":80,
              "skillName":"Data Structures and Algorithms",
              "itemTitle":"Learn Data Structures and Algorithms",
              "itemDescription":"Develop the skill","sequenceOrder":1,"status":"PENDING",
              "targetDate":"2026-12-15","subjectId":1,
              "subjectName":"Data Structures","estimatedMinutes":45}]
            """;

    private final List<String> requests = new CopyOnWriteArrayList<>();
    private final List<String> requestBodies = new CopyOnWriteArrayList<>();
    private final List<String> authorizationHeaders = new CopyOnWriteArrayList<>();
    private final CountDownLatch delayedUnauthorizedRequestReceived = new CountDownLatch(1);
    private final CountDownLatch releaseDelayedUnauthorizedResponse = new CountDownLatch(1);
    private volatile boolean noActiveRoadmap;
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
            requestBodies.add(new String(
                    exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String body = "";
            int status = 200;
            if (path.equals("/api/auth/login")) {
                body = AUTH_RESPONSE;
            } else if (path.equals("/api/auth/register")) {
                body = AUTH_RESPONSE;
            } else if (path.equals("/api/profile")) {
                body = PROFILE;
            } else if (path.equals("/api/reference/branches")) {
                body = "[{\"id\":1,\"name\":\"Computer Engineering\"}]";
            } else if (path.equals("/api/reference/semesters")) {
                body = "[{\"id\":5,\"name\":\"Semester 5\"}]";
            } else if (path.equals("/api/reference/skills")) {
                body = SKILLS;
            } else if (path.equals("/api/student-skills")) {
                body = STUDENT_SKILLS;
            } else if (path.equals("/api/careers")) {
                body = CAREERS;
            } else if (path.equals("/api/careers/1/skills")) {
                body = SKILLS;
            } else if (path.equals("/api/roadmaps/active")) {
                body = noActiveRoadmap ? "" : ROADMAP;
            } else if (path.equals("/api/roadmap-conflict")) {
                status = 409;
                body = "{\"message\":\"No subjects match the student profile.\"}";
            } else if (path.equals("/api/roadmaps/4/items")) {
                body = ROADMAP_ITEMS;
            } else if (path.equals("/api/roadmaps")) {
                body = ROADMAP;
            } else if (path.startsWith("/api/student-skills/")
                    || path.startsWith("/api/roadmap-items/")
                    || path.equals("/api/profile")) {
                status = path.startsWith("/api/student-skills/") && method.equals("GET")
                        ? 200 : 204;
                body = "";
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
            } else if (path.equals("/api/delayed-unauthorized")) {
                status = 401;
                body = "expired";
                delayedUnauthorizedRequestReceived.countDown();
                try {
                    if (!releaseDelayedUnauthorizedResponse.await(5, TimeUnit.SECONDS)) {
                        status = 504;
                        body = "test timed out waiting to release delayed response";
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    status = 500;
                    body = "test interrupted";
                }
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
        resources.getResources(5, 6, "ADVANCED", "trees & graphs", "PDF").join();
        resources.getBySkill(6).join();
        assertEquals(9, bookmarks.getBookmarks().join().get(0).progressId());
        assertEquals(1, progress.getProgress().join().size());
        assertEquals(3, progress.getCompletedCount().join());
        bookmarks.addBookmark(7).join();
        bookmarks.removeBookmark(7).join();
        progress.setCompletionStatus(7, "NOT_STARTED").join();
        progress.setCompletionStatus(7, "IN_PROGRESS").join();
        progress.setCompletionStatus(7, "COMPLETED").join();
        assertEquals(2, schedule.generate().join());
        assertEquals(1, schedule.getToday().join().size());
        assertEquals(1, schedule.getUpcoming().join().size());
        assertEquals(31, tasks.getTasks().join().get(0).taskId());
        assertEquals(4, tasks.getCompletedCount().join());
        assertEquals(6, tasks.getPendingCount().join());
        tasks.updateStatus(31, "COMPLETED").join();
        tasks.reschedule(31, LocalDate.of(2026, 12, 10), LocalTime.of(10, 0)).join();

        assertTrue(requests.contains("GET /api/resources?search=trees+%26+graphs"));
        assertTrue(requests.contains(
                "GET /api/resources?subjectId=5&skillId=6&difficulty=ADVANCED&search=trees+%26+graphs"));
        assertTrue(requests.contains(
                "GET /api/resources?subjectId=5&skillId=6&difficulty=ADVANCED&search=trees+%26+graphs&type=PDF"));
        assertTrue(requests.contains("GET /api/resources/by-skill/6"));
        assertTrue(requests.contains("GET /api/resource-progress/bookmarks"));
        assertTrue(requests.contains("GET /api/resource-progress"));
        assertTrue(requests.contains("PUT /api/resource-progress/7/bookmark"));
        assertTrue(requests.contains("DELETE /api/resource-progress/7/bookmark"));
        assertTrue(requests.contains("PUT /api/resource-progress/7/status?status=COMPLETED"));
        assertTrue(requests.contains("PUT /api/resource-progress/7/status?status=NOT_STARTED"));
        assertTrue(requests.contains("PUT /api/resource-progress/7/status?status=IN_PROGRESS"));
        assertTrue(requests.contains("POST /api/study-schedule/generate"));
        assertTrue(requests.contains("GET /api/study-schedule/today"));
        assertTrue(requests.contains("GET /api/study-schedule/upcoming"));
        assertTrue(requests.contains("GET /api/tasks"));
        assertTrue(requests.contains("GET /api/tasks/completed/count"));
        assertTrue(requests.contains("GET /api/tasks/pending/count"));
        assertTrue(requests.contains("PUT /api/tasks/31/status?status=COMPLETED"));
        int rescheduleRequest = requests.indexOf("PUT /api/tasks/31/schedule");
        assertTrue(rescheduleRequest >= 0);
        assertTrue(requestBodies.get(rescheduleRequest).contains(
                "\"scheduledDate\":\"2026-12-10\""));
        assertTrue(requestBodies.get(rescheduleRequest).contains("\"startTime\":\"10:00\""));
    }

    @Test
    void surfacesNonSuccessResponsesAsBackendErrors() {
        CompletionException exception = assertThrows(CompletionException.class,
                () -> httpClient.get("/not-a-route", String.class).join());

        BackendApiException apiException = (BackendApiException) exception.getCause();
        assertEquals(404, apiException.getStatusCode());
    }

    @Test
    void displaysBackendValidationMessageInsteadOfRawErrorJson() {
        CompletionException exception = assertThrows(CompletionException.class,
                () -> httpClient.get("/api/roadmap-conflict", String.class).join());

        BackendApiException apiException = (BackendApiException) exception.getCause();
        assertEquals(409, apiException.getStatusCode());
        assertTrue(apiException.getMessage().contains(
                "No subjects match the student profile."));
    }

    @Test
    void authenticatesWithoutATokenThenAddsBearerTokenToProtectedRequests() {
        AuthApiClient authApi = new AuthApiClient(httpClient);
        StudyTasksApiClient tasksApi = new StudyTasksApiClient(httpClient);
        ReferenceApiClient referenceApi = new ReferenceApiClient(httpClient);

        AuthResponse response = authApi.login("student@example.test", "password").join();
        assertEquals(42, response.userId());
        assertEquals("<none>", authorizationHeaders.get(0));

        assertEquals(31, tasksApi.getTasks().join().get(0).taskId());
        assertEquals(1, referenceApi.getBranches().join().get(0).id());
        assertEquals(5, referenceApi.getSemesters().join().get(0).id());
        for (String request : List.of(
                "GET /api/reference/branches", "GET /api/reference/semesters")) {
            assertEquals("Bearer test-jwt",
                    authorizationHeaders.get(requests.indexOf(request)));
        }
    }

    @Test
    void lateUnauthorizedResponseDoesNotClearANewerLoginToken() throws Exception {
        httpClient.setBearerToken("old-jwt");
        var oldRequest = httpClient.get("/api/delayed-unauthorized", String.class);
        assertTrue(delayedUnauthorizedRequestReceived.await(5, TimeUnit.SECONDS));

        httpClient.setBearerToken("new-jwt");
        releaseDelayedUnauthorizedResponse.countDown();
        CompletionException failure = assertThrows(CompletionException.class, oldRequest::join);
        assertEquals(401, ((BackendApiException) failure.getCause()).getStatusCode());

        ReferenceApiClient referenceApi = new ReferenceApiClient(httpClient);
        referenceApi.getBranches().join();
        assertEquals("Bearer new-jwt",
                authorizationHeaders.get(requests.indexOf("GET /api/reference/branches")));
    }

    @Test
    void registrationStoresTheJwtAndClearingItSignsOutTheClient() {
        AuthApiClient authApi = new AuthApiClient(httpClient);
        StudyTasksApiClient tasksApi = new StudyTasksApiClient(httpClient);

        assertEquals(42, authApi.register(
                "Test Student", "student@example.test", "password-123").join().userId());
        tasksApi.getTasks().join();
        assertEquals("Bearer test-jwt",
                authorizationHeaders.get(authorizationHeaders.size() - 1));

        httpClient.setBearerToken(null);
        tasksApi.getTasks().join();
        assertEquals("<none>", authorizationHeaders.get(authorizationHeaders.size() - 1));
    }

    @Test
    void profileCareerRoadmapAndSkillClientsUseCanonicalRoutes() {
        httpClient.setBearerToken("test-jwt");
        StudentProfileApiClient profile = new StudentProfileApiClient(httpClient);
        ReferenceApiClient reference = new ReferenceApiClient(httpClient);
        CareerApiClient careers = new CareerApiClient(httpClient);
        RoadmapApiClient roadmaps = new RoadmapApiClient(httpClient);

        assertEquals(42, profile.getProfile().join().userId());
        assertEquals(1, reference.getBranches().join().get(0).id());
        assertEquals(5, reference.getSemesters().join().get(0).id());
        assertEquals("Data Structures and Algorithms",
                reference.getSkills().join().get(0).skillName());
        assertEquals(80, profile.getStudentSkills().join().get(0).skillId());
        profile.addOrUpdateSkill(80, "ADVANCED", "COMPLETED").join();
        profile.removeSkill(80).join();
        assertEquals("Software Engineer", careers.getCareers().join().get(0).careerName());
        assertEquals(80, careers.getRequiredSkills(1).join().get(0).skillId());
        assertEquals(4, roadmaps.generate(1).join().roadmapId());
        assertEquals(4, roadmaps.getActiveRoadmap().join().roadmapId());
        assertEquals(21, roadmaps.getItems(4).join().get(0).itemId());
        roadmaps.configureItem(21, 1, 45).join();
        roadmaps.updateItemStatus(21, "COMPLETED").join();

        assertTrue(requests.contains("GET /api/profile"));
        assertTrue(requests.contains("GET /api/reference/branches"));
        assertTrue(requests.contains("GET /api/reference/semesters"));
        assertTrue(requests.contains("GET /api/reference/skills"));
        assertTrue(requests.contains("GET /api/student-skills"));
        assertTrue(requests.contains("PUT /api/student-skills/80"));
        assertTrue(requests.contains("DELETE /api/student-skills/80"));
        assertTrue(requests.contains("GET /api/careers"));
        assertTrue(requests.contains("GET /api/careers/1/skills"));
        assertTrue(requests.contains("POST /api/roadmaps"));
        assertTrue(requests.contains("GET /api/roadmaps/active"));
        assertTrue(requests.contains("GET /api/roadmaps/4/items"));
        assertTrue(requests.contains("PUT /api/roadmap-items/21/configuration"));
        assertTrue(requests.contains("PUT /api/roadmap-items/21/status?status=COMPLETED"));
    }

    @Test
    void missingActiveRoadmapWithAnEmptyResponseIsNotReportedAsInvalidJson() {
        noActiveRoadmap = true;
        RoadmapApiClient roadmaps = new RoadmapApiClient(httpClient);

        assertNull(roadmaps.getActiveRoadmap().join());
    }
}
