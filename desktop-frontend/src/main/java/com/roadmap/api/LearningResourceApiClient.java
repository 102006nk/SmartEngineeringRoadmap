package com.roadmap.api;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;
import com.roadmap.model.LearningResource;

public class LearningResourceApiClient {
    private static final TypeReference<List<LearningResource>> RESOURCES = new TypeReference<>() {};

    private final BackendHttpClient httpClient;

    public LearningResourceApiClient() {
        this(new BackendHttpClient());
    }

    public LearningResourceApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public List<LearningResource> getResources(
            Integer subjectId, Integer skillId, String difficulty, String search, String type) {
        Map<String, String> parameters = new LinkedHashMap<>();
        add(parameters, "subjectId", subjectId);
        add(parameters, "skillId", skillId);
        add(parameters, "difficulty", difficulty);
        add(parameters, "search", search);
        add(parameters, "type", type);
        return httpClient.get("/api/resources" + BackendHttpClient.query(parameters), RESOURCES);
    }

    private void add(Map<String, String> parameters, String name, Object value) {
        if (value != null && !value.toString().isBlank()) {
            parameters.put(name, value.toString());
        }
    }
}
