package com.smartengineering.desktop.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.model.Roadmap;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class RoadmapApiService {

    private static final URI USER_ROADMAPS_URI =
            BackendApiConfiguration.apiEndpointUri("roadmaps/user/");
    private static final URI ROADMAPS_URI =
            BackendApiConfiguration.apiEndpointUri("roadmaps");
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    static URI baseUriFor(String apiUrl) {
        return BackendApiConfiguration.apiEndpointUri(apiUrl, "roadmaps/user/");
    }

    static URI generateRoadmapUriFor(String apiUrl) {
        return BackendApiConfiguration.apiEndpointUri(apiUrl, "roadmaps");
    }

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final AuthSession session;

    public RoadmapApiService(AuthSession session) {
        this.session = java.util.Objects.requireNonNull(session);
        httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        objectMapper = new ObjectMapper();
    }

    public CompletableFuture<List<Roadmap>> getRoadmaps() {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(USER_ROADMAPS_URI.toString() + session.userId()))
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .header(
                        "Authorization",
                        "Bearer " + session.accessToken()
                )
                .GET()
                .build();

        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    if (response.statusCode() < 200
                            || response.statusCode() >= 300) {
                        throw new CompletionException(new IOException(
                                errorMessage(
                                        "Roadmap API request failed.",
                                        response
                                )
                        ));
                    }

                    try {
                        List<Roadmap> roadmaps = objectMapper.readValue(
                                response.body(),
                                new TypeReference<List<Roadmap>>() {
                                }
                        );
                        if (roadmaps == null) {
                            throw new IOException(
                                    "Roadmap API returned an invalid response."
                            );
                        }
                        return List.copyOf(roadmaps);
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    public CompletableFuture<List<Roadmap>> generateRoadmap(int careerId) {
        if (careerId <= 0) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException(
                            "The career ID must be a positive number."
                    )
            );
        }

        String requestBody = "{\"careerId\":" + careerId + "}";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(ROADMAPS_URI)
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .header(
                        "Authorization",
                        "Bearer " + session.accessToken()
                )
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();
        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenCompose(response -> {
                    if (response.statusCode() < 200
                            || response.statusCode() >= 300) {
                        throw new CompletionException(new IOException(
                                errorMessage(
                                        "Roadmap generation failed.",
                                        response
                                )
                        ));
                    }
                    return getRoadmaps();
                });
    }

    private String errorMessage(
            String operation,
            HttpResponse<String> response) {
        String message = operation + " HTTP status: "
                + response.statusCode();
        try {
            JsonNode error = objectMapper.readTree(response.body());
            if (error.hasNonNull("message")) {
                message += ". " + error.path("message").asText();
            } else if (error.hasNonNull("detail")) {
                message += ". " + error.path("detail").asText();
            }
        } catch (IOException ignored) {
            // The status remains useful when the server does not return JSON.
        }
        return message;
    }
}
