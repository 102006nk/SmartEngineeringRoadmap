package com.smartengineering.roadmap.api;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.fasterxml.jackson.core.type.TypeReference;

public class StudentProfileApiClient {
    private static final TypeReference<List<StudentSkillDto>> STUDENT_SKILLS =
            new TypeReference<>() {};

    private final BackendHttpClient httpClient;

    public StudentProfileApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public CompletableFuture<StudentProfileDto> getProfile() {
        return httpClient.get("/api/profile", StudentProfileDto.class);
    }

    public CompletableFuture<StudentProfileDto> saveProfile(Map<String, Object> profile) {
        return httpClient.putJson("/api/profile", profile, StudentProfileDto.class);
    }

    public CompletableFuture<List<StudentSkillDto>> getStudentSkills() {
        return httpClient.get("/api/student-skills", STUDENT_SKILLS);
    }

    public CompletableFuture<Void> addOrUpdateSkill(
            int skillId, String proficiency, String learningStatus) {
        return httpClient.putJson("/api/student-skills/" + skillId,
                Map.of("proficiency", proficiency, "learningStatus", learningStatus), Void.class);
    }

    public CompletableFuture<Void> removeSkill(int skillId) {
        return httpClient.delete("/api/student-skills/" + skillId);
    }
}
