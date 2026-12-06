package com.smartengineering.roadmap.api;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.fasterxml.jackson.core.type.TypeReference;

public class RoadmapApiClient {
    private static final TypeReference<List<RoadmapDto>> ROADMAPS = new TypeReference<>() {};
    private static final TypeReference<List<RoadmapItemDto>> ITEMS = new TypeReference<>() {};

    private final BackendHttpClient httpClient;

    public RoadmapApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public CompletableFuture<RoadmapDto> generate(int careerId) {
        return httpClient.postJson("/api/roadmaps", Map.of("careerId", careerId), RoadmapDto.class);
    }

    public CompletableFuture<RoadmapDto> getActiveRoadmap() {
        return httpClient.getNullable("/api/roadmaps/active", RoadmapDto.class);
    }

    public CompletableFuture<List<RoadmapItemDto>> getItems(int roadmapId) {
        return httpClient.get("/api/roadmaps/" + roadmapId + "/items", ITEMS);
    }

    public CompletableFuture<Void> configureItem(int itemId, int subjectId, int estimatedMinutes) {
        return httpClient.putJson("/api/roadmap-items/" + itemId + "/configuration",
                Map.of("subjectId", subjectId, "estimatedMinutes", estimatedMinutes), Void.class);
    }

    public CompletableFuture<Void> updateItemStatus(int itemId, String status) {
        return httpClient.put("/api/roadmap-items/" + itemId
                + "/status?status=" + java.net.URLEncoder.encode(
                        status, java.nio.charset.StandardCharsets.UTF_8));
    }
}
