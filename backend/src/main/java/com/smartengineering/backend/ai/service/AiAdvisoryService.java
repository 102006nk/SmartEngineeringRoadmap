package com.smartengineering.backend.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.backend.ai.client.GeminiClient;
import com.smartengineering.backend.ai.client.GeminiClient.GeminiRequest;
import com.smartengineering.backend.ai.client.GeminiClient.GeminiResponse;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiInvalidResponseException;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiRateLimitException;
import com.smartengineering.backend.ai.config.GeminiProperties;
import com.smartengineering.backend.ai.context.AiContextService;
import com.smartengineering.backend.ai.context.AiContextService.SkillGapItem;
import com.smartengineering.backend.ai.context.AiContextService.StudentSnapshot;
import com.smartengineering.backend.ai.dao.AiCacheDAO;
import com.smartengineering.backend.ai.dao.AiUsageDAO;
import com.smartengineering.backend.ai.dto.AiDtos.CareerGuidanceRequest;
import com.smartengineering.backend.ai.dto.AiDtos.CareerGuidanceResponse;
import com.smartengineering.backend.ai.dto.AiDtos.CareerPathMatch;
import com.smartengineering.backend.ai.dto.AiDtos.DataSource;
import com.smartengineering.backend.ai.dto.AiDtos.RoadmapMilestone;
import com.smartengineering.backend.ai.dto.AiDtos.RoadmapSuggestRequest;
import com.smartengineering.backend.ai.dto.AiDtos.RoadmapSuggestResponse;
import com.smartengineering.backend.ai.dto.AiDtos.SkillRecommendationItem;
import com.smartengineering.backend.ai.dto.AiDtos.SkillRecommendationsRequest;
import com.smartengineering.backend.ai.dto.AiDtos.SkillRecommendationsResponse;
import com.smartengineering.backend.ai.dto.AiDtos.StudyRecommendationItem;
import com.smartengineering.backend.ai.dto.AiDtos.StudyRecommendationsRequest;
import com.smartengineering.backend.ai.dto.AiDtos.StudyRecommendationsResponse;
import com.smartengineering.backend.ai.prompt.AiPromptBuilder;
import com.smartengineering.backend.ai.prompt.AiResponseSchemas;
import com.smartengineering.backend.ai.security.AiRateLimiter;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Profile("!roadmap")
public class AiAdvisoryService {

    private static final Set<String> ALLOWED_DIFFICULTIES = Set.of(
            "BEGINNER", "INTERMEDIATE", "ADVANCED"
    );
    private static final String ROADMAP_DISCLAIMER =
            "This is an advisory AI roadmap preview. Existing stored roadmaps are not modified.";

    private final AiContextService contextService;
    private final AiCacheDAO cacheDAO;
    private final AiUsageDAO usageDAO;
    private final GeminiClient geminiClient;
    private final GeminiProperties properties;
    private final AiRateLimiter rateLimiter;
    private final ObjectMapper objectMapper;
    private final AiResponseSchemas schemas;

    public AiAdvisoryService(
            AiContextService contextService,
            AiCacheDAO cacheDAO,
            AiUsageDAO usageDAO,
            GeminiClient geminiClient,
            GeminiProperties properties,
            AiRateLimiter rateLimiter,
            @Qualifier("aiObjectMapper") ObjectMapper objectMapper) {
        this.contextService = contextService;
        this.cacheDAO = cacheDAO;
        this.usageDAO = usageDAO;
        this.geminiClient = geminiClient;
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.objectMapper = objectMapper;
        this.schemas = new AiResponseSchemas(objectMapper);
    }

