package com.smartengineering.roadmap.api;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.fasterxml.jackson.core.type.TypeReference;

public final class StudyScheduleApiClient {
    private static final TypeReference<List<StudyTaskDto>> TASK_LIST = new TypeReference<>() {};

    private final BackendHttpClient httpClient;

    public StudyScheduleApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public CompletableFuture<Integer> generate() {
        return httpClient.post("/api/study-schedule/generate", Integer.class);
    }

    public CompletableFuture<List<StudyTaskDto>> getToday() {
        return httpClient.get("/api/study-schedule/today", TASK_LIST);
    }

    public CompletableFuture<List<StudyTaskDto>> getUpcoming() {
        return httpClient.get("/api/study-schedule/upcoming", TASK_LIST);
    }
}
