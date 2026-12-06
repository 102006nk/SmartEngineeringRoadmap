package com.smartengineering.roadmap.api;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.concurrent.atomic.AtomicReference;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public final class BackendHttpClient {
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(12);

    private final URI baseUri;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final AtomicReference<String> bearerToken = new AtomicReference<>();

    public BackendHttpClient(URI baseUri) {
        String normalizedBase = baseUri.toString().endsWith("/") ? baseUri.toString() : baseUri + "/";
        this.baseUri = URI.create(normalizedBase);
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        this.objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    public static BackendHttpClient fromEnvironment() {
        String configuredUrl = System.getenv().getOrDefault(
                "ROADMAP_API_URL",
                System.getenv().getOrDefault("ROADMAP_API_BASE_URL", "http://localhost:8080"));
        return new BackendHttpClient(URI.create(configuredUrl));
    }

    public URI baseAddress() {
        return baseUri;
    }

    public void setBearerToken(String token) {
        bearerToken.set(token == null || token.isBlank() ? null : token);
    }

    public <T> java.util.concurrent.CompletableFuture<T> get(String path, TypeReference<T> responseType) {
        return request(build(path).GET().build()).thenApply(body -> read(body, responseType));
    }

    public <T> java.util.concurrent.CompletableFuture<T> get(String path, Class<T> responseType) {
        return request(build(path).GET().build()).thenApply(body -> read(body, responseType));
    }

    public <T> java.util.concurrent.CompletableFuture<T> getNullable(
            String path, Class<T> responseType) {
        return request(build(path).GET().build()).thenApply(body ->
                body == null || body.isBlank() ? null : read(body, responseType));
    }

    public java.util.concurrent.CompletableFuture<Void> put(String path) {
        return request(build(path).PUT(HttpRequest.BodyPublishers.noBody()).build())
                .thenApply(ignored -> null);
    }

    public <T> java.util.concurrent.CompletableFuture<T> putJson(
            String path, Object body, Class<T> responseType) {
        String json;
        try {
            json = objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException exception) {
            throw new BackendApiException("Could not encode the backend request", exception);
        }
        return request(build(path)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build())
                .thenApply(responseBody -> responseBody == null || responseBody.isBlank()
                        ? null
                        : read(responseBody, responseType));
    }

    public java.util.concurrent.CompletableFuture<Void> delete(String path) {
        return request(build(path).DELETE().build()).thenApply(ignored -> null);
    }

    public <T> java.util.concurrent.CompletableFuture<T> post(String path, Class<T> responseType) {
        return request(build(path).POST(HttpRequest.BodyPublishers.noBody()).build())
                .thenApply(body -> read(body, responseType));
    }

    public <T> java.util.concurrent.CompletableFuture<T> postJson(
            String path, Object body, Class<T> responseType) {
        String json;
        try {
            json = objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException exception) {
            throw new BackendApiException("Could not encode the backend request", exception);
        }
        return request(build(path)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build())
                .thenApply(responseBody -> read(responseBody, responseType));
    }

    public static String query(Map<String, String> parameters) {
        StringJoiner query = new StringJoiner("&");
        parameters.forEach((name, value) -> query.add(encode(name) + "=" + encode(value)));
        String result = query.toString();
        return result.isEmpty() ? "" : "?" + result;
    }

    private HttpRequest.Builder build(String path) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(baseUri.resolve(path))
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json");
        String token = bearerToken.get();
        if (token != null && !path.startsWith("/api/auth/")) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    private java.util.concurrent.CompletableFuture<String> request(HttpRequest request) {
        String requestToken = request.headers().firstValue("Authorization")
                .filter(value -> value.regionMatches(true, 0, "Bearer ", 0, 7))
                .map(value -> value.substring("Bearer ".length()).trim())
                .orElse(null);
        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() < 200 || response.statusCode() >= 300) {
                        if (response.statusCode() == 401 && requestToken != null) {
                            bearerToken.compareAndSet(requestToken, null);
                        }
                        String detail = errorDetail(response.body());
                        if (detail.length() > 240) {
                            detail = detail.substring(0, 240);
                        }
                        throw new BackendApiException(response.statusCode(),
                                "Backend returned HTTP " + response.statusCode()
                                        + (detail.isEmpty() ? "" : ": " + detail));
                    }
                    return response.body();
                });
    }

    private String errorDetail(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }
        String responseBody = body.strip();
        try {
            JsonNode error = objectMapper.readTree(responseBody);
            if (error != null && error.isObject()) {
                for (String field : List.of("message", "detail")) {
                    JsonNode detail = error.get(field);
                    if (detail != null && detail.isTextual() && !detail.asText().isBlank()) {
                        return detail.asText();
                    }
                }
            }
        } catch (JsonProcessingException exception) {
            return responseBody;
        }
        return responseBody;
    }

    private <T> T read(String body, TypeReference<T> responseType) {
        try {
            return objectMapper.readValue(body, responseType);
        } catch (JsonProcessingException exception) {
            throw new BackendApiException("Backend returned an unreadable JSON response", exception);
        }
    }

    private <T> T read(String body, Class<T> responseType) {
        try {
            return objectMapper.readValue(body, responseType);
        } catch (JsonProcessingException exception) {
            throw new BackendApiException("Backend returned an unreadable JSON response", exception);
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
