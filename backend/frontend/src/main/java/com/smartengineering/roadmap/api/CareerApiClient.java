package com.smartengineering.roadmap.api;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.fasterxml.jackson.core.type.TypeReference;

public class CareerApiClient {
    private static final TypeReference<List<CareerDto>> CAREERS = new TypeReference<>() {};
    private static final TypeReference<List<SkillOption>> SKILLS = new TypeReference<>() {};

    private final BackendHttpClient httpClient;

    public CareerApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public CompletableFuture<List<CareerDto>> getCareers() {
        return httpClient.get("/api/careers", CAREERS);
    }

    public CompletableFuture<List<SkillOption>> getRequiredSkills(int careerId) {
        return httpClient.get("/api/careers/" + careerId + "/skills", SKILLS);
    }
}
