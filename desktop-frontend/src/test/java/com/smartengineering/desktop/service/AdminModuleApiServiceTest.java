package com.smartengineering.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.AuthSession;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Instant;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminModuleApiServiceTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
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
    void subjectCrudUsesAdminEndpointsMethodsHeadersAndCompatibleJson()
            throws Exception {
        List<String> requests = new java.util.concurrent.CopyOnWriteArrayList<>();
        AtomicReference<String> postBody = new AtomicReference<>();
        AtomicReference<String> putBody = new AtomicReference<>();
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );
        server.createContext("/api/admin/subjects", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes());
            requests.add(exchange.getRequestMethod() + " "
                    + exchange.getRequestURI().getPath() + " "
                    + exchange.getRequestHeaders().getFirst("Authorization"));
            if ("POST".equals(exchange.getRequestMethod())) {
                postBody.set(body);
            } else if ("PUT".equals(exchange.getRequestMethod())) {
                putBody.set(body);
            }
            byte[] response = "POST".equals(exchange.getRequestMethod())
                    ? "17".getBytes()
                    : "GET".equals(exchange.getRequestMethod())
                    ? """
                      [{"subjectId":17,"branchId":2,"semesterId":5,
                        "code":"CS501","name":"Data Structures",
                        "credits":4.0,"description":"Algorithms"}]
                      """.getBytes()
                    : new byte[0];
            exchange.sendResponseHeaders(200, response.length);
            if (response.length > 0) {
                exchange.getResponseBody().write(response);
            }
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

            JsonNode subjects = api.get("subjects").get();
            assertEquals(17, subjects.get(0).path("subjectId").asInt());
            assertEquals("CS501", subjects.get(0).path("code").asText());
            api.post("subjects", """
                    {"branchId":2,"semesterId":5,"code":"CS501",
                     "name":"Data Structures","credits":4.0,
                     "description":"Algorithms"}
                    """).get();
            api.put("subjects/17", """
                    {"branchId":2,"semesterId":5,"code":"CS501",
                     "name":"Data Structures","credits":4.0,
                     "description":"Algorithms"}
                    """).get();
            api.delete("subjects/17").get();

            assertEquals(List.of(
                    "GET /api/admin/subjects Bearer test-token",
                    "POST /api/admin/subjects Bearer test-token",
                    "PUT /api/admin/subjects/17 Bearer test-token",
                    "DELETE /api/admin/subjects/17 Bearer test-token"
            ), requests);
            assertTrue(postBody.get().contains("\"branchId\":2"));
            assertTrue(postBody.get().contains("\"credits\":4.0"));
            assertEquals(postBody.get(), putBody.get());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void careerRoadmapAndItemCrudUseBackendRoutesAndRequestFields()
            throws Exception {
        List<String> requests = new java.util.concurrent.CopyOnWriteArrayList<>();
        java.util.Map<String, String> requestBodies =
                new java.util.concurrent.ConcurrentHashMap<>();
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );
        server.createContext("/api/admin/", exchange -> {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            String authorization = exchange.getRequestHeaders()
                    .getFirst("Authorization");
            String body = new String(
                    exchange.getRequestBody().readAllBytes(),
                    java.nio.charset.StandardCharsets.UTF_8
            );
            requests.add(method + " " + path + " " + authorization);
            if (!body.isBlank()) requestBodies.put(method + " " + path, body);

            byte[] response = switch (path) {
                case "/api/admin/content" -> """
                        {"careers":[],"roadmaps":[],"resources":[],"skills":[]}
                        """.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                case "/api/admin/content/roadmap-items" ->
                        "[]".getBytes(java.nio.charset.StandardCharsets.UTF_8);
                default -> "POST".equals(method)
                        ? "23".getBytes(java.nio.charset.StandardCharsets.UTF_8)
                        : new byte[0];
            };
            exchange.sendResponseHeaders(200, response.length);
            if (response.length > 0) exchange.getResponseBody().write(response);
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
            String careerBody =
                    "{\"name\":\"Data Engineer\",\"description\":\"Data\"}";
            String roadmapBody = """
                    {"userId":42,"title":"Data plan",
                     "careerPath":"Data Engineer","description":"Plan",
                     "startDate":"2026-01-01","targetDate":"2026-06-01",
                     "status":"ACTIVE"}
                    """;
            String itemBody = """
                    {"roadmapId":9,"skillId":6,"title":"Learn Java",
                     "description":"Core language","sequenceOrder":2,
                     "status":"IN_PROGRESS","targetDate":"2026-05-01",
                     "subjectId":8,"estimatedMinutes":45}
                    """;

            assertTrue(api.get("content").get().path("careers").isArray());
            assertTrue(api.get("content/roadmap-items").get().isArray());
            api.post("content/careers", careerBody).get();
            api.put("content/careers/3", careerBody).get();
            api.delete("content/careers/3").get();
            api.post("content/roadmaps", roadmapBody).get();
            api.put("content/roadmaps/9", roadmapBody).get();
            api.delete("content/roadmaps/9").get();
            api.post("content/roadmap-items", itemBody).get();
            api.put("content/roadmap-items/77", itemBody).get();
            api.delete("content/roadmap-items/77").get();

            assertEquals(List.of(
                    "GET /api/admin/content Bearer test-token",
                    "GET /api/admin/content/roadmap-items Bearer test-token",
                    "POST /api/admin/content/careers Bearer test-token",
                    "PUT /api/admin/content/careers/3 Bearer test-token",
                    "DELETE /api/admin/content/careers/3 Bearer test-token",
                    "POST /api/admin/content/roadmaps Bearer test-token",
                    "PUT /api/admin/content/roadmaps/9 Bearer test-token",
                    "DELETE /api/admin/content/roadmaps/9 Bearer test-token",
                    "POST /api/admin/content/roadmap-items Bearer test-token",
                    "PUT /api/admin/content/roadmap-items/77 Bearer test-token",
                    "DELETE /api/admin/content/roadmap-items/77 Bearer test-token"
            ), requests);
            assertEquals(MAPPER.readTree(careerBody),
                    MAPPER.readTree(requestBodies.get(
                            "POST /api/admin/content/careers")));
            assertEquals(MAPPER.readTree(roadmapBody),
                    MAPPER.readTree(requestBodies.get(
                            "PUT /api/admin/content/roadmaps/9")));
            assertEquals(MAPPER.readTree(itemBody),
                    MAPPER.readTree(requestBodies.get(
                            "POST /api/admin/content/roadmap-items")));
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
