package com.smartengineering.backend.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.backend.ai.client.GeminiClient.ChatTurn;
import com.smartengineering.backend.ai.client.GeminiClient.GeminiRequest;
import com.smartengineering.backend.ai.client.GeminiClient.GeminiResponse;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiInvalidResponseException;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiRateLimitException;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiUnavailableException;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiUpstreamException;
import com.smartengineering.backend.ai.client.HttpGeminiClient;
import com.smartengineering.backend.ai.config.GeminiProperties;
import com.smartengineering.backend.ai.prompt.AiResponseSchemas;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HttpGeminiClientTest {

    private HttpServer server;
    private int port;
    private final ObjectMapper mapper = new ObjectMapper();
    private final AtomicReference<String> capturedKeyHeader = new AtomicReference<>();
    private final AtomicReference<String> capturedUri = new AtomicReference<>();
    private final AtomicReference<String> capturedMethod = new AtomicReference<>();
    private final AtomicReference<String> capturedBody = new AtomicReference<>();
    private final AtomicInteger requestCount = new AtomicInteger();
    private volatile int responseStatus = 200;
    private volatile String responseBody = "";

    @BeforeEach
    void startStubServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        port = server.getAddress().getPort();
        server.createContext("/", exchange -> {
            requestCount.incrementAndGet();
            capturedKeyHeader.set(exchange.getRequestHeaders().getFirst("x-goog-api-key"));
            capturedUri.set(exchange.getRequestURI().toString());
            capturedMethod.set(exchange.getRequestMethod());
            capturedBody.set(new String(
                    exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(responseStatus, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
    }

    @AfterEach
    void stopStubServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sendsApiKeyInHeaderAndParsesStructuredResponseAndUsage() {
        responseStatus = 200;
        responseBody = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          { "text": "{\\"overview\\":\\"Binary trees overview\\"}" }
                        ]
                      }
                    }
                  ],
                  "usageMetadata": {
                    "promptTokenCount": 42,
                    "candidatesTokenCount": 19
                  }
                }
                """;
        HttpGeminiClient client = newClient(true, "test-secret-key-123");
        AiResponseSchemas schemas = new AiResponseSchemas(mapper);

        GeminiResponse response = client.generate(
                GeminiRequest.structured(
                        "System rule",
                        "Explain trees",
                        schemas.subjectNotesSchema(),
                        0.3
                )
        );

        assertEquals("test-secret-key-123", capturedKeyHeader.get());
        assertFalse(capturedUri.get().contains("test-secret-key-123"));
        assertEquals(
                "/v1beta/models/gemini-3.5-flash-lite:generateContent",
                capturedUri.get()
        );
        assertEquals("POST", capturedMethod.get());
        assertTrue(capturedBody.get().contains("\"responseMimeType\":\"application/json\""));
        assertTrue(capturedBody.get().contains("\"systemInstruction\""));
        assertFalse(capturedBody.get().contains("\"temperature\""));
        assertEquals("{\"overview\":\"Binary trees overview\"}", response.text());
        assertEquals("gemini-3.5-flash-lite", response.modelName());
        assertEquals(42, response.promptTokens());
        assertEquals(19, response.outputTokens());
    }

    @Test
    void normalizesAssistantRoleToModelInChatTurns() {
        responseStatus = 200;
        responseBody = """
                {
                  "candidates": [
                    { "content": { "parts": [ { "text": "Follow-up reply" } ] } }
                  ]
                }
                """;
        HttpGeminiClient client = newClient(true, "key");

        GeminiResponse response = client.generate(
                GeminiRequest.chat(
                        "Be helpful",
                        List.of(
                                new ChatTurn("USER", "Hi"),
                                new ChatTurn("ASSISTANT", "Hello!"),
                                new ChatTurn("user", "Help me with DBMS")
                        ),
                        0.4
                )
        );

        assertEquals("Follow-up reply", response.text());
        assertTrue(capturedBody.get().contains("\"role\":\"model\""));
    }

    @Test
    void throwsUnavailableWhenDisabledOrMissingKey() {
        HttpGeminiClient disabled = newClient(false, "some-key");
        assertFalse(disabled.isReady());
        assertThrows(
                AiUnavailableException.class,
                () -> disabled.generate(GeminiRequest.chat("sys", List.of(new ChatTurn("user", "hi")), 0.2))
        );

        HttpGeminiClient missingKey = newClient(true, "");
        assertFalse(missingKey.isReady());
        assertThrows(
                AiUnavailableException.class,
                () -> missingKey.generate(GeminiRequest.chat("sys", List.of(new ChatTurn("user", "hi")), 0.2))
        );
    }

    @Test
    void mapsUpstream429AndEmptyCandidatesSafely() {
        responseStatus = 429;
        responseBody = "{\"error\":{\"message\":\"quota exceeded\"}}";
        HttpGeminiClient client = newClient(true, "secret-key");

        assertThrows(
                AiRateLimitException.class,
                () -> client.generate(GeminiRequest.chat("sys", List.of(new ChatTurn("user", "hi")), 0.2))
        );

        responseStatus = 200;
        responseBody = "{\"candidates\":[]}";
        assertThrows(
                AiInvalidResponseException.class,
                () -> client.generate(GeminiRequest.chat("sys", List.of(new ChatTurn("user", "hi")), 0.2))
        );
    }

    @Test
    void retries503OnceAndLogsOnlyRedactedUpstreamDetails() {
        responseStatus = 503;
        responseBody = """
                {"error":{"status":"UNAVAILABLE",
                          "message":"Service overloaded for secret-key"}}
                """;
        HttpGeminiClient client = newClient(true, "secret-key");
        List<String> warningMessages = new ArrayList<>();
        Logger logger = Logger.getLogger(HttpGeminiClient.class.getName());
        Handler handler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (isLoggable(record)) {
                    warningMessages.add(record.getMessage());
                }
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        logger.addHandler(handler);
        try {
            AiUpstreamException exception = assertThrows(
                    AiUpstreamException.class,
                    () -> client.generate(GeminiRequest.chat(
                            "sys", List.of(new ChatTurn("user", "hi")), 0.2))
            );
            assertEquals(
                    "Gemini AI service is temporarily unavailable (HTTP 503).",
                    exception.getMessage()
            );
        } finally {
            logger.removeHandler(handler);
        }

        assertEquals(2, requestCount.get());
        assertEquals(2, warningMessages.size());
        assertTrue(warningMessages.get(0).contains("UNAVAILABLE"));
        assertTrue(warningMessages.get(0).contains("Service overloaded for [REDACTED]"));
        assertFalse(warningMessages.stream().anyMatch(message ->
                message.contains("secret-key")));
    }

    @Test
    void redactsKeyFromUpstreamDiagnosticAndExplainsNotFound() {
        HttpGeminiClient client = newClient(true, "secret-key");
        responseStatus = 404;
        responseBody = "{\"error\":{\"status\":\"NOT_FOUND\",\"message\":\"Missing secret-key model\"}}";
        List<String> warningMessages = new ArrayList<>();
        Logger logger = Logger.getLogger(HttpGeminiClient.class.getName());
        Handler handler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (isLoggable(record)) {
                    warningMessages.add(record.getMessage());
                }
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        logger.addHandler(handler);
        try {
            AiUpstreamException exception = assertThrows(
                    AiUpstreamException.class,
                    () -> client.generate(GeminiRequest.chat(
                            "sys", List.of(new ChatTurn("user", "hi")), 0.2))
            );
            assertEquals(
                    "Gemini model or endpoint was not found (HTTP 404). Check GEMINI_MODEL and GEMINI_BASE_URL.",
                    exception.getMessage()
            );
            assertFalse(exception.getMessage().contains("secret-key"));
        } finally {
            logger.removeHandler(handler);
        }
        assertEquals(1, warningMessages.size());
        assertTrue(warningMessages.get(0).contains("NOT_FOUND"));
        assertTrue(warningMessages.get(0).contains("Missing [REDACTED] model"));
        assertFalse(warningMessages.get(0).contains("secret-key"));
    }

    @Test
    void defaultsToGoogleGeminiV1betaAndSupportedModel() {
        GeminiProperties properties = new GeminiProperties();

        assertEquals(
                "https://generativelanguage.googleapis.com/v1beta",
                properties.getBaseUrl()
        );
        assertEquals("gemini-3.5-flash-lite", properties.getModel());
        assertFalse(properties.isEnabled());
        assertFalse(properties.isConfigured());
        assertFalse(properties.isReady());
    }

    private HttpGeminiClient newClient(boolean enabled, String apiKey) {
        GeminiProperties properties = new GeminiProperties();
        properties.setEnabled(enabled);
        properties.setApiKey(apiKey);
        properties.setModel("gemini-3.5-flash-lite");
        properties.setBaseUrl("http://127.0.0.1:" + port + "/v1beta");
        properties.setTimeoutSeconds(5);
        return new HttpGeminiClient(
                properties,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build(),
                mapper
        );
    }
}
