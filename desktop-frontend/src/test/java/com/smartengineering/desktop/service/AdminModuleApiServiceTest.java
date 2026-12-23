package com.smartengineering.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.smartengineering.desktop.model.AuthSession;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Instant;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminModuleApiServiceTest {

    private static final AuthSession SESSION = new AuthSession(
            "test-token",
            42,
            "Test Admin",
            "admin@example.invalid",
            "ADMIN",
            Instant.now().plusSeconds(600)
    );

    @Test
    void readsJsonAndCsvWithTheAdminAuthorizationHeader() throws Exception {
        AtomicReference<String> authorization = new AtomicReference<>();
        AtomicReference<String> requestBody = new AtomicReference<>();
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );
        server.createContext("/api/admin/content", exchange -> {
            authorization.set(exchange.getRequestHeaders()
                    .getFirst("Authorization"));
            exchange.sendResponseHeaders(200, 2);
            exchange.getResponseBody().write("[]".getBytes());
            exchange.close();
        });
        server.createContext("/api/admin/reports/users.csv", exchange -> {
            byte[] body = "User ID,Name\n1,Test\n".getBytes();
            exchange.getResponseHeaders().add("Content-Type", "text/csv");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.createContext("/api/admin/skills", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes()));
            byte[] body = "1".getBytes();
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.createContext("/api/admin/semesters", exchange -> {
            byte[] body = "{\"detail\":\"semesterNumber: must be between 1 and 8\"}"
                    .getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(400, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.createContext("/api/admin/content/careers", exchange -> {
            byte[] body = "{\"detail\":\"A career with this name already exists.\"}"
                    .getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(409, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            URI baseUri = URI.create(
                    "http://127.0.0.1:" + server.getAddress().getPort()
                            + "/api/admin/"
            );
            AdminModuleApiService api = new AdminModuleApiService(
                    SESSION,
                    HttpClient.newHttpClient(),
                    baseUri
            );

            JsonNode json = api.get("content").get();
            assertTrue(json.isArray());
            assertEquals(
                    "Bearer test-token",
                    authorization.get()
            );
            assertEquals(
                    "User ID,Name\n1,Test\n",
                    api.getCsv("reports/users.csv").get()
            );
            api.post("skills", "{\"name\":\"Audit Skill\"}").get();
            assertEquals(
                    "{\"name\":\"Audit Skill\"}",
                    requestBody.get()
            );
            assertEquals(
                    "semesterNumber: must be between 1 and 8",
                    AdminModuleApiService.userMessage(
                            api.post("semesters", "{\"semesterNumber\":9}")
                                    .handle((ignored, error) -> error)
                                    .get()
                    )
            );
            assertEquals(
                    "A career with this name already exists.",
                    AdminModuleApiService.userMessage(
                            api.post("content/careers", "{\"name\":\"Duplicate\"}")
                                    .handle((ignored, error) -> error)
                                    .get()
                    )
            );
        } finally {
            server.stop(0);
        }
    }

    @Test
    void debugDiagnosticsLogRequestsAndResponsesWithSensitiveValuesRedacted()
            throws Exception {
        StringBuilder captured = new StringBuilder();
        Logger logger = Logger.getLogger(AdminModuleApiService.class.getName());
        Level previousLevel = logger.getLevel();
        Handler handler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (isLoggable(record)) {
                    captured.append(record.getMessage()).append('\n');
                }
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        };
        handler.setLevel(Level.FINE);
        logger.setLevel(Level.FINE);
        logger.addHandler(handler);

        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );
        server.createContext("/api/admin/content/resources", exchange -> {
            exchange.getRequestBody().readAllBytes();
            byte[] body = """
                    {"detail":"Resource type is invalid",
                     "email":"private@example.invalid",
                     "accessToken":"response-secret"}
                    """.getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(400, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            URI baseUri = URI.create(
                    "http://127.0.0.1:" + server.getAddress().getPort()
                            + "/api/admin/"
            );
            AdminModuleApiService api = new AdminModuleApiService(
                    SESSION,
                    HttpClient.newHttpClient(),
                    baseUri
            );
            api.post(
                    "content/resources",
                    """
                    {"title":"Test resource","email":"private@example.invalid",
                     "password":"request-secret"}
                    """
            ).handle((ignored, error) -> error).get();

            String logs = captured.toString();
            assertTrue(logs.contains(
                    "Admin API request method=POST url=" + baseUri
                            + "content/resources"));
            assertTrue(logs.contains("status=400"));
            assertTrue(logs.contains("Resource type is invalid"));
            assertTrue(logs.contains("[redacted]"));
            assertTrue(!logs.contains("private@example.invalid"));
            assertTrue(!logs.contains("request-secret"));
            assertTrue(!logs.contains("response-secret"));
            assertTrue(!logs.contains("test-token"));
        } finally {
            server.stop(0);
            logger.removeHandler(handler);
            logger.setLevel(previousLevel);
        }
    }
}
