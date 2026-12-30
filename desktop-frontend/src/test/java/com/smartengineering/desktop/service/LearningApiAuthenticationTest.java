package com.smartengineering.desktop.service;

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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LearningApiAuthenticationTest {

    private HttpServer server;
    private URI apiRoot;
    private final AtomicInteger responseStatus = new AtomicInteger(200);
    private final AtomicReference<String> requestPath = new AtomicReference<>();
    private final AtomicReference<String> requestMethod = new AtomicReference<>();
    private final AtomicReference<String> authorization = new AtomicReference<>();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/", exchange -> {
            requestPath.set(exchange.getRequestURI().getPath());
            requestMethod.set(exchange.getRequestMethod());
            authorization.set(
                    exchange.getRequestHeaders().getFirst("Authorization")
            );
            exchange.getRequestBody().readAllBytes();
            int status = responseStatus.get();
            String body = status == 401
                    ? "{\"detail\":\"Authentication is required.\"}"
                    : "/progress".equals(
                            exchange.getRequestURI().getPath()
                                    .substring(exchange.getRequestURI()
                                            .getPath().lastIndexOf('/'))
                    )
                            ? """
                                {"isBookmarked":true,
                                 "completionStatus":"COMPLETED",
                                 "lastAccessed":"2026-12-30T09:00:00"}
                                """
                            : "[]";
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            try {
                exchange.sendResponseHeaders(status, bytes.length);
                exchange.getResponseBody().write(bytes);
            } finally {
                exchange.close();
            }
        });
        server.start();
        apiRoot = URI.create(
                "http://127.0.0.1:" + server.getAddress().getPort() + "/api/"
        );
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void roadmapAndResourceCallsSendBearerAndTheAuthenticatedUserId() {
        RoadmapApiService roadmaps = new RoadmapApiService(
                session(),
                HttpClient.newHttpClient(),
                apiRoot.resolve("roadmaps/user/"),
                apiRoot.resolve("roadmaps"),
                Duration.ofSeconds(2)
        );
        LearningResourceApiService resources =
                new LearningResourceApiService(
                        session(),
                        HttpClient.newHttpClient(),
                        apiRoot.resolve("resources"),
                        Duration.ofSeconds(2)
                );

        assertTrue(roadmaps.getRoadmaps().join().isEmpty());
        assertEquals("/api/roadmaps/user/27", requestPath.get());
        assertEquals("GET", requestMethod.get());
        assertEquals("Bearer test-token", authorization.get());

        assertTrue(resources.getResources().join().isEmpty());
        assertEquals("/api/resources/user/27", requestPath.get());
        assertEquals("GET", requestMethod.get());
        assertEquals("Bearer test-token", authorization.get());

        resources.updateProgress(8, true, "COMPLETED").join();
        assertEquals("/api/resources/user/27/8/progress", requestPath.get());
        assertEquals("PUT", requestMethod.get());
        assertEquals("Bearer test-token", authorization.get());

        responseStatus.set(401);
        CompletionException error = assertThrows(
                CompletionException.class,
                () -> roadmaps.getRoadmaps().join()
        );
        assertTrue(AuthenticationApiService.isInvalidSessionError(error));
        assertEquals("Bearer test-token", authorization.get());

        error = assertThrows(
                CompletionException.class,
                () -> resources.getResources().join()
        );
        assertTrue(AuthenticationApiService.isInvalidSessionError(error));
    }

    private AuthSession session() {
        return new AuthSession(
                "test-token",
                27,
                "Test Student",
                "student@example.invalid",
                "STUDENT",
                Instant.now().plusSeconds(600)
        );
    }
}
