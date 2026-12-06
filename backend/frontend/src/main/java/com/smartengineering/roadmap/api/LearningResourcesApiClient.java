package com.smartengineering.roadmap.api;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.fasterxml.jackson.core.type.TypeReference;

public final class LearningResourcesApiClient {
    private static final TypeReference<List<LearningResourceDto>> RESOURCE_LIST = new TypeReference<>() {};

    private final BackendHttpClient httpClient;

    public LearningResourcesApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public CompletableFuture<List<LearningResourceDto>> getResources(
            Integer subjectId, Integer skillId, String difficulty, String search) {
        return getResources(subjectId, skillId, difficulty, search, null);
    }

    public CompletableFuture<List<LearningResourceDto>> getResources(
            Integer subjectId, Integer skillId, String difficulty, String search, String type) {
        Map<String, String> parameters = new LinkedHashMap<>();
        add(parameters, "subjectId", subjectId);
        add(parameters, "skillId", skillId);
        add(parameters, "difficulty", difficulty);
        add(parameters, "search", search);
        add(parameters, "type", type);
        return httpClient.get("/api/resources" + BackendHttpClient.query(parameters), RESOURCE_LIST);
    }

    public CompletableFuture<List<LearningResourceDto>> getBySkill(int skillId) {
        return httpClient.get("/api/resources/by-skill/" + skillId, RESOURCE_LIST);
    }

    private static void add(Map<String, String> parameters, String name, Object value) {
        if (value != null && !value.toString().isBlank()) {
            parameters.put(name, value.toString());
        }
    }
}
