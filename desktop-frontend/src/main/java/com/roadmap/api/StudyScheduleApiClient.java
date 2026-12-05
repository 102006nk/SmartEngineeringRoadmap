package com.roadmap.api;

import java.util.List;

import com.fasterxml.jackson.core.type.TypeReference;
import com.roadmap.model.StudyTask;

public class StudyScheduleApiClient {
    private static final TypeReference<List<StudyTask>> TASKS = new TypeReference<>() {};

    private final BackendHttpClient httpClient;

    public StudyScheduleApiClient() {
        this(new BackendHttpClient());
    }

    public StudyScheduleApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public int generate() {
        return httpClient.post("/api/study-schedule/generate", Integer.class);
    }

    public List<StudyTask> getToday() {
        return httpClient.get("/api/study-schedule/today", TASKS);
    }

    public List<StudyTask> getUpcoming() {
        return httpClient.get("/api/study-schedule/upcoming", TASKS);
    }

    public List<StudyTask> getAll() {
        return httpClient.get("/api/tasks", TASKS);
    }

    public void updateStatus(int taskId, String status) {
        String encodedStatus = java.net.URLEncoder.encode(
                status, java.nio.charset.StandardCharsets.UTF_8);
        httpClient.put("/api/tasks/" + taskId + "/status?status="
                + encodedStatus);
    }
}
