package com.smartengineering.backend.ai.context;

import com.smartengineering.backend.ai.context.AiContextDAO.CareerContext;
import com.smartengineering.backend.ai.context.AiContextDAO.CareerSkillContext;
import com.smartengineering.backend.ai.context.AiContextDAO.ResourceContext;
import com.smartengineering.backend.ai.context.AiContextDAO.RoadmapContext;
import com.smartengineering.backend.ai.context.AiContextDAO.ScheduleContext;
import com.smartengineering.backend.ai.context.AiContextDAO.SkillContext;
import com.smartengineering.backend.ai.context.AiContextDAO.StudentProfileContext;
import com.smartengineering.backend.ai.context.AiContextDAO.StudentSkillContext;
import com.smartengineering.backend.ai.context.AiContextDAO.SubjectContext;
import com.smartengineering.backend.ai.context.AiContextDAO.TaskContext;
import com.smartengineering.backend.dashboard.model.DashboardSummary;
import com.smartengineering.backend.dashboard.service.DashboardService;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
@Profile("!roadmap")
public class AiContextService {

    private final AiContextDAO contextDAO;
    private final DashboardService dashboardService;

    public AiContextService(
            AiContextDAO contextDAO,
            DashboardService dashboardService) {
        this.contextDAO = contextDAO;
        this.dashboardService = dashboardService;
    }

    public StudentSnapshot buildStudentSnapshot(
            long userId,
            Integer subjectId,
            Integer careerId,
            LocalDate focusDate) {
        Optional<StudentProfileContext> profileOpt = contextDAO.findStudentProfile(userId);
        List<SubjectContext> subjects = profileOpt
                .map(p -> contextDAO.findSubjectsForBranchSemester(p.branchId(), p.semesterId()))
                .orElse(List.of());
        SubjectContext selectedSubject = subjectId == null
                ? null
                : contextDAO.findSubject(subjectId).orElse(null);

        CareerContext selectedCareer = resolveCareer(careerId, profileOpt.orElse(null));
        List<CareerSkillContext> careerSkills = selectedCareer == null
                ? List.of()
                : contextDAO.findCareerSkills(selectedCareer.careerId());
        List<StudentSkillContext> studentSkills = contextDAO.findStudentSkills(userId);
        RoadmapContext activeRoadmap = contextDAO.findActiveRoadmap(userId).orElse(null);
        List<TaskContext> tasks = contextDAO.findStudyTasks(userId, 20);
        List<ScheduleContext> schedules = contextDAO.findUpcomingSchedules(
                userId,
                focusDate == null ? LocalDate.now() : focusDate,
                15
        );
        DashboardSummary dashboard = dashboardService.getDashboardSummary(userId);

        SkillGapAnalysis skillGap = analyzeSkillGap(
                selectedCareer,
                careerSkills,
                studentSkills,
                profileOpt.map(StudentProfileContext::existingSkills).orElse(null)
        );

        return new StudentSnapshot(
                profileOpt.orElse(null),
                subjects,
                selectedSubject,
                selectedCareer,
                careerSkills,
                studentSkills,
                skillGap,
                activeRoadmap,
                tasks,
                schedules,
                dashboard
        );
    }

    public Optional<StudentProfileContext> findStudentProfile(long userId) {
        return contextDAO.findStudentProfile(userId);
    }

    public String resolveAcademicLevel(
            StudentProfileContext profile,
            SubjectContext subject) {
        int semester = 0;
        String branch = null;
        if (profile != null) {
            semester = profile.semesterNumber();
            branch = profile.branchName();
        } else if (subject != null) {
            semester = subject.semesterNumber();
            branch = subject.branchName();
        }
        if (semester <= 0) {
            return "General undergraduate engineering";
        }
        String tier;
        if (semester <= 2) {
            tier = "First-year foundational undergraduate";
        } else if (semester <= 4) {
            tier = "Intermediate undergraduate";
        } else if (semester <= 6) {
            tier = "Upper-division undergraduate";
        } else {
            tier = "Senior undergraduate";
        }
        String suffix = (branch == null || branch.isBlank()) ? "" : " - " + branch.trim();
        return tier + " (Semester " + semester + suffix + ")";
    }

    public Optional<SubjectContext> findSubject(Integer subjectId) {
        if (subjectId == null) {
            return Optional.empty();
        }
        return contextDAO.findSubject(subjectId);
    }

    public Optional<SkillContext> findSkill(Integer skillId) {
        if (skillId == null) {
            return Optional.empty();
        }
        return contextDAO.findSkill(skillId);
    }

    public Optional<CareerContext> findCareer(Integer careerId) {
        if (careerId == null) {
            return Optional.empty();
        }
        return contextDAO.findCareer(careerId);
    }

    public List<CareerContext> findAllCareersSummary(int limit) {
        return contextDAO.findAllCareersSummary(limit);
    }

    public List<ResourceContext> findMatchingResources(
            long userId,
            Integer subjectId,
            Integer skillId,
            String difficulty,
            String resourceType,
            String topicKeyword,
            int limit) {
        return contextDAO.findResources(
                userId,
                subjectId,
                skillId,
                difficulty,
                resourceType,
                topicKeyword,
                limit
        );
    }

