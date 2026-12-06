package com.smartengineering.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.DashboardApiService.ApiResponseException;
import com.smartengineering.desktop.service.DashboardApiService.ProgressSummary;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashboardApiServiceTest {

    private static final String DASHBOARD_JSON = """
            {
              "totalRoadmaps": 2,
              "completedRoadmaps": 1,
              "totalTasks": 4,
              "completedTasks": 2,
              "pendingTasks": 2,
              "totalResources": 3,
              "completedResources": 1,
              "todayScheduleCount": 1,
              "upcomingScheduleCount": 2,
              "completedScheduleCount": 1,
              "overallProgress": 42.5
            }
            """;
    private static final String PROGRESS_JSON = """
            {
              "completedItems": 0,
              "completionPercentage": 0.0,
              "pendingItems": 0,
              "totalItems": 0
            }
            """;

    private HttpServer server;
    private URI baseUri;
    private final AtomicInteger statusCode = new AtomicInteger(200);
    private final AtomicInteger requestCount = new AtomicInteger();
    private final AtomicReference<String> responseBody =
            new AtomicReference<>(DASHBOARD_JSON);
    private final AtomicReference<String> lastPath = new AtomicReference<>();
    private final AtomicReference<String> lastAuthorization =
            new AtomicReference<>();
    private volatile long responseDelayMillis;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );
        server.createContext("/api/dashboard", exchange -> {
            requestCount.incrementAndGet();
            lastPath.set(exchange.getRequestURI().getPath());
            lastAuthorization.set(
                    exchange.getRequestHeaders().getFirst("Authorization")
            );

            if (responseDelayMillis > 0) {
                try {
                    Thread.sleep(responseDelayMillis);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    exchange.close();
                    return;
                }
            }

            byte[] body = responseBody.get().getBytes(
                    java.nio.charset.StandardCharsets.UTF_8
            );
            try {
                exchange.sendResponseHeaders(statusCode.get(), body.length);
                exchange.getResponseBody().write(body);
            } catch (IOException ignored) {
                // The timeout test intentionally closes the client connection.
            } finally {
                exchange.close();
            }
        });
        server.start();
        baseUri = URI.create(
                "http://127.0.0.1:" + server.getAddress().getPort()
                        + "/api/dashboard"
        );
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void parsesDashboardResponseAndSendsCurrentSession() {
        JsonNode dashboard = service().getDashboardSummary().join();

        assertEquals(2, dashboard.path("totalRoadmaps").asInt());
        assertEquals(42.5, dashboard.path("overallProgress").asDouble());
        assertEquals(
                "/api/dashboard/27",
                lastPath.get()
        );
        assertEquals("Bearer test-token", lastAuthorization.get());
    }

    @Test
    void parsesAnEmptyProgressSummaryAsZeroProgress() {
        responseBody.set(PROGRESS_JSON);

        ProgressSummary summary = service().getTaskProgress().join();

        assertEquals(0, summary.totalItems());
        assertEquals(0, summary.completedItems());
        assertEquals(0.0, summary.completionPercentage());
    }

    @Test
    void mapsCommonHttpErrorsToSafeMessages() {
        assertHttpError(400, "The dashboard request was invalid.");
        assertHttpError(401, "Your session has expired.");
        assertHttpError(403, "You do not have permission");
        assertHttpError(404, "requested dashboard data was not found");
        assertHttpError(500, "server encountered an error");
    }

    @Test
    void rejectsEmptyNullAndIncompleteDashboardResponses() {
        for (String invalidBody : new String[] {"", "null", "{}"}) {
            responseBody.set(invalidBody);
            CompletionException error = assertThrows(
                    CompletionException.class,
                    () -> service().getDashboardSummary().join()
            );
            assertTrue(
                    DashboardApiService.userMessage(error)
                            .contains("invalid response")
            );
        }
    }

    @Test
    void rejectsMissingProgressFieldsInsteadOfReturningZeroes() {
        responseBody.set("{}");

        CompletionException error = assertThrows(
                CompletionException.class,
                () -> service().getResourceProgress().join()
        );

        assertTrue(
                DashboardApiService.userMessage(error)
                        .contains("invalid response")
        );
    }

    @Test
    void reportsConnectionFailureWithoutExposingExceptionDetails() {
        URI stoppedServerUri = baseUri;
        server.stop(0);
        server = null;
        DashboardApiService unavailableService = new DashboardApiService(
                session(),
                HttpClient.newHttpClient(),
                stoppedServerUri,
                Duration.ofSeconds(2)
        );

        CompletionException error = assertThrows(
                CompletionException.class,
                () -> unavailableService.getDashboardSummary().join()
        );

        assertEquals(
                "Cannot connect to the server. Please check whether the backend is running.",
                DashboardApiService.userMessage(error)
        );
    }

    @Test
    void reportsRequestTimeoutClearly() {
        responseDelayMillis = 500;
        DashboardApiService shortTimeoutService = new DashboardApiService(
                session(),
                HttpClient.newHttpClient(),
                baseUri,
                Duration.ofMillis(100)
        );

        CompletionException error = assertThrows(
                CompletionException.class,
                () -> shortTimeoutService.getDashboardSummary().join()
        );

        assertTrue(
                DashboardApiService.userMessage(error)
                        .contains("taking too long")
        );
    }

    @Test
    void retrySucceedsAfterAnExplicitSecondRequest() {
        statusCode.set(500);
        DashboardApiService api = service();
        assertThrows(
                CompletionException.class,
                () -> api.getDashboardSummary().join()
        );

        statusCode.set(200);
        JsonNode dashboard = api.getDashboardSummary().join();

        assertEquals(2, requestCount.get());
        assertEquals(2, dashboard.path("totalRoadmaps").asInt());
    }

    @Test
    void rejectsMissingSessionAndInvalidUserId() {
        assertThrows(
                NullPointerException.class,
                () -> new DashboardApiService(null)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> new AuthSession(
                        "test-token",
                        0,
                        "Test Student",
                        "student@example.invalid",
                        "STUDENT",
                        Instant.now().plusSeconds(60)
                )
        );
        assertNull(lastPath.get());
    }

    private void assertHttpError(int status, String expectedMessage) {
        statusCode.set(status);

        CompletionException error = assertThrows(
                CompletionException.class,
                () -> service().getDashboardSummary().join()
        );

        assertTrue(error.getCause() instanceof ApiResponseException);
        assertEquals(
                status,
                ((ApiResponseException) error.getCause()).statusCode()
        );
        assertTrue(
                DashboardApiService.userMessage(error)
                        .toLowerCase()
                        .contains(expectedMessage.toLowerCase())
        );
    }

    private DashboardApiService service() {
        return new DashboardApiService(
                session(),
                HttpClient.newHttpClient(),
                baseUri,
                Duration.ofSeconds(2)
        );
    }

    private AuthSession session() {
        return new AuthSession(
                "test-token",
                27,
                "Test Student",
                "student@example.invalid",
                "STUDENT",
                Instant.now().plusSeconds(60)
        );
    }
}
