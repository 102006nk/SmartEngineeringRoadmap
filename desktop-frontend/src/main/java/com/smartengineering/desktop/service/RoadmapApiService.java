package com.smartengineering.desktop.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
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

    private static final String BASE_URL =
            "http://localhost:8080/api/roadmaps/user/";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public RoadmapApiService() {
        httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        objectMapper = new ObjectMapper();
    }

    public CompletableFuture<List<Roadmap>> getRoadmaps(long userId) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + userId))
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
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
                                "Roadmap API request failed. HTTP status: "
                                        + response.statusCode()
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
}
