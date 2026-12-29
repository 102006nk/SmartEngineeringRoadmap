package com.smartengineering.backend.ai.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiInvalidResponseException;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiRateLimitException;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiUnavailableException;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiUpstreamException;
import com.smartengineering.backend.ai.config.GeminiProperties;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.logging.Level;
import java.util.logging.Logger;

@Component
@Profile("!roadmap")
public class HttpGeminiClient implements GeminiClient {

    private static final Logger LOGGER =
            Logger.getLogger(HttpGeminiClient.class.getName());
    private static final int MAX_ATTEMPTS = 2;
    private static final long RETRY_BACKOFF_MILLIS = 350L;

    private final GeminiProperties properties;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public HttpGeminiClient(
            GeminiProperties properties,
            @Qualifier("geminiHttpClient") HttpClient httpClient,
            @Qualifier("aiObjectMapper") ObjectMapper objectMapper) {
        this.properties = properties;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean isReady() {
        return properties.isReady();
    }

    @Override
    public String modelName() {
        return properties.getModel();
    }

    @Override
    public GeminiResponse generate(GeminiRequest request) {
        if (!properties.isReady()) {
            throw new AiUnavailableException(
                    "Google Gemini AI is currently disabled or not configured on the backend."
            );
        }

        URI uri = endpointUri();
        String payload = buildPayload(request);
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(properties.getTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("x-goog-api-key", properties.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();

        AiUpstreamException lastFailure = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                HttpResponse<String> response = httpClient.send(
                        httpRequest,
                        HttpResponse.BodyHandlers.ofString()
                );
                int status = response.statusCode();
                if (status >= 200 && status < 300) {
                    return parseResponse(response.body());
                }
                LOGGER.warning("Gemini API request failed with HTTP " + status
                        + safeUpstreamDiagnostic(response.body()));
                if (status == 429) {
                    if (attempt < MAX_ATTEMPTS) {
                        pauseBeforeRetry();
                        continue;
                    }
                    throw new AiRateLimitException(
                            "Gemini AI quota or rate limit was exceeded. Please try again shortly."
                    );
                }
                if (status == 503 || status == 502 || status == 504) {
                    lastFailure = new AiUpstreamException(
                            "Gemini AI service is temporarily unavailable (HTTP " + status + ")."
                    );
                    if (attempt < MAX_ATTEMPTS) {
                        pauseBeforeRetry();
                        continue;
                    }
                    throw lastFailure;
                }
                if (status == 401 || status == 403) {
                    throw new AiUnavailableException(
                            "Gemini AI credentials were rejected by the upstream service."
                    );
                }
                if (status == 404) {
                    throw new AiUpstreamException(
                            "Gemini model or endpoint was not found (HTTP 404). Check GEMINI_MODEL and GEMINI_BASE_URL."
                    );
                }
                throw new AiUpstreamException(
                        "Gemini AI request could not be completed (HTTP " + status + ")."
                );
            } catch (HttpTimeoutException exception) {
                lastFailure = new AiUpstreamException(
                        "Gemini AI request timed out. Please try again.",
                        exception
                );
                if (attempt < MAX_ATTEMPTS) {
                    pauseBeforeRetry();
                    continue;
                }
                throw lastFailure;
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new AiUpstreamException(
                        "Gemini AI request was interrupted.",
                        exception
                );
            } catch (IOException exception) {
                lastFailure = new AiUpstreamException(
                        "Unable to reach the Gemini AI service.",
                        exception
                );
                if (attempt < MAX_ATTEMPTS) {
                    pauseBeforeRetry();
                    continue;
                }
                throw lastFailure;
            }
        }
        throw lastFailure != null
                ? lastFailure
                : new AiUpstreamException("Gemini AI request failed.");
    }

    URI endpointUri() {
        return URI.create(
                properties.getBaseUrl()
                        + "/models/"
                        + properties.getModel()
                        + ":generateContent"
        );
    }

    String buildPayload(GeminiRequest request) {
        ObjectNode root = objectMapper.createObjectNode();

        if (request.systemInstruction() != null
                && !request.systemInstruction().isBlank()) {
            ObjectNode systemInstruction = root.putObject("systemInstruction");
            ArrayNode parts = systemInstruction.putArray("parts");
            parts.addObject().put("text", request.systemInstruction());
        }

        ArrayNode contents = root.putArray("contents");
        for (ChatTurn turn : request.turns()) {
            ObjectNode contentNode = contents.addObject();
            contentNode.put("role", normalizeRole(turn.role()));
            contentNode.putArray("parts").addObject().put("text", turn.text());
        }

        ObjectNode generationConfig = root.putObject("generationConfig");
        int maxTokens = request.maxOutputTokens() == null
                ? properties.getMaxOutputTokens()
                : Math.min(request.maxOutputTokens(), properties.getMaxOutputTokens());
        generationConfig.put("maxOutputTokens", maxTokens);
        if (request.temperature() != null && supportsTemperature(properties.getModel())) {
            generationConfig.put("temperature", request.temperature());
        }
        if (request.responseSchema() != null) {
            generationConfig.put("responseMimeType", "application/json");
            generationConfig.set("responseSchema", request.responseSchema());
        }

        try {
            return objectMapper.writeValueAsString(root);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to serialize Gemini request.", exception);
        }
    }

    String safeUpstreamDiagnostic(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return "";
        }
        try {
            JsonNode error = objectMapper.readTree(responseBody).path("error");
            String upstreamStatus = error.path("status").asText("");
            String message = error.path("message").asText("");
            String diagnostic = message.replaceAll("[\\r\\n\\t]", " ").trim();
            String apiKey = properties.getApiKey();
            if (!apiKey.isBlank()) {
                diagnostic = diagnostic.replace(apiKey, "[REDACTED]");
            }
            if (diagnostic.length() > 400) {
                diagnostic = diagnostic.substring(0, 400);
            }
            StringBuilder details = new StringBuilder();
            if (!upstreamStatus.isBlank()) {
                details.append("; upstream status=").append(upstreamStatus);
            }
            if (!diagnostic.isBlank()) {
                details.append("; upstream message=").append(diagnostic);
            }
            return details.toString();
        } catch (JsonProcessingException exception) {
            LOGGER.log(Level.FINE, "Gemini error response was not valid JSON.", exception);
            return "";
        }
    }

