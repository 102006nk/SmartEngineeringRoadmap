package com.smartengineering.roadmap.api;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.fasterxml.jackson.core.type.TypeReference;

public final class BookmarksApiClient {
    private static final TypeReference<List<StudentResourceProgressDto>> BOOKMARK_LIST = new TypeReference<>() {};

    private final BackendHttpClient httpClient;

    public BookmarksApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public CompletableFuture<List<StudentResourceProgressDto>> getBookmarks() {
        return httpClient.get("/api/resource-progress/bookmarks", BOOKMARK_LIST);
    }

    public CompletableFuture<Void> addBookmark(int resourceId) {
        return httpClient.put("/api/resource-progress/" + resourceId + "/bookmark");
    }

    public CompletableFuture<Void> removeBookmark(int resourceId) {
        return httpClient.delete("/api/resource-progress/" + resourceId + "/bookmark");
    }
}
