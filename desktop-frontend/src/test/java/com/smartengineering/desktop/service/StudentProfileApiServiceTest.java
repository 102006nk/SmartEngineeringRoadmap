package com.smartengineering.desktop.service;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.StudentProfileApiService.StudentSkill;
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
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StudentProfileApiServiceTest {

    private HttpServer server;
    private URI baseUri;
    private final AtomicReference<String> requestPath = new AtomicReference<>();
    private final AtomicReference<String> authorization = new AtomicReference<>();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );
        server.createContext("/api/student-skills", exchange -> {
            requestPath.set(exchange.getRequestURI().getPath());
            authorization.set(
                    exchange.getRequestHeaders().getFirst("Authorization")
            );
            byte[] body = """
                    [{
                      "skillId": 4,
                      "skillName": "Java",
                      "skillCategory": "Technical",
                      "proficiency": "INTERMEDIATE",
                      "learningStatus": "LEARNING"
                    }]
                    """.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.start();
        baseUri = URI.create(
                "http://127.0.0.1:" + server.getAddress().getPort() + "/api"
        );
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void loadsSkillsForTheAuthenticatedStudent() {
        StudentProfileApiService service = new StudentProfileApiService(
                session(),
                HttpClient.newHttpClient(),
                baseUri,
                Duration.ofSeconds(2)
        );

        assertEquals(
                List.of(new StudentSkill(
                        4,
                        "Java",
                        "Technical",
                        "INTERMEDIATE",
                        "LEARNING"
                )),
                service.getStudentSkills().join()
        );
        assertEquals("/api/student-skills", requestPath.get());
        assertEquals("Bearer test-token", authorization.get());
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
