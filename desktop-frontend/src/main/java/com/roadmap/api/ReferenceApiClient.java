package com.roadmap.api;

import java.util.List;

import com.fasterxml.jackson.core.type.TypeReference;

public class ReferenceApiClient {
    private static final TypeReference<List<ReferenceOption>> OPTIONS = new TypeReference<>() {};
    private static final TypeReference<List<SubjectOption>> SUBJECTS = new TypeReference<>() {};
    private static final TypeReference<List<SkillOption>> SKILLS = new TypeReference<>() {};
    private static final TypeReference<List<String>> RESOURCE_TYPES = new TypeReference<>() {};

    private final BackendHttpClient httpClient;

    public ReferenceApiClient() {
        this(new BackendHttpClient());
    }

    public ReferenceApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public List<ReferenceOption> getBranches() {
        return httpClient.get("/api/reference/branches", OPTIONS);
    }

    public List<ReferenceOption> getSemesters() {
        return httpClient.get("/api/reference/semesters", OPTIONS);
    }

    public List<SubjectOption> getSubjects(int branchId, int semesterId) {
        return httpClient.get("/api/reference/subjects?branchId=" + branchId
                + "&semesterId=" + semesterId, SUBJECTS);
    }

    public List<SkillOption> getSkills() {
        return httpClient.get("/api/reference/skills", SKILLS);
    }

    public List<String> getResourceTypes() {
        return httpClient.get("/api/reference/resource-types", RESOURCE_TYPES);
    }
}
