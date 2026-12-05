package com.roadmap.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;

public class StudentProfileApiClient {
    private static final TypeReference<List<StudentSkillDto>> STUDENT_SKILLS =
            new TypeReference<>() {};

    private final BackendHttpClient httpClient;

    public StudentProfileApiClient() {
        this(new BackendHttpClient());
    }

    public StudentProfileApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public StudentProfileDto getProfile() {
        return httpClient.get("/api/profile", StudentProfileDto.class);
    }

    public StudentProfileDto saveProfile(
            int branchId, int semesterId, String interests,
            String existingSkills, String careerGoal, BigDecimal dailyStudyHours) {
        return httpClient.put("/api/profile", Map.of(
                "branchId", branchId,
                "semesterId", semesterId,
                "interests", nullSafe(interests),
                "existingSkills", nullSafe(existingSkills),
                "careerGoal", nullSafe(careerGoal),
                "dailyStudyHours", dailyStudyHours), StudentProfileDto.class);
    }

    public List<StudentSkillDto> getStudentSkills() {
        return httpClient.get("/api/student-skills", STUDENT_SKILLS);
    }

    public void addOrUpdateSkill(int skillId, String proficiency, String learningStatus) {
        httpClient.put("/api/student-skills/" + skillId,
                Map.of("proficiency", proficiency, "learningStatus", learningStatus));
    }

    public void removeSkill(int skillId) {
        httpClient.delete("/api/student-skills/" + skillId);
    }

    private String nullSafe(String value) {
        return value == null ? "" : value;
    }
}
