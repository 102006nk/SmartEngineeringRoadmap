package com.smartengineering.desktop.service;

import com.smartengineering.desktop.model.AdminOverview;
import com.smartengineering.desktop.model.AuthSession;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminDashboardApiServiceTest {

    private static final String OVERVIEW_JSON = """
            {
              "totalUsers": 120,
              "totalBranches": 8,
              "totalSemesters": 8,
              "totalSubjects": 96,
              "totalCareerPaths": 14,
              "totalSkills": 75,
              "totalLearningResources": 240
            }
            """;

    private HttpServer server;
    private URI overviewUri;
    private final AtomicInteger responseStatus = new AtomicInteger(200);
    private final AtomicReference<String> responseBody =
            new AtomicReference<>(OVERVIEW_JSON);
    private final AtomicReference<String> requestMethod =
            new AtomicReference<>();
    private final AtomicReference<String> requestPath =
            new AtomicReference<>();
    private final AtomicBoolean authorizationPresent =
            new AtomicBoolean();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );
        server.createContext("/api/admin/dashboard/overview", exchange -> {
            requestMethod.set(exchange.getRequestMethod());
            requestPath.set(exchange.getRequestURI().getPath());
            authorizationPresent.set(
                    exchange.getRequestHeaders()
                            .containsKey("Authorization")
            );

            byte[] body = responseBody.get().getBytes(StandardCharsets.UTF_8);
            try {
                exchange.sendResponseHeaders(responseStatus.get(), body.length);
                exchange.getResponseBody().write(body);
            } finally {
                exchange.close();
            }
        });
        server.start();
        overviewUri = URI.create(
                "http://127.0.0.1:" + server.getAddress().getPort()
                        + "/api/admin/dashboard/overview"
        );
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void loadsAllSevenCountsAndAttachesTheAuthenticatedSession() {
        AdminOverview overview = service().getOverview().join();

        assertEquals(120, overview.totalUsers());
        assertEquals(8, overview.totalBranches());
        assertEquals(8, overview.totalSemesters());
        assertEquals(96, overview.totalSubjects());
        assertEquals(14, overview.totalCareerPaths());
        assertEquals(75, overview.totalSkills());
        assertEquals(240, overview.totalLearningResources());
        assertEquals("GET", requestMethod.get());
        assertEquals("/api/admin/dashboard/overview", requestPath.get());
        assertTrue(authorizationPresent.get());
    }

    @Test
    void mapsUnauthorizedAndForbiddenResponsesClearly() {
        assertHttpError(
                401,
                "Your admin session has expired. Please sign in again."
        );
        assertHttpError(
                403,
                "Your account does not have permission to access the Admin Dashboard."
        );
    }

    @Test
    void rejectsIncompleteOverviewResponses() {
        responseBody.set("""
                {"totalUsers":120}
                """);

        CompletionException error = assertThrows(
                CompletionException.class,
                () -> service().getOverview().join()
        );

        assertTrue(
                AdminDashboardApiService.userMessage(error)
                        .contains("invalid Admin Dashboard response")
        );
    }

    @Test
    void reusesTheAuthenticationBackendUrlConfiguration() {
        assertEquals(
                URI.create(
                        "http://localhost:8080/api/admin/dashboard/overview"
                ),
                AdminDashboardApiService.overviewUriFor(null)
        );
        assertEquals(
                URI.create(
                        "https://api.example.test/gateway/api/admin/dashboard/overview"
                ),
                AdminDashboardApiService.overviewUriFor(
                        "https://api.example.test/gateway/"
                )
        );
    }

    private void assertHttpError(int status, String expectedMessage) {
        responseStatus.set(status);

        CompletionException error = assertThrows(
                CompletionException.class,
                () -> service().getOverview().join()
        );

        assertTrue(
                AdminDashboardApiService.userMessage(error)
                        .contains(expectedMessage)
        );
    }

    private AdminDashboardApiService service() {
        return new AdminDashboardApiService(
                session(),
                HttpClient.newHttpClient(),
                overviewUri,
                Duration.ofSeconds(2)
        );
    }

    private AuthSession session() {
        return new AuthSession(
                "test-session",
                27,
                "Test Admin",
                "admin@example.invalid",
                "ADMIN",
                Instant.now().plusSeconds(600)
        );
    }
}