    private static boolean supportsTemperature(String model) {
        java.util.regex.Matcher version = java.util.regex.Pattern
                .compile("^gemini-(\\d+)(?:\\.(\\d+))?")
                .matcher(model);
        if (!version.find()) {
            return true;
        }
        int major = Integer.parseInt(version.group(1));
        int minor = version.group(2) == null ? 0 : Integer.parseInt(version.group(2));
        return major < 3 || (major == 3 && minor < 5);
    }

    private GeminiResponse parseResponse(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            throw new AiInvalidResponseException("Gemini AI returned an empty response.");
        }
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode candidates = root.path("candidates");
            if (!candidates.isArray() || candidates.isEmpty()) {
                JsonNode feedback = root.path("promptFeedback").path("blockReason");
                if (feedback.isTextual() && !feedback.asText().isBlank()) {
                    throw new AiInvalidResponseException(
                            "Gemini AI declined to answer this prompt."
                    );
                }
                throw new AiInvalidResponseException(
                        "Gemini AI returned no answer candidates."
                );
            }

            JsonNode parts = candidates.get(0).path("content").path("parts");
            StringBuilder text = new StringBuilder();
            if (parts.isArray()) {
                for (JsonNode part : parts) {
                    if (part.hasNonNull("text")) {
                        text.append(part.get("text").asText());
                    }
                }
            }
            String resultText = text.toString().trim();
            if (resultText.isEmpty()) {
                throw new AiInvalidResponseException(
                        "Gemini AI returned an empty text payload."
                );
            }

            JsonNode usage = root.path("usageMetadata");
            Integer promptTokens = usage.hasNonNull("promptTokenCount")
                    ? usage.get("promptTokenCount").asInt()
                    : null;
            Integer outputTokens = usage.hasNonNull("candidatesTokenCount")
                    ? usage.get("candidatesTokenCount").asInt()
                    : null;

            return new GeminiResponse(
                    resultText,
                    properties.getModel(),
                    promptTokens,
                    outputTokens
            );
        } catch (AiInvalidResponseException exception) {
            throw exception;
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Unable to parse Gemini response JSON.", exception);
            throw new AiInvalidResponseException(
                    "Gemini AI returned an unreadable response.",
                    exception
            );
        }
    }

    private static String normalizeRole(String role) {
        if ("model".equalsIgnoreCase(role) || "ASSISTANT".equalsIgnoreCase(role)) {
            return "model";
        }
        return "user";
    }

    private static void pauseBeforeRetry() {
        try {
            Thread.sleep(RETRY_BACKOFF_MILLIS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
