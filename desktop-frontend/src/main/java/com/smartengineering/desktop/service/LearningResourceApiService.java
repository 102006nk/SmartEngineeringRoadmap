package com.smartengineering.desktop.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.LearningResource;
import com.smartengineering.desktop.model.ResourceProgress;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class LearningResourceApiService {

    private static final String BASE_URL = "http://localhost:8080/api/resources";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public LearningResourceApiService() {
        httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        objectMapper = new ObjectMapper();
    }

    public CompletableFuture<List<LearningResource>> getResources(long userId) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/user/" + userId))
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();

        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    requireSuccess(response);
                    try {
                        List<LearningResource> resources = objectMapper.readValue(
                                response.body(),
                                new TypeReference<List<LearningResource>>() {
                                }
                        );
                        if (resources == null) {
                            throw new IOException(
                                    "Learning resource API returned an invalid response."
                            );
                        }
                        return List.copyOf(resources);
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    public CompletableFuture<ResourceProgress> updateProgress(
            long userId,
            int resourceId,
            boolean isBookmarked,
            String completionStatus) {

        String requestBody;
        try {
            requestBody = objectMapper.writeValueAsString(
                    new ResourceProgressUpdate(isBookmarked, completionStatus)
            );
        } catch (IOException exception) {
            return CompletableFuture.failedFuture(exception);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                        BASE_URL + "/user/" + userId + "/" + resourceId +
                                "/progress"
                ))
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    requireSuccess(response);
                    try {
                        return objectMapper.readValue(
                                response.body(),
                                ResourceProgress.class
                        );
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    private void requireSuccess(HttpResponse<String> response) {
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new CompletionException(new IOException(
                    "Learning resource API request failed. HTTP status: "
                            + response.statusCode()
            ));
        }
    }

    private record ResourceProgressUpdate(
            boolean isBookmarked,
            String completionStatus
    ) {
    }
}
