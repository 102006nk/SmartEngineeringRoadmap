package com.smartengineering.roadmap.api;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.fasterxml.jackson.core.type.TypeReference;

public final class ResourceProgressApiClient {
    private static final TypeReference<List<StudentResourceProgressDto>> PROGRESS_LIST = new TypeReference<>() {};

    private final BackendHttpClient httpClient;

    public ResourceProgressApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public CompletableFuture<List<StudentResourceProgressDto>> getProgress() {
        return httpClient.get("/api/resource-progress", PROGRESS_LIST);
    }

    public CompletableFuture<Integer> getCompletedCount() {
        return httpClient.get("/api/resource-progress/completed/count", Integer.class);
    }

    public CompletableFuture<Void> setCompletionStatus(int resourceId, String status) {
        String query = BackendHttpClient.query(java.util.Map.of("status", status));
        return httpClient.put("/api/resource-progress/" + resourceId + "/status" + query);
    }
}
