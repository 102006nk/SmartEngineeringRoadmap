package com.roadmap.api;

import java.util.List;

import com.fasterxml.jackson.core.type.TypeReference;
import com.roadmap.model.StudentResourceProgress;

public class ResourceProgressApiClient {
    private static final TypeReference<List<StudentResourceProgress>> PROGRESS =
            new TypeReference<>() {};

    private final BackendHttpClient httpClient;

    public ResourceProgressApiClient() {
        this(new BackendHttpClient());
    }

    public ResourceProgressApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public List<StudentResourceProgress> getProgress() {
        return httpClient.get("/api/resource-progress", PROGRESS);
    }

    public List<StudentResourceProgress> getBookmarks() {
        return httpClient.get("/api/resource-progress/bookmarks", PROGRESS);
    }

    public void setBookmarked(int resourceId, boolean bookmarked) {
        String path = "/api/resource-progress/" + resourceId + "/bookmark";
        if (bookmarked) {
            httpClient.put(path);
        } else {
            httpClient.delete(path);
        }
    }

    public void setCompletionStatus(int resourceId, String status) {
        String encodedStatus = java.net.URLEncoder.encode(
                status, java.nio.charset.StandardCharsets.UTF_8);
        httpClient.put("/api/resource-progress/" + resourceId + "/status?status="
                + encodedStatus);
    }
}
