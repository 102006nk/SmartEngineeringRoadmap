package com.roadmap.api;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;

public class RoadmapApiClient {
    private static final TypeReference<List<RoadmapDto>> ROADMAPS = new TypeReference<>() {};
    private static final TypeReference<List<RoadmapItemDto>> ITEMS = new TypeReference<>() {};

    private final BackendHttpClient httpClient;

    public RoadmapApiClient() {
        this(new BackendHttpClient());
    }

    public RoadmapApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public RoadmapDto generate(int careerId) {
        return httpClient.post("/api/roadmaps", Map.of("careerId", careerId), RoadmapDto.class);
    }

    public List<RoadmapDto> getRoadmaps() {
        return httpClient.get("/api/roadmaps", ROADMAPS);
    }

    public RoadmapDto getActiveRoadmap() {
        return httpClient.get("/api/roadmaps/active", RoadmapDto.class);
    }

    public List<RoadmapItemDto> getItems(int roadmapId) {
        return httpClient.get("/api/roadmaps/" + roadmapId + "/items", ITEMS);
    }

    public void configureItem(int itemId, int subjectId, int estimatedMinutes) {
        httpClient.put("/api/roadmap-items/" + itemId + "/configuration",
                Map.of("subjectId", subjectId, "estimatedMinutes", estimatedMinutes));
    }

    public void updateItemStatus(int itemId, String status) {
        httpClient.put("/api/roadmap-items/" + itemId + "/status?status="
                + java.net.URLEncoder.encode(status, java.nio.charset.StandardCharsets.UTF_8));
    }
}
