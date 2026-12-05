package com.smartengineering.roadmap.api;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.fasterxml.jackson.core.type.TypeReference;

public class ReferenceApiClient {
    private static final TypeReference<List<ReferenceOption>> OPTIONS = new TypeReference<>() {};
    private static final TypeReference<List<SubjectOption>> SUBJECTS = new TypeReference<>() {};
    private static final TypeReference<List<SkillOption>> SKILLS = new TypeReference<>() {};
    private static final TypeReference<List<String>> RESOURCE_TYPES = new TypeReference<>() {};

    private final BackendHttpClient httpClient;

    public ReferenceApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public CompletableFuture<List<ReferenceOption>> getBranches() {
        return httpClient.get("/api/reference/branches", OPTIONS);
    }

    public CompletableFuture<List<ReferenceOption>> getSemesters() {
        return httpClient.get("/api/reference/semesters", OPTIONS);
    }

    public CompletableFuture<List<SubjectOption>> getSubjects(int branchId, int semesterId) {
        return httpClient.get("/api/reference/subjects?branchId=" + branchId
                + "&semesterId=" + semesterId, SUBJECTS);
    }

    public CompletableFuture<List<SkillOption>> getSkills() {
        return httpClient.get("/api/reference/skills", SKILLS);
    }

    public CompletableFuture<List<String>> getResourceTypes() {
        return httpClient.get("/api/reference/resource-types", RESOURCE_TYPES);
    }
}
