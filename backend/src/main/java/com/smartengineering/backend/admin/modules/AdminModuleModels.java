package com.smartengineering.backend.admin.modules;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class AdminModuleModels {
    private AdminModuleModels() {}

    public record AdminUser(
            long userId,
            String name,
            String email,
            String role,
            LocalDateTime createdAt
    ) {}

    public record RoleUpdateRequest(
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Pattern(regexp = "STUDENT|ADMIN")
            String role
    ) {}
    public record CreateUserRequest(
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 100) String name,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Email
            @jakarta.validation.constraints.Size(max = 150) String email,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(min = 8, max = 72) String password,
            @jakarta.validation.constraints.NotBlank String role
    ) {}
    public record UpdateUserRequest(
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 100) String name,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Email
            @jakarta.validation.constraints.Size(max = 150) String email
    ) {}

    public record ContentResource(
            int resourceId,
            String title,
            String type,
            String url,
            String description,
            String difficulty,
            boolean verified,
            Integer skillId,
            String skillName,
            Integer subjectId,
            String subjectName
    ) {}

    public record ResourceRequest(
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 200) String title,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Pattern(
                    regexp = "VIDEO|PDF|BOOK|WEBSITE|COURSE|DOCUMENTATION")
            String type,
            @jakarta.validation.constraints.Size(max = 500) String url,
            @jakarta.validation.constraints.Size(max = 2000) String description,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Pattern(
                    regexp = "BEGINNER|INTERMEDIATE|ADVANCED")
            String difficulty,
            boolean verified,
            @jakarta.validation.constraints.Positive Integer skillId,
            @jakarta.validation.constraints.Positive Integer subjectId
    ) {}

    public record CareerItem(int careerId, String name, String description) {}

    public record CareerRequest(
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 100) String name,
            @jakarta.validation.constraints.Size(max = 2000) String description
    ) {}

    public record CareerSkillItem(
            int careerId,
            int skillId,
            String name,
            String category,
            String description,
            String importance,
            String recommendedLevel
    ) {}

    public record CareerSkillAssignmentRequest(
            @jakarta.validation.constraints.Positive int skillId
    ) {}

    public record CareerSkillsRequest(
            @jakarta.validation.constraints.NotNull
            List<@jakarta.validation.constraints.NotNull
                    @jakarta.validation.constraints.Positive Integer> skillIds
    ) {}

    public record SkillItem(int skillId, String name, String category, String description) {}
    public record SkillRequest(
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 100) String name,
            @jakarta.validation.constraints.Size(max = 100) String category,
            @jakarta.validation.constraints.Size(max = 2000) String description
    ) {}

    public record BranchItem(int branchId, String name, String code) {}
    public record BranchRequest(
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 100) String name,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 20) String code
    ) {}

    public record SemesterItem(int semesterId, int semesterNumber) {}
    public record SemesterRequest(
            @jakarta.validation.constraints.Min(1)
            @jakarta.validation.constraints.Max(8) int semesterNumber
    ) {}

    public record SubjectItem(
            int subjectId,
            int branchId,
            int semesterId,
            String code,
            String name,
            java.math.BigDecimal credits,
            String description
    ) {}
    public record SubjectRequest(
            @jakarta.validation.constraints.Positive int branchId,
            @jakarta.validation.constraints.Positive int semesterId,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 30) String code,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 150) String name,
            @jakarta.validation.constraints.DecimalMin("0.1")
            @jakarta.validation.constraints.Digits(integer = 2, fraction = 1)
            java.math.BigDecimal credits,
            @jakarta.validation.constraints.Size(max = 2000) String description
    ) {}

    public record RoadmapItem(
            int roadmapId,
            long userId,
            String userName,
            String title,
            String careerPath,
            String description,
            LocalDate startDate,
            LocalDate targetDate,
            String status
    ) {}

    public record RoadmapRequest(
            @jakarta.validation.constraints.Positive long userId,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 150) String title,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 150) String careerPath,
            @jakarta.validation.constraints.Size(max = 2000) String description,
            LocalDate startDate,
            LocalDate targetDate,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Pattern(
                    regexp = "ACTIVE|PAUSED|COMPLETED"
            ) String status
    ) {}

    public record RoadmapStep(
            int itemId,
            int roadmapId,
            Integer skillId,
            String skillName,
            String title,
            String description,
            int sequenceOrder,
            String status,
            LocalDate targetDate,
            Integer subjectId,
            String subjectName,
            Integer estimatedMinutes
    ) {}

    public record RoadmapStepRequest(
            @jakarta.validation.constraints.Positive int roadmapId,
            @jakarta.validation.constraints.Positive Integer skillId,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 150) String title,
            @jakarta.validation.constraints.Size(max = 2000) String description,
            @jakarta.validation.constraints.Positive int sequenceOrder,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Pattern(
                    regexp = "PENDING|IN_PROGRESS|COMPLETED")
            String status,
            LocalDate targetDate,
            @jakarta.validation.constraints.Positive Integer subjectId,
            @jakarta.validation.constraints.Positive Integer estimatedMinutes
    ) {}

    public record ContentOverview(
            List<ContentResource> resources,
            List<CareerItem> careers,
            List<SkillItem> skills,
            List<RoadmapItem> roadmaps
    ) {}

    public record AnalyticsOverview(
            long totalUsers,
            long studentUsers,
            long adminUsers,
            long activeSessions,
            long totalProfiles,
            long totalRoadmaps,
            long totalTasks,
            long completedTasks,
            long bookmarkedResources,
            long completedResources,
            long totalCareers,
            long totalResources,
            long totalSkills
    ) {}

    public record StudentProgress(
            long userId,
            String name,
            String email,
            String branchName,
            Integer semesterNumber,
            String careerGoal,
            long totalTasks,
            long completedTasks,
            long trackedResources,
            long completedResources,
            LocalDateTime lastResourceAccessed
    ) {}

    public record ActivityEvent(
            String type,
            String description,
            LocalDateTime occurredAt
    ) {}

    public record ReportOverview(
            LocalDateTime generatedAt,
            AnalyticsOverview analytics,
            List<AdminUser> users,
            ContentOverview content
    ) {}
}
