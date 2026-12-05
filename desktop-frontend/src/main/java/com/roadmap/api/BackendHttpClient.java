package com.roadmap.api;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roadmap.util.SessionManager;

public class BackendHttpClient {
    private final URI baseUri;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public BackendHttpClient() {
        String configuredUrl = System.getenv().getOrDefault(
                "ROADMAP_API_URL", "http://localhost:8080");
        this.baseUri = URI.create(configuredUrl.endsWith("/")
                ? configuredUrl.substring(0, configuredUrl.length() - 1)
                : configuredUrl);
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    public <T> T post(String path, Object body, Class<T> responseType) {
        try {
            String json = objectMapper.writeValueAsString(body);
            HttpRequest.Builder request = HttpRequest.newBuilder(baseUri.resolve(path))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json));
            addAuthorization(request, path);
            return send(request.build(), responseType);
        } catch (IOException exception) {
            throw new BackendApiException("Could not encode the backend request", exception);
        }
    }

    public <T> T post(String path, Class<T> responseType) {
        HttpRequest.Builder request = HttpRequest.newBuilder(baseUri.resolve(path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.noBody());
        addAuthorization(request, path);
        return send(request.build(), responseType);
    }

    public <T> T get(String path, Class<T> responseType) {
        HttpRequest.Builder request = HttpRequest.newBuilder(baseUri.resolve(path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .GET();
        addAuthorization(request, path);
        return send(request.build(), responseType);
    }

    public <T> T get(String path, TypeReference<T> responseType) {
        HttpRequest.Builder request = HttpRequest.newBuilder(baseUri.resolve(path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .GET();
        addAuthorization(request, path);
        return send(request.build(), responseType);
    }

    public void put(String path, Object body) {
        put(path, body, Void.class);
    }

    public <T> T put(String path, Object body, Class<T> responseType) {
        try {
            String json = objectMapper.writeValueAsString(body);
            HttpRequest.Builder request = HttpRequest.newBuilder(baseUri.resolve(path))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(json));
            addAuthorization(request, path);
            return send(request.build(), responseType);
        } catch (IOException exception) {
            throw new BackendApiException("Could not encode the backend request", exception);
        }
    }

    public void put(String path) {
        HttpRequest.Builder request = HttpRequest.newBuilder(baseUri.resolve(path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .PUT(HttpRequest.BodyPublishers.noBody());
        addAuthorization(request, path);
        send(request.build(), Void.class);
    }

    public void delete(String path) {
        HttpRequest.Builder request = HttpRequest.newBuilder(baseUri.resolve(path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .DELETE();
        addAuthorization(request, path);
        send(request.build(), Void.class);
    }

    public static String query(Map<String, String> parameters) {
        StringBuilder query = new StringBuilder();
        parameters.forEach((name, value) -> {
            if (value != null && !value.isBlank()) {
                query.append(query.length() == 0 ? '?' : '&')
                        .append(java.net.URLEncoder.encode(name, java.nio.charset.StandardCharsets.UTF_8))
                        .append('=')
                        .append(java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8));
            }
        });
        return query.toString();
    }

    private <T> T send(HttpRequest request, Class<T> responseType) {
        try {
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 401) {
                SessionManager.logout();
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BackendApiException("Backend returned HTTP "
                        + response.statusCode() + ": " + response.body());
            }
            if (responseType == Void.class || response.body().isBlank()) {
                return null;
            }
            return objectMapper.readValue(response.body(), responseType);
        } catch (IOException exception) {
            throw new BackendApiException(
                    "Could not reach the backend at " + baseUri
                            + "; make sure the API is running and ROADMAP_API_URL is correct",
                    exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new BackendApiException("Backend request was interrupted", exception);
        }
    }

    private <T> T send(HttpRequest request, TypeReference<T> responseType) {
        try {
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 401) {
                SessionManager.logout();
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BackendApiException("Backend returned HTTP "
                        + response.statusCode() + ": " + response.body());
            }
            return objectMapper.readValue(response.body(), responseType);
        } catch (IOException exception) {
            throw new BackendApiException(
                    "Could not reach the backend at " + baseUri
                            + "; make sure the API is running and ROADMAP_API_URL is correct",
                    exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new BackendApiException("Backend request was interrupted", exception);
        }
    }

    private void addAuthorization(HttpRequest.Builder request, String path) {
        String token = SessionManager.getAuthToken();
        if (token != null && !path.startsWith("/api/auth/")) {
            request.header("Authorization", "Bearer " + token);
        }
    }
}