    public SkillGapAnalysis analyzeSkillGap(
            CareerContext career,
            List<CareerSkillContext> requiredSkills,
            List<StudentSkillContext> studentSkills,
            String profileExistingSkills) {
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            return new SkillGapAnalysis(career, List.of(), List.of(), List.of());
        }

        Map<Integer, StudentSkillContext> bySkillId = new HashMap<>();
        for (StudentSkillContext skill : studentSkills) {
            bySkillId.put(skill.skillId(), skill);
        }
        Set<String> profileSkillNames = parseSkillNames(profileExistingSkills);

        List<SkillGapItem> matched = new ArrayList<>();
        List<SkillGapItem> inProgress = new ArrayList<>();
        List<SkillGapItem> missing = new ArrayList<>();

        for (CareerSkillContext req : requiredSkills) {
            StudentSkillContext current = bySkillId.get(req.skillId());
            boolean inProfileText = profileSkillNames.contains(normalizeSkillName(req.skillName()));
            if (current != null && ("COMPLETED".equalsIgnoreCase(current.learningStatus())
                    || meetsLevel(current.proficiency(), req.recommendedLevel()))) {
                matched.add(new SkillGapItem(
                        req.skillId(),
                        req.skillName(),
                        req.skillCategory(),
                        req.importance(),
                        req.recommendedLevel(),
                        current.proficiency(),
                        current.learningStatus()
                ));
            } else if (inProfileText && current == null) {
                matched.add(new SkillGapItem(
                        req.skillId(),
                        req.skillName(),
                        req.skillCategory(),
                        req.importance(),
                        req.recommendedLevel(),
                        "SELF_REPORTED",
                        "COMPLETED"
                ));
            } else if (current != null && "LEARNING".equalsIgnoreCase(current.learningStatus())) {
                inProgress.add(new SkillGapItem(
                        req.skillId(),
                        req.skillName(),
                        req.skillCategory(),
                        req.importance(),
                        req.recommendedLevel(),
                        current.proficiency(),
                        current.learningStatus()
                ));
            } else {
                missing.add(new SkillGapItem(
                        req.skillId(),
                        req.skillName(),
                        req.skillCategory(),
                        req.importance(),
                        req.recommendedLevel(),
                        current == null ? "NONE" : current.proficiency(),
                        current == null ? "NOT_STARTED" : current.learningStatus()
                ));
            }
        }
        return new SkillGapAnalysis(career, matched, inProgress, missing);
    }

    private CareerContext resolveCareer(Integer careerId, StudentProfileContext profile) {
        if (careerId != null) {
            return contextDAO.findCareer(careerId).orElse(null);
        }
        if (profile != null && profile.careerGoal() != null && !profile.careerGoal().isBlank()) {
            return contextDAO.findCareerByName(profile.careerGoal()).orElse(null);
        }
        return null;
    }

    private static boolean meetsLevel(String currentProficiency, String recommendedLevel) {
        return levelRank(currentProficiency) >= levelRank(recommendedLevel)
                && levelRank(currentProficiency) > 0;
    }

    private static int levelRank(String level) {
        if (level == null) {
            return 0;
        }
        return switch (level.trim().toUpperCase(Locale.ROOT)) {
            case "BEGINNER" -> 1;
            case "INTERMEDIATE" -> 2;
            case "ADVANCED" -> 3;
            default -> 0;
        };
    }

    private static Set<String> parseSkillNames(String existingSkills) {
        if (existingSkills == null || existingSkills.isBlank()) {
            return Set.of();
        }
        Set<String> result = new HashSet<>();
        for (String token : existingSkills.split("[,;|\\r\\n]+")) {
            String normalized = normalizeSkillName(token);
            if (!normalized.isBlank()) {
                result.add(normalized);
            }
        }
        return result;
    }

    private static String normalizeSkillName(String name) {
        String normalized = name == null ? "" : name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9+#]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
        return switch (normalized) {
            case "cpp", "c plus plus" -> "c++";
            case "js" -> "javascript";
            case "dsa", "algorithms", "data structures" -> "data structures and algorithms";
            default -> normalized;
        };
    }

    public record StudentSnapshot(
            StudentProfileContext profile,
            List<SubjectContext> branchSemesterSubjects,
            SubjectContext selectedSubject,
            CareerContext selectedCareer,
            List<CareerSkillContext> careerSkills,
            List<StudentSkillContext> studentSkills,
            SkillGapAnalysis skillGap,
            RoadmapContext activeRoadmap,
            List<TaskContext> tasks,
            List<ScheduleContext> upcomingSchedules,
            DashboardSummary dashboard) {
    }

    public record SkillGapAnalysis(
            CareerContext career,
            List<SkillGapItem> matchedSkills,
            List<SkillGapItem> inProgressSkills,
            List<SkillGapItem> missingSkills) {
    }

    public record SkillGapItem(
            int skillId,
            String skillName,
            String skillCategory,
            String importance,
            String recommendedLevel,
            String currentProficiency,
            String learningStatus) {
    }
}