    public RoadmapSuggestResponse suggestRoadmap(long userId, RoadmapSuggestRequest request) {
        if (request.careerId() != null && contextService.findCareer(request.careerId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Career not found.");
        }
        StudentSnapshot snapshot = contextService.buildStudentSnapshot(
                userId, null, request.careerId(), LocalDate.now()
        );
        String careerName = resolveCareerName(request.careerGoal(), snapshot);
        int targetWeeks = request.targetWeeks() == null ? 8 : request.targetWeeks();
        double overallProgress = snapshot.dashboard() == null
                ? 0.0
                : snapshot.dashboard().getOverallProgress();
        List<String> existingItems = snapshot.activeRoadmap() == null
                ? List.of()
                : snapshot.activeRoadmap().items().stream()
                        .map(i -> i.sequenceOrder() + ". " + i.title() + " [" + i.status() + "]")
                        .toList();
        List<String> inProgressSkills = snapshot.skillGap().inProgressSkills().stream()
                .map(SkillGapItem::skillName)
                .toList();
        List<String> missingSkills = snapshot.skillGap().missingSkills().stream()
                .map(SkillGapItem::skillName)
                .toList();

        int scopeId = safeScopeId(userId);
        String academicLevel = contextService.resolveAcademicLevel(snapshot.profile(), null);
        String cacheKey = AiCacheDAO.hashKey(
                "roadmap|" + normalize(careerName)
                        + "|" + targetWeeks
                        + "|" + normalize(academicLevel)
                        + "|" + missingSkills.size()
                        + "|" + inProgressSkills.size()
                        + "|" + existingItems.size()
        );
        if (!request.shouldRefresh()) {
            Optional<AiCacheDAO.CachedEntry> cached = cacheDAO.findValid("ROADMAP_SUGGEST", cacheKey, scopeId);
            if (cached.isPresent()) {
                RoadmapSuggestResponse parsed = tryReadRoadmapCache(cached.get().responseJson());
                if (parsed != null) {
                    usageDAO.record(userId, "ROADMAP_SUGGEST", DataSource.AI_CACHE.name(),
                            cached.get().modelName(), null, null, 0, "CACHE_HIT");
                    return new RoadmapSuggestResponse(
                            DataSource.AI_CACHE, true, geminiClient.isReady(), cached.get().modelName(),
                            careerName, parsed.summary(), overallProgress,
                            existingItems, inProgressSkills, missingSkills,
                            parsed.suggestedMilestones(), ROADMAP_DISCLAIMER
                    );
                }
            }
        }

        if (!geminiClient.isReady()) {
            usageDAO.record(userId, "ROADMAP_SUGGEST", DataSource.DATABASE.name(), null, null, null, 0, "DB_ONLY");
            List<RoadmapMilestone> dbMilestones = buildDeterministicRoadmapMilestones(
                    snapshot, careerName, targetWeeks
            );
            String summary = dbMilestones.isEmpty()
                    ? "Gemini AI is disabled and no pending skill gaps were found in the database."
                    : "Gemini AI is disabled. Showing deterministic learning stages built from your database profile and skill gaps.";
            return new RoadmapSuggestResponse(
                    DataSource.DATABASE, false, false, null, careerName,
                    summary, overallProgress, existingItems, inProgressSkills, missingSkills,
                    dbMilestones, ROADMAP_DISCLAIMER
            );
        }

        String prompt = AiPromptBuilder.roadmapPrompt(snapshot, careerName, targetWeeks);
        GeminiResponse response = callGemini(userId, "ROADMAP_SUGGEST", prompt, schemas.roadmapSchema(), 0.35);
        JsonNode root = parseNode(response.text());
        String summary = root.path("summary").asText("").trim();
        if (!root.isObject() || summary.isBlank()) {
            throw new AiInvalidResponseException("Gemini AI returned an incomplete roadmap summary.");
        }
        List<RoadmapMilestone> milestones = validateAndOrderMilestones(
                root.path("suggestedMilestones"), targetWeeks
        );
        DataSource source = existingItems.isEmpty() && missingSkills.isEmpty() && inProgressSkills.isEmpty()
                ? DataSource.GEMINI_AI
                : DataSource.DATABASE_PLUS_AI;
        RoadmapSuggestResponse result = new RoadmapSuggestResponse(
                source, false, true, response.modelName(), careerName,
                summary, overallProgress, existingItems, inProgressSkills, missingSkills,
                milestones, ROADMAP_DISCLAIMER
        );
        cacheDAO.save(
                "ROADMAP_SUGGEST", cacheKey, scopeId,
                null, null, snapshot.selectedCareer() == null ? null : snapshot.selectedCareer().careerId(),
                source.name(), response.modelName(), writeJson(result), personalizedTtl()
        );
        return result;
    }

    private List<RoadmapMilestone> validateAndOrderMilestones(
            JsonNode arrayNode,
            int targetWeeks) {
        if (arrayNode == null || !arrayNode.isArray() || arrayNode.isEmpty()) {
            throw new AiInvalidResponseException("Gemini AI returned no roadmap milestones.");
        }
        List<RoadmapMilestone> raw = new ArrayList<>();
        for (JsonNode m : arrayNode) {
            if (!m.isObject()) {
                throw new AiInvalidResponseException("Gemini AI returned a malformed roadmap milestone.");
            }
            String title = m.path("title").asText("").trim();
            String focusSkill = m.path("focusSkill").asText("").trim();
            String stage = m.path("stage").asText("").trim();
            int week = m.path("week").asInt(0);
            int order = m.path("learningOrder").asInt(0);
            String difficulty = m.path("difficulty").asText("").trim().toUpperCase(Locale.ROOT);
            int estimatedHours = m.path("estimatedHours").asInt(0);
            String whyImportant = m.path("whyImportant").asText("").trim();
            List<String> topics = readNonBlankStrings(m.path("topics"));
            List<String> prerequisites = readNonBlankStrings(m.path("prerequisites"));
            List<String> tasks = readNonBlankStrings(m.path("tasks"));
            String miniProject = m.path("miniProject").asText("").trim();
            if (title.isBlank() || focusSkill.isBlank() || stage.isBlank()
                    || week < 1 || week > targetWeeks || order < 1
                    || !ALLOWED_DIFFICULTIES.contains(difficulty)
                    || estimatedHours < 1 || estimatedHours > 100
                    || whyImportant.isBlank() || topics.isEmpty() || tasks.isEmpty()
                    || miniProject.isBlank()) {
                throw new AiInvalidResponseException(
                        "Gemini AI returned an incomplete roadmap milestone.");
            }

            raw.add(new RoadmapMilestone(
                    stage,
                    order,
                    week,
                    title,
                    focusSkill,
                    m.path("relatedSubject").asText("").trim(),
                    difficulty,
                    estimatedHours,
                    topics,
                    prerequisites,
                    whyImportant,
                    tasks,
                    miniProject
            ));
        }
        if (raw.isEmpty()) {
            throw new AiInvalidResponseException("Gemini AI returned no valid roadmap milestones.");
        }

        // Order deterministically by prerequisite/learningOrder/week and re-index learningOrder 1..N.
        raw.sort(Comparator
                .comparingInt((RoadmapMilestone m) -> m.prerequisites().isEmpty() ? 0 : 1)
                .thenComparingInt(RoadmapMilestone::learningOrder)
                .thenComparingInt(RoadmapMilestone::week));

        List<RoadmapMilestone> ordered = new ArrayList<>(raw.size());
        for (int i = 0; i < raw.size(); i++) {
            RoadmapMilestone m = raw.get(i);
            ordered.add(new RoadmapMilestone(
                    m.stage(),
                    i + 1,
                    m.week(),
                    m.title(),
                    m.focusSkill(),
                    m.relatedSubject(),
                    m.difficulty(),
                    m.estimatedHours(),
                    m.topics(),
                    m.prerequisites(),
                    m.whyImportant(),
                    m.tasks(),
                    m.miniProject()
            ));
        }
        return ordered;
    }

    private List<RoadmapMilestone> buildDeterministicRoadmapMilestones(
            StudentSnapshot snapshot,
            String careerName,
            int targetWeeks) {
        List<SkillGapItem> combined = new ArrayList<>();
        combined.addAll(snapshot.skillGap().inProgressSkills());
        combined.addAll(snapshot.skillGap().missingSkills());
        if (combined.isEmpty()) {
            return List.of();
        }
        int total = combined.size();
        List<RoadmapMilestone> milestones = new ArrayList<>(total);
        String previousSkill = null;
        for (int i = 0; i < total; i++) {
            SkillGapItem item = combined.get(i);
            int order = i + 1;
            int week = Math.max(1, Math.min(targetWeeks,
                    (int) Math.ceil((order * (double) targetWeeks) / total)));
            String stage = defaultStageForWeek(week, targetWeeks);
            String difficulty = normalizeDifficulty(item.recommendedLevel());
            int hours = "ESSENTIAL".equalsIgnoreCase(item.importance()) ? 12 : 8;
            List<String> prerequisites = previousSkill == null ? List.of() : List.of(previousSkill);
            String relatedSubject = snapshot.branchSemesterSubjects().isEmpty()
                    ? ""
                    : snapshot.branchSemesterSubjects().get(i % snapshot.branchSemesterSubjects().size())
                            .subjectName();
            milestones.add(new RoadmapMilestone(
                    stage,
                    order,
                    week,
                    "Master " + item.skillName(),
                    item.skillName(),
                    relatedSubject,
                    difficulty,
                    hours,
                    List.of(item.skillName() + " fundamentals", item.skillName() + " applied problem solving"),
                    prerequisites,
                    item.importance() + " skill for " + careerName + " (current status: " + item.learningStatus() + ").",
                    List.of("Study core concepts in " + item.skillName(), "Complete 3 practice exercises"),
                    "Mini project applying " + item.skillName() + " to " + careerName
            ));
            previousSkill = item.skillName();
        }
        return milestones;
    }

    private static String defaultStageForWeek(int week, int targetWeeks) {
        double ratio = targetWeeks <= 0 ? 1.0 : (double) week / targetWeeks;
        if (ratio <= 0.34) {
            return "Stage 1: Foundations";
        }
        if (ratio <= 0.67) {
            return "Stage 2: Core Skills";
        }
        return "Stage 3: Applied Projects";
    }

    private static String normalizeDifficulty(String difficulty) {
        if (difficulty == null || difficulty.isBlank()) {
            return "INTERMEDIATE";
        }
        String upper = difficulty.trim().toUpperCase(Locale.ROOT);
        return ALLOWED_DIFFICULTIES.contains(upper) ? upper : "INTERMEDIATE";
    }

    private List<String> readNonBlankStrings(JsonNode arrayNode) {
        List<String> items = new ArrayList<>();
        if (arrayNode != null && arrayNode.isArray()) {
            for (JsonNode entry : arrayNode) {
                if (entry.isTextual()) {
                    String value = entry.asText().trim();
                    if (!value.isBlank()) {
                        items.add(value);
                    }
                }
            }
        }
        return items;
    }

    private RoadmapSuggestResponse tryReadRoadmapCache(String json) {
        try {
            RoadmapSuggestResponse parsed = objectMapper.readValue(json, RoadmapSuggestResponse.class);
            if (!isCompleteRoadmap(parsed)) {
                return null;
            }
            return parsed;
        } catch (IOException ignored) {
            return null;
        }
    }

    private static boolean isCompleteRoadmap(RoadmapSuggestResponse response) {
        return response != null
                && response.summary() != null && !response.summary().isBlank()
                && response.suggestedMilestones() != null
                && !response.suggestedMilestones().isEmpty()
                && response.suggestedMilestones().stream().allMatch(milestone ->
                        milestone != null
                                && milestone.stage() != null && !milestone.stage().isBlank()
                                && milestone.title() != null && !milestone.title().isBlank()
                                && milestone.focusSkill() != null && !milestone.focusSkill().isBlank()
                                && milestone.difficulty() != null
                                && ALLOWED_DIFFICULTIES.contains(milestone.difficulty())
                                && milestone.whyImportant() != null && !milestone.whyImportant().isBlank()
                                && hasNonBlankItems(milestone.topics())
                                && hasNonBlankItems(milestone.tasks())
                                && milestone.miniProject() != null && !milestone.miniProject().isBlank());
    }

    private static boolean hasNonBlankItems(List<String> values) {
        return values != null && !values.isEmpty()
                && values.stream().allMatch(value -> value != null && !value.isBlank());
    }

    private static boolean isValidPriority(String priority) {
        return "HIGH".equals(priority) || "MEDIUM".equals(priority) || "LOW".equals(priority);
    }

    public CareerGuidanceResponse getCareerGuidance(long userId, CareerGuidanceRequest request) {
        if (request.careerId() != null && contextService.findCareer(request.careerId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Career not found.");
        }
        StudentSnapshot snapshot = contextService.buildStudentSnapshot(
                userId, null, request.careerId(), LocalDate.now()
        );
        String academicLevel = contextService.resolveAcademicLevel(snapshot.profile(), null);
        String careerName = snapshot.selectedCareer() != null
                ? snapshot.selectedCareer().careerName()
                : (snapshot.profile() != null && snapshot.profile().careerGoal() != null
                        && !snapshot.profile().careerGoal().isBlank()
                        ? snapshot.profile().careerGoal().trim()
                        : "Software / Core Engineering");
        String careerDescription = snapshot.selectedCareer() == null
                ? null
                : snapshot.selectedCareer().description();
        List<String> matched = snapshot.skillGap().matchedSkills().stream()
                .map(SkillGapItem::skillName)
                .toList();
        List<String> missing = snapshot.skillGap().missingSkills().stream()
                .map(SkillGapItem::skillName)
                .toList();
        String question = request.question() == null || request.question().isBlank()
                ? "How can I become job-ready for this career path?"
                : request.question().trim();

        int scopeId = safeScopeId(userId);
        String cacheKey = AiCacheDAO.hashKey(
                "career|" + normalize(careerName)
                        + "|" + normalize(question)
                        + "|" + normalize(academicLevel)
                        + "|" + matched.size() + "|" + missing.size()
        );
        if (!request.shouldRefresh()) {
            Optional<AiCacheDAO.CachedEntry> cached = cacheDAO.findValid("CAREER_GUIDANCE", cacheKey, scopeId);
            if (cached.isPresent()) {
                CareerGuidanceResponse parsed = tryReadCareerGuidanceCache(cached.get().responseJson());
                if (parsed != null) {
                    usageDAO.record(userId, "CAREER_GUIDANCE", DataSource.AI_CACHE.name(),
                            cached.get().modelName(), null, null, 0, "CACHE_HIT");
                    return new CareerGuidanceResponse(
                            DataSource.AI_CACHE, true, geminiClient.isReady(), cached.get().modelName(),
                            careerName, academicLevel, parsed.fitSummary(),
                            parsed.recommendedCareerPaths(), matched, missing,
                            parsed.nextSteps(), parsed.recommendedProjects(), parsed.interviewFocusAreas()
                    );
                }
            }
        }

        List<String> catalogCareerNames = contextService.findAllCareersSummary(8).stream()
                .map(c -> c.careerName())
                .toList();
        if (!geminiClient.isReady()) {
            usageDAO.record(userId, "CAREER_GUIDANCE", DataSource.DATABASE.name(), null, null, null, 0, "DB_ONLY");
            return buildDbCareerGuidance(
                    careerName, academicLevel, snapshot, catalogCareerNames, matched, missing
            );
        }

        String prompt = AiPromptBuilder.careerGuidancePrompt(
                snapshot, academicLevel, careerName, careerDescription, catalogCareerNames, question
        );
        GeminiResponse response = callGemini(userId, "CAREER_GUIDANCE", prompt, schemas.careerGuidanceSchema(), 0.35);
        JsonNode root = parseNode(response.text());
        String fitSummary = root.path("fitSummary").asText("").trim();
        List<String> nextSteps = readNonBlankStrings(root.path("nextSteps"));
        if (!root.isObject() || fitSummary.isBlank() || nextSteps.isEmpty()) {
            throw new AiInvalidResponseException("Gemini AI returned incomplete career guidance.");
        }
        List<CareerPathMatch> careerPaths = new ArrayList<>();
        for (JsonNode p : root.path("recommendedCareerPaths")) {
            if (p.isObject()) {
                String name = p.path("careerName").asText("").trim();
                String reason = p.path("matchReason").asText("").trim();
                if (!name.isBlank() && !reason.isBlank()) {
                    careerPaths.add(new CareerPathMatch(name, reason));
                }
            }
        }
        List<String> projects = readNonBlankStrings(root.path("recommendedProjects"));
        List<String> interviewAreas = readNonBlankStrings(root.path("interviewFocusAreas"));
        if (careerPaths.isEmpty() || projects.isEmpty() || interviewAreas.isEmpty()) {
            throw new AiInvalidResponseException("Gemini AI returned incomplete career guidance.");
        }
        DataSource source = matched.isEmpty() && missing.isEmpty()
                ? DataSource.GEMINI_AI
                : DataSource.DATABASE_PLUS_AI;
        CareerGuidanceResponse result = new CareerGuidanceResponse(
                source, false, true, response.modelName(), careerName, academicLevel,
                fitSummary, careerPaths, matched, missing,
                nextSteps,
                projects,
                interviewAreas
        );
        cacheDAO.save(
                "CAREER_GUIDANCE", cacheKey, scopeId,
                null, null, snapshot.selectedCareer() == null ? null : snapshot.selectedCareer().careerId(),
                source.name(), response.modelName(), writeJson(result), personalizedTtl()
        );
        return result;
    }

    public SkillRecommendationsResponse recommendSkills(long userId, SkillRecommendationsRequest request) {
        if (request.careerId() != null && contextService.findCareer(request.careerId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Career not found.");
        }
        StudentSnapshot snapshot = contextService.buildStudentSnapshot(
                userId, null, request.careerId(), LocalDate.now()
        );
        String careerName = snapshot.selectedCareer() != null
                ? snapshot.selectedCareer().careerName()
                : (snapshot.profile() != null && snapshot.profile().careerGoal() != null
                        && !snapshot.profile().careerGoal().isBlank()
                        ? snapshot.profile().careerGoal().trim()
                        : "Target Engineering Role");

        List<SkillRecommendationItem> dbRecommendations = buildDeterministicSkillRecommendations(snapshot);
        int scopeId = safeScopeId(userId);
        String academicLevel = contextService.resolveAcademicLevel(snapshot.profile(), null);
        String cacheKey = AiCacheDAO.hashKey(
                "skills|" + normalize(careerName) + "|" + normalize(academicLevel)
                        + "|" + snapshot.skillGap().missingSkills().size()
                        + "|" + snapshot.skillGap().inProgressSkills().size()
        );

        if (!request.shouldRefresh()) {
            Optional<AiCacheDAO.CachedEntry> cached = cacheDAO.findValid("SKILL_RECOMMENDATIONS", cacheKey, scopeId);
            if (cached.isPresent()) {
                SkillRecommendationsResponse parsed = tryReadSkillCache(cached.get().responseJson());
                if (parsed != null) {
                    usageDAO.record(userId, "SKILL_RECOMMENDATIONS", DataSource.AI_CACHE.name(),
                            cached.get().modelName(), null, null, 0, "CACHE_HIT");
                    return new SkillRecommendationsResponse(
                            DataSource.AI_CACHE, true, geminiClient.isReady(), cached.get().modelName(),
                            careerName, parsed.recommendations(), parsed.summary()
                    );
                }
            }
        }

        if (!geminiClient.isReady()) {
            usageDAO.record(userId, "SKILL_RECOMMENDATIONS", DataSource.DATABASE.name(), null, null, null, 0, "DB_ONLY");
            return new SkillRecommendationsResponse(
                    DataSource.DATABASE, false, false, null, careerName,
                    dbRecommendations,
                    dbRecommendations.isEmpty()
                            ? "No mapped career skills found in database and Gemini AI is currently disabled."
                            : "Showing deterministic skill-gap priorities from the database."
            );
        }

        String prompt = AiPromptBuilder.skillRecommendationsPrompt(snapshot, careerName);
        GeminiResponse response = callGemini(
                userId, "SKILL_RECOMMENDATIONS", prompt, schemas.skillRecommendationsSchema(), 0.3);
        JsonNode root = parseNode(response.text());
        String summary = root.path("summary").asText("").trim();
        if (!root.isObject() || summary.isBlank()) {
            throw new AiInvalidResponseException("Gemini AI returned incomplete skill recommendations.");
        }
        List<SkillRecommendationItem> aiItems = new ArrayList<>();
        for (JsonNode item : root.path("recommendations")) {
            if (!item.isObject()) {
                continue;
            }
            String skillName = item.path("skillName").asText("").trim();
            String priority = item.path("priority").asText("").trim().toUpperCase(Locale.ROOT);
            int estimatedHours = item.path("estimatedHours").asInt(0);
            List<String> actionSteps = readNonBlankStrings(item.path("actionSteps"));
            String practiceProject = item.path("practiceProject").asText("").trim();
            if (skillName.isBlank() || !Set.of("HIGH", "MEDIUM", "LOW").contains(priority)
                    || estimatedHours < 1 || actionSteps.isEmpty() || practiceProject.isBlank()) {
                throw new AiInvalidResponseException(
                        "Gemini AI returned an incomplete skill recommendation.");
            }
            SkillGapItem matchingGap = findGap(snapshot, skillName);
            aiItems.add(new SkillRecommendationItem(
                    matchingGap == null ? null : matchingGap.skillId(),
                    skillName,
                    matchingGap == null ? "RECOMMENDED" : matchingGap.importance(),
                    matchingGap == null ? "UNKNOWN" : matchingGap.currentProficiency(),
                    matchingGap == null ? "INTERMEDIATE" : matchingGap.recommendedLevel(),
                    priority,
                    estimatedHours,
                    actionSteps,
                    practiceProject
            ));
        }
        if (aiItems.isEmpty()) {
            throw new AiInvalidResponseException("Gemini AI returned no valid skill recommendations.");
        }
        DataSource source = dbRecommendations.isEmpty()
                ? DataSource.GEMINI_AI
                : DataSource.DATABASE_PLUS_AI;
        SkillRecommendationsResponse result = new SkillRecommendationsResponse(
                source, false, true, response.modelName(), careerName,
                aiItems.isEmpty() ? dbRecommendations : aiItems,
                summary
        );
        cacheDAO.save(
                "SKILL_RECOMMENDATIONS", cacheKey, scopeId,
                null, null, snapshot.selectedCareer() == null ? null : snapshot.selectedCareer().careerId(),
                source.name(), response.modelName(), writeJson(result), personalizedTtl()
        );
        return result;
    }

    public StudyRecommendationsResponse recommendStudyPlan(
            long userId,
            StudyRecommendationsRequest request) {
        LocalDate focusDate = request.focusDate() == null ? LocalDate.now() : request.focusDate();
        StudentSnapshot snapshot = contextService.buildStudentSnapshot(userId, null, null, focusDate);
        String academicLevel = contextService.resolveAcademicLevel(snapshot.profile(), null);
        double progress = snapshot.dashboard().getOverallProgress();
        int pendingTasks = snapshot.dashboard().getPendingTasks();
        int upcomingSchedules = snapshot.dashboard().getUpcomingScheduleCount();

        int scopeId = safeScopeId(userId);
        String cacheKey = AiCacheDAO.hashKey(
                "study|" + focusDate + "|" + normalize(academicLevel)
                        + "|" + pendingTasks + "|" + upcomingSchedules
                        + "|" + snapshot.skillGap().missingSkills().size()
        );
        if (!request.shouldRefresh()) {
            Optional<AiCacheDAO.CachedEntry> cached = cacheDAO.findValid("STUDY_RECOMMENDATIONS", cacheKey, scopeId);
            if (cached.isPresent()) {
                StudyRecommendationsResponse parsed = tryReadStudyCache(cached.get().responseJson());
                if (parsed != null) {
                    usageDAO.record(userId, "STUDY_RECOMMENDATIONS", DataSource.AI_CACHE.name(),
                            cached.get().modelName(), null, null, 0, "CACHE_HIT");
                    return new StudyRecommendationsResponse(
                            DataSource.AI_CACHE, true, geminiClient.isReady(), cached.get().modelName(),
                            academicLevel, progress, pendingTasks, upcomingSchedules,
                            parsed.recommendations(), parsed.weeklyPriorities(),
                            parsed.pacingTips(), parsed.summary()
                    );
                }
            }
        }

        if (!geminiClient.isReady()) {
            usageDAO.record(userId, "STUDY_RECOMMENDATIONS", DataSource.DATABASE.name(), null, null, null, 0, "DB_ONLY");
            List<StudyRecommendationItem> dbItems = buildDeterministicStudyRecommendations(snapshot);
            List<String> weeklyPriorities = buildDeterministicWeeklyPriorities(snapshot);
            List<String> pacingTips = buildDeterministicPacingTips(snapshot);
            return new StudyRecommendationsResponse(
                    DataSource.DATABASE, false, false, null, academicLevel,
                    progress, pendingTasks, upcomingSchedules, dbItems, weeklyPriorities, pacingTips,
                    "Gemini AI is disabled. Showing deterministic priorities from your pending tasks, schedules, and skill gaps."
            );
        }

        String prompt = AiPromptBuilder.studyRecommendationsPrompt(snapshot, academicLevel);
        GeminiResponse response = callGemini(
                userId, "STUDY_RECOMMENDATIONS", prompt, schemas.studyRecommendationsSchema(), 0.3);
        JsonNode root = parseNode(response.text());
        String summary = root.path("summary").asText("").trim();
        if (!root.isObject() || summary.isBlank()) {
            throw new AiInvalidResponseException("Gemini AI returned an incomplete study plan.");
        }
        List<StudyRecommendationItem> items = new ArrayList<>();
        List<String> weeklyPriorities = readNonBlankStrings(root.path("weeklyPriorities"));
        List<String> pacingTips = readNonBlankStrings(root.path("pacingTips"));
        for (JsonNode item : root.path("recommendations")) {
            if (!item.isObject()) {
                continue;
            }
            String title = item.path("title").asText("").trim();
            String action = item.path("action").asText("").trim();
            String reason = item.path("reason").asText("").trim();
            String priority = item.path("priority").asText("").trim().toUpperCase(Locale.ROOT);
            int suggestedMinutes = item.path("suggestedMinutes").asInt(0);
            if (title.isBlank() || action.isBlank() || reason.isBlank()
                    || !Set.of("HIGH", "MEDIUM", "LOW").contains(priority)
                    || suggestedMinutes < 15) {
                throw new AiInvalidResponseException(
                        "Gemini AI returned an incomplete study recommendation.");
            }
            items.add(new StudyRecommendationItem(
                    title,
                    priority,
                    suggestedMinutes,
                    reason,
                    action
            ));
        }
        if (items.isEmpty() || weeklyPriorities.isEmpty() || pacingTips.isEmpty()) {
            throw new AiInvalidResponseException("Gemini AI returned incomplete study recommendations.");
        }
        StudyRecommendationsResponse result = new StudyRecommendationsResponse(
                DataSource.DATABASE_PLUS_AI, false, true, response.modelName(), academicLevel,
                progress, pendingTasks, upcomingSchedules,
                items,
                weeklyPriorities,
                pacingTips,
                summary
        );
        cacheDAO.save(
                "STUDY_RECOMMENDATIONS", cacheKey, scopeId,
                null, null, null,
                DataSource.DATABASE_PLUS_AI.name(), response.modelName(),
                writeJson(result), personalizedTtl()
        );
        return result;
    }

    private CareerGuidanceResponse buildDbCareerGuidance(
            String careerName,
            String academicLevel,
            StudentSnapshot snapshot,
            List<String> catalogCareers,
            List<String> matched,
            List<String> missing) {
        List<CareerPathMatch> paths = new ArrayList<>();
        paths.add(new CareerPathMatch(
                careerName,
                matched.isEmpty()
                        ? "Aligns with your selected career focus; start with foundational required skills."
                        : "Matches " + matched.size() + " of your existing/completed skills: " + String.join(", ", matched)
        ));
        for (String candidate : catalogCareers) {
            if (!candidate.equalsIgnoreCase(careerName) && paths.size() < 3) {
                paths.add(new CareerPathMatch(
                        candidate,
                        "Available engineering career path in the platform catalogue."
                ));
            }
        }
        List<String> nextSteps = new ArrayList<>();
        if (!missing.isEmpty()) {
            nextSteps.add("Prioritize missing career skills: " + String.join(", ", missing));
        }
        if (!snapshot.skillGap().inProgressSkills().isEmpty()) {
            nextSteps.add("Complete in-progress skills: " + snapshot.skillGap().inProgressSkills().stream()
                    .map(SkillGapItem::skillName).collect(Collectors.joining(", ")));
        }
        if (nextSteps.isEmpty()) {
            nextSteps.add("Explore projects and technical interview preparation for " + careerName + ".");
        }
        return new CareerGuidanceResponse(
                DataSource.DATABASE, false, false, null, careerName, academicLevel,
                "Gemini AI is disabled. Showing deterministic skill alignment ("
                        + matched.size() + " matched, " + missing.size() + " missing) from the database.",
                paths, matched, missing, nextSteps, List.of(), List.of()
        );
    }

    private List<SkillRecommendationItem> buildDeterministicSkillRecommendations(StudentSnapshot snapshot) {
        List<SkillRecommendationItem> items = new ArrayList<>();
        for (SkillGapItem gap : snapshot.skillGap().inProgressSkills()) {
            items.add(new SkillRecommendationItem(
                    gap.skillId(), gap.skillName(), gap.importance(),
                    gap.currentProficiency(), gap.recommendedLevel(), "HIGH",
                    10,
                    List.of("Continue advancing " + gap.skillName() + " from " + gap.currentProficiency()
                            + " to " + gap.recommendedLevel() + "."),
                    "Complete an intermediate applied exercise in " + gap.skillName()
            ));
        }
        for (SkillGapItem gap : snapshot.skillGap().missingSkills()) {
            String priority = "ESSENTIAL".equalsIgnoreCase(gap.importance()) ? "HIGH" : "MEDIUM";
            items.add(new SkillRecommendationItem(
                    gap.skillId(), gap.skillName(), gap.importance(),
                    gap.currentProficiency(), gap.recommendedLevel(), priority,
                    "HIGH".equals(priority) ? 20 : 12,
                    List.of("Review core concepts in " + gap.skillName(), "Practice exercises aligned with " + gap.recommendedLevel() + " level."),
                    "Build a small portfolio project using " + gap.skillName()
            ));
        }
        return items;
    }

    private List<StudyRecommendationItem> buildDeterministicStudyRecommendations(StudentSnapshot snapshot) {
        List<StudyRecommendationItem> items = new ArrayList<>(snapshot.tasks().stream()
                .filter(t -> !"COMPLETED".equalsIgnoreCase(t.status()))
                .limit(4)
                .map(t -> new StudyRecommendationItem(
                        t.title(),
                        t.priority() == null ? "MEDIUM" : t.priority(),
                        t.estimatedMinutes() == null ? 45 : t.estimatedMinutes(),
                        "Pending study task scheduled for " + (t.scheduledDate() == null ? "upcoming session" : t.scheduledDate()),
                        "Complete this task and mark it done in Study Tasks."
                ))
                .toList());
        for (SkillGapItem gap : snapshot.skillGap().missingSkills()) {
            if (items.size() >= 5) {
                break;
            }
            items.add(new StudyRecommendationItem(
                    "Build skill: " + gap.skillName(),
                    "ESSENTIAL".equalsIgnoreCase(gap.importance()) ? "HIGH" : "MEDIUM",
                    45,
                    "Identified career skill gap (" + gap.importance() + ").",
                    "Study fundamentals and complete one practice exercise for " + gap.skillName() + "."
            ));
        }
        return items;
    }

    private List<String> buildDeterministicWeeklyPriorities(StudentSnapshot snapshot) {
        List<String> priorities = new ArrayList<>();
        if (snapshot.dashboard().getPendingTasks() > 0) {
            priorities.add("Clear " + snapshot.dashboard().getPendingTasks() + " pending study task(s).");
        }
        if (snapshot.dashboard().getUpcomingScheduleCount() > 0) {
            priorities.add("Follow your " + snapshot.dashboard().getUpcomingScheduleCount() + " upcoming scheduled session(s).");
        }
        if (!snapshot.skillGap().missingSkills().isEmpty()) {
            priorities.add("Address top missing skill: " + snapshot.skillGap().missingSkills().get(0).skillName() + ".");
        }
        if (priorities.isEmpty()) {
            priorities.add("Maintain steady revision of your current semester subjects.");
        }
        return priorities;
    }

    private List<String> buildDeterministicPacingTips(StudentSnapshot snapshot) {
        List<String> tips = new ArrayList<>();
        if (snapshot.profile() != null && snapshot.profile().dailyStudyHours() != null) {
            tips.add("Protect your " + snapshot.profile().dailyStudyHours().toPlainString()
                    + "h daily study target using 45-minute focused blocks with 15-minute breaks.");
        } else {
            tips.add("Keep sessions focused in 45-minute blocks with short breaks.");
        }
        tips.add("Review difficult topics earlier in the day before routine tasks.");
        return tips;
    }

    private static String normalizePriority(String priority) {
        if (priority == null || priority.isBlank()) {
            return "MEDIUM";
        }
        String upper = priority.trim().toUpperCase(Locale.ROOT);
        return ("HIGH".equals(upper) || "MEDIUM".equals(upper) || "LOW".equals(upper)) ? upper : "MEDIUM";
    }

    private CareerGuidanceResponse tryReadCareerGuidanceCache(String json) {
        try {
            CareerGuidanceResponse parsed = objectMapper.readValue(json, CareerGuidanceResponse.class);
            if (parsed == null || parsed.fitSummary() == null || parsed.fitSummary().isBlank()
                    || parsed.nextSteps() == null || parsed.nextSteps().isEmpty()
                    || parsed.recommendedCareerPaths() == null || parsed.recommendedCareerPaths().isEmpty()
                    || parsed.recommendedProjects() == null || parsed.recommendedProjects().isEmpty()
                    || parsed.interviewFocusAreas() == null || parsed.interviewFocusAreas().isEmpty()
                    || parsed.recommendedCareerPaths().stream().anyMatch(path -> path == null
                            || path.careerName() == null || path.careerName().isBlank()
                            || path.matchReason() == null || path.matchReason().isBlank())
                    || !hasNonBlankItems(parsed.recommendedProjects())
                    || !hasNonBlankItems(parsed.interviewFocusAreas())
                    || !hasNonBlankItems(parsed.nextSteps())) {
                return null;
            }
            return parsed;
        } catch (IOException ignored) {
            return null;
        }
    }

    private SkillRecommendationsResponse tryReadSkillCache(String json) {
        try {
            SkillRecommendationsResponse parsed = objectMapper.readValue(json, SkillRecommendationsResponse.class);
            if (parsed == null || parsed.summary() == null || parsed.summary().isBlank()
                    || parsed.recommendations() == null || parsed.recommendations().isEmpty()) {
                return null;
            }
            if (parsed.recommendations().stream().anyMatch(item -> item == null
                    || item.skillName() == null || item.skillName().isBlank()
                    || !isValidPriority(item.priority())
                    || !hasNonBlankItems(item.actionSteps())
                    || item.practiceProject() == null || item.practiceProject().isBlank()
                    || item.estimatedHours() < 1)) {
                return null;
            }
            return parsed;
        } catch (IOException ignored) {
            return null;
        }
    }

    private StudyRecommendationsResponse tryReadStudyCache(String json) {
        try {
            StudyRecommendationsResponse parsed = objectMapper.readValue(json, StudyRecommendationsResponse.class);
            if (parsed == null || parsed.summary() == null || parsed.summary().isBlank()
                    || parsed.recommendations() == null || parsed.recommendations().isEmpty()
                    || !hasNonBlankItems(parsed.weeklyPriorities())
                    || !hasNonBlankItems(parsed.pacingTips())) {
                return null;
            }
            if (parsed.recommendations().stream().anyMatch(item -> item == null
                    || item.title() == null || item.title().isBlank()
                    || item.reason() == null || item.reason().isBlank()
                    || item.action() == null || item.action().isBlank()
                    || !isValidPriority(item.priority())
                    || item.suggestedMinutes() < 15)) {
                return null;
            }
            return parsed;
        } catch (IOException ignored) {
            return null;
        }
    }

    private SkillGapItem findGap(StudentSnapshot snapshot, String skillName) {
        if (skillName == null || skillName.isBlank()) {
            return null;
        }
        String normalized = normalize(skillName);
        for (SkillGapItem item : snapshot.skillGap().missingSkills()) {
            if (normalize(item.skillName()).equals(normalized)) {
                return item;
            }
        }
        for (SkillGapItem item : snapshot.skillGap().inProgressSkills()) {
            if (normalize(item.skillName()).equals(normalized)) {
                return item;
            }
        }
        return null;
    }

    private String resolveCareerName(String requestedGoal, StudentSnapshot snapshot) {
        if (requestedGoal != null && !requestedGoal.isBlank()) {
            return requestedGoal.trim();
        }
        if (snapshot.selectedCareer() != null) {
            return snapshot.selectedCareer().careerName();
        }
        if (snapshot.profile() != null && snapshot.profile().careerGoal() != null
                && !snapshot.profile().careerGoal().isBlank()) {
            return snapshot.profile().careerGoal().trim();
        }
        return "Software Engineer";
    }

    private GeminiResponse callGemini(
            long userId,
            String featureType,
            String prompt,
            JsonNode schema,
            double temperature) {
        try {
            rateLimiter.checkAndAcquire(userId);
        } catch (AiRateLimitException exception) {
            usageDAO.record(userId, featureType, DataSource.GEMINI_AI.name(),
                    geminiClient.modelName(), null, null, 0, "RATE_LIMITED");
            throw exception;
        }
        long start = System.currentTimeMillis();
        try {
            GeminiResponse response = geminiClient.generate(
                    GeminiRequest.structured(
                            AiPromptBuilder.BASE_SYSTEM_INSTRUCTION,
                            prompt,
                            schema,
                            temperature
                    )
            );
            long latency = System.currentTimeMillis() - start;
            usageDAO.record(userId, featureType, DataSource.DATABASE_PLUS_AI.name(),
                    response.modelName(), response.promptTokens(), response.outputTokens(),
                    latency, "SUCCESS");
            return response;
        } catch (RuntimeException exception) {
            long latency = System.currentTimeMillis() - start;
            usageDAO.record(userId, featureType, DataSource.DATABASE_PLUS_AI.name(),
                    geminiClient.modelName(), null, null, latency, "ERROR");
            throw exception;
        }
    }

    private Duration personalizedTtl() {
        return Duration.ofHours(properties.getPersonalizedCacheTtlHours());
    }

    private static int safeScopeId(long userId) {
        if (userId <= 0 || userId > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Invalid student user ID.");
        }
        return (int) userId;
    }

    private JsonNode parseNode(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (IOException exception) {
            throw new AiInvalidResponseException("Gemini AI returned invalid JSON.", exception);
        }
    }

    private List<String> readStringList(JsonNode arrayNode) {
        List<String> items = new ArrayList<>();
        if (arrayNode != null && arrayNode.isArray()) {
            for (JsonNode entry : arrayNode) {
                if (entry.isTextual()) {
                    items.add(entry.asText());
                }
            }
        }
        return items;
    }

    private <T> T readJson(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read cached AI advisory payload.", exception);
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to serialize AI advisory payload.", exception);
        }
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
