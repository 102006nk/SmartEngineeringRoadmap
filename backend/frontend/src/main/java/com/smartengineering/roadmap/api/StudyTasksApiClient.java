package com.smartengineering.roadmap.api;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.fasterxml.jackson.core.type.TypeReference;

public final class StudyTasksApiClient {
    private static final TypeReference<List<StudyTaskDto>> TASK_LIST = new TypeReference<>() {};

    private final BackendHttpClient httpClient;

    public StudyTasksApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public CompletableFuture<List<StudyTaskDto>> getTasks() {
        return httpClient.get("/api/tasks", TASK_LIST);
    }

    public CompletableFuture<Integer> getCompletedCount() {
        return httpClient.get("/api/tasks/completed/count", Integer.class);
    }

    public CompletableFuture<Integer> getPendingCount() {
        return httpClient.get("/api/tasks/pending/count", Integer.class);
    }

    public CompletableFuture<Void> updateStatus(int taskId, String status) {
        String query = BackendHttpClient.query(Map.of("status", status));
        return httpClient.put("/api/tasks/" + taskId + "/status" + query);
    }

    public CompletableFuture<Void> reschedule(
            int taskId, LocalDate scheduledDate, LocalTime startTime) {
        return httpClient.putJson("/api/tasks/" + taskId + "/schedule",
                Map.of("scheduledDate", scheduledDate.toString(),
                        "startTime", startTime.toString()),
                Void.class);
    }
}
