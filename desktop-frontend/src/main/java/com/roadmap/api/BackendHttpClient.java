package com.roadmap.api;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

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
        this.objectMapper = new ObjectMapper();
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

    private void addAuthorization(HttpRequest.Builder request, String path) {
        String token = SessionManager.getAuthToken();
        if (token != null && !path.startsWith("/api/auth/")) {
            request.header("Authorization", "Bearer " + token);
        }
    }
}
