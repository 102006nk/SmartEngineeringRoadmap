package com.smartengineering.backend.ai.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.backend.ai.client.GeminiClient;
import com.smartengineering.backend.ai.client.GeminiClient.GeminiRequest;
import com.smartengineering.backend.ai.client.GeminiClient.GeminiResponse;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiInvalidResponseException;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiRateLimitException;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiUnavailableException;
import com.smartengineering.backend.ai.config.GeminiProperties;
import com.smartengineering.backend.ai.context.AiContextDAO.ResourceContext;
import com.smartengineering.backend.ai.context.AiContextDAO.SkillContext;
import com.smartengineering.backend.ai.context.AiContextDAO.StudentProfileContext;
import com.smartengineering.backend.ai.context.AiContextDAO.SubjectContext;
import com.smartengineering.backend.ai.context.AiContextService;
import com.smartengineering.backend.ai.dao.AiCacheDAO;
import com.smartengineering.backend.ai.dao.AiQuizDAO;
import com.smartengineering.backend.ai.dao.AiUsageDAO;
import com.smartengineering.backend.ai.dto.AiDtos.DataSource;
import com.smartengineering.backend.ai.dto.AiDtos.Difficulty;
import com.smartengineering.backend.ai.dto.AiDtos.ExplanationRequest;
import com.smartengineering.backend.ai.dto.AiDtos.ExplanationResponse;
import com.smartengineering.backend.ai.dto.AiDtos.NoteDefinition;
import com.smartengineering.backend.ai.dto.AiDtos.NoteDepth;
import com.smartengineering.backend.ai.dto.AiDtos.NoteExample;
import com.smartengineering.backend.ai.dto.AiDtos.PracticeQuestionItem;
import com.smartengineering.backend.ai.dto.AiDtos.PracticeQuestionType;
import com.smartengineering.backend.ai.dto.AiDtos.PracticeQuestionsRequest;
import com.smartengineering.backend.ai.dto.AiDtos.PracticeQuestionsResponse;
import com.smartengineering.backend.ai.dto.AiDtos.PublicQuizQuestion;
import com.smartengineering.backend.ai.dto.AiDtos.QuizGenerateRequest;
import com.smartengineering.backend.ai.dto.AiDtos.QuizGenerateResponse;
import com.smartengineering.backend.ai.dto.AiDtos.QuizQuestionResult;
import com.smartengineering.backend.ai.dto.AiDtos.QuizSubmitRequest;
import com.smartengineering.backend.ai.dto.AiDtos.QuizSubmitResponse;
import com.smartengineering.backend.ai.dto.AiDtos.QuizSummaryResponse;
import com.smartengineering.backend.ai.dto.AiDtos.ResourceItem;
import com.smartengineering.backend.ai.dto.AiDtos.ResourceRecommendRequest;
import com.smartengineering.backend.ai.dto.AiDtos.ResourceRecommendResponse;
import com.smartengineering.backend.ai.dto.AiDtos.StoredQuizQuestion;
import com.smartengineering.backend.ai.dto.AiDtos.SubjectNotesRequest;
import com.smartengineering.backend.ai.dto.AiDtos.SubjectNotesResponse;
import com.smartengineering.backend.ai.prompt.AiPromptBuilder;
import com.smartengineering.backend.ai.prompt.AiResponseSchemas;
import com.smartengineering.backend.ai.security.AiRateLimiter;
import com.smartengineering.backend.tracking.ActivityHistoryService;
import com.smartengineering.backend.tracking.SkillTrackingService;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

@Service
@Profile("!roadmap")
public class AiContentService {

    private static final Logger LOGGER =
            Logger.getLogger(AiContentService.class.getName());
    private static final int SHARED_SCOPE = 0;
    private static final Set<String> ALLOWED_RESOURCE_TYPES = Set.of(
            "VIDEO", "PDF", "BOOK", "WEBSITE", "COURSE", "DOCUMENTATION",
            "CODING_CHALLENGE", "TUTORIAL", "REPOSITORY", "EXERCISE",
            "SIMULATION", "QUIZ"
    );
    private static final int PRACTICE_RESOURCE_TARGET = 3;
    private static final Set<String> ONLINE_COURSE_PLATFORMS = Set.of(
            "COURSERA", "UDEMY", "EDX", "MIT_OCW", "NPTEL"
    );
    private static final Set<String> PROGRAMMING_TOPIC_TERMS = Set.of(
            "programming", "coding", "software", "algorithm", "algorithms",
            "data structure", "data structures",
            "java", "python", "javascript", "typescript", "kotlin", "swift",
            "ruby", "rust", "golang", "php", "sql", "html", "css",
            "web development", "object oriented", "oop", "react", "node js",
            "array", "linked list", "binary tree", "graph traversal",
            "dynamic programming", "recursion", "c++", "c#",
            "c programming", "c language", "go programming", "go language"
    );
    private static final Set<String> ALLOWED_DIFFICULTIES = Set.of(
            "BEGINNER", "INTERMEDIATE", "ADVANCED"
    );
    private static final Set<String> PLACEHOLDER_HOSTS = Set.of(
            "localhost", "127.0.0.1", "0.0.0.0", "::1",
            "example.com", "www.example.com", "example.org", "example.net", "example.invalid"
    );
    private static final Set<String> ALLOWED_QUESTION_CATEGORIES = Set.of(
            "CONCEPTUAL", "APPLICATION", "PROBLEM_SOLVING"
    );
    private static final String AI_RESOURCE_DISCLAIMER =
            "AI Suggested means Gemini proposed the resource. Platform Fallback opens an official platform search or learning page, not a specific independently verified item. URL Verified means an approved HTTPS learning site returned a successful response; it does not verify the resource's content or topical accuracy.";

    private final AiContextService contextService;
    private final AiCacheDAO cacheDAO;
    private final AiQuizDAO quizDAO;
    private final AiUsageDAO usageDAO;
    private final GeminiClient geminiClient;
    private final GeminiProperties properties;
    private final AiRateLimiter rateLimiter;
    private final ResourceUrlVerifier resourceUrlVerifier;
    private final ObjectMapper objectMapper;
    private final ActivityHistoryService activityHistoryService;
    private final SkillTrackingService skillTrackingService;
    private final AiResponseSchemas schemas;

    public AiContentService(
            AiContextService contextService,
            AiCacheDAO cacheDAO,
            AiQuizDAO quizDAO,
            AiUsageDAO usageDAO,
            GeminiClient geminiClient,
            GeminiProperties properties,
            AiRateLimiter rateLimiter,
            ResourceUrlVerifier resourceUrlVerifier,
            @Qualifier("aiObjectMapper") ObjectMapper objectMapper,
            ActivityHistoryService activityHistoryService,
            SkillTrackingService skillTrackingService) {
        this.contextService = contextService;
        this.cacheDAO = cacheDAO;
        this.quizDAO = quizDAO;
        this.usageDAO = usageDAO;
        this.geminiClient = geminiClient;
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.resourceUrlVerifier = resourceUrlVerifier;
        this.objectMapper = objectMapper;
        this.activityHistoryService = activityHistoryService;
        this.skillTrackingService = skillTrackingService;
        this.schemas = new AiResponseSchemas(objectMapper);
    }

    private static boolean isPdfResourceUrl(URI uri) {
        String path = uri.getPath();
        return path != null && path.toLowerCase(Locale.ROOT).endsWith(".pdf");
    }

    private static boolean isReliablePdfResourceUrl(URI uri, String platform) {
        if (isPdfResourceUrl(uri)) {
            return true;
        }
        String path = uri.getPath();
        if (!"MIT_OCW".equals(platform)
                || !"ocw.mit.edu".equalsIgnoreCase(uri.getHost())
                || path == null
                || !"/search".equalsIgnoreCase(path.replaceAll("/+$", ""))) {
            return false;
        }
        String query = uri.getRawQuery();
        if (query == null) {
            return false;
        }
        return java.util.Arrays.stream(query.split("&"))
                .anyMatch(parameter -> parameter.startsWith("q=")
                        && parameter.length() > 2);
    }

    private static String resourceCategory(String type, String platform) {
        String normalizedType = type == null ? "" : type.toUpperCase(Locale.ROOT);
        if (AiResourceRecommendationRules.isCodingPracticeResource(platform, normalizedType)) {
            return "CODING_PRACTICE";
        }
        if ("YOUTUBE".equals(platform) || "VIDEO".equals(normalizedType)) {
            return "VIDEO_TUTORIALS";
        }
        if ("OFFICIAL_DOCUMENTATION".equals(platform) || "DOCUMENTATION".equals(normalizedType)) {
            return "OFFICIAL_DOCUMENTATION";
        }
        if ("COURSE".equals(normalizedType)) {
            return "ONLINE_COURSES";
        }
        String category = switch (normalizedType) {
            case "PDF" -> "PDF_STUDY_NOTES";
            case "BOOK" -> "BOOKS";
            case "TUTORIAL" -> "TUTORIALS";
            default -> null;
        };
        if (category != null) {
            return category;
        }
        if (ONLINE_COURSE_PLATFORMS.contains(platform)) {
            return "ONLINE_COURSES";
        }
        return AiResourceRecommendationRules.isPracticeResource(platform, normalizedType)
                ? "INTERACTIVE_PRACTICE"
                : "OTHER_LEARNING";
    }

    public SubjectNotesResponse generateSubjectNotes(long userId, SubjectNotesRequest request) {
        SubjectContext subject = request.subjectId() == null
                ? null
                : contextService.findSubject(request.subjectId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Subject not found."));
        String requestedSubjectName = request.subjectName() == null
                ? null
                : request.subjectName().trim();
        String subjectTitle = subject != null
                ? subject.subjectCode() + " - " + subject.subjectName()
                : requestedSubjectName;
        if (subjectTitle == null || subjectTitle.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide either subjectId or subjectName.");
        }
        String depth = (request.depth() == null ? NoteDepth.STANDARD : request.depth()).name();
        String difficulty = (request.difficulty() == null
                ? Difficulty.INTERMEDIATE
                : request.difficulty()).name();
        String topic = request.topic() == null ? "" : request.topic().trim();
        StudentProfileContext profile = contextService.findStudentProfile(userId).orElse(null);
        String academicLevel = contextService.resolveAcademicLevel(profile, subject);

        List<ResourceContext> dbResources = contextService.findMatchingResources(
                userId, request.subjectId(), null, null, null,
                topic.isBlank() ? null : topic, 8
        );
        List<ResourceItem> relatedDbItems = toDbResourceItems(dbResources);

        String cacheKey = AiCacheDAO.hashKey(
                "notes|" + normalize(subjectTitle)
                        + "|" + normalize(topic)
                        + "|" + depth
                        + "|" + normalize(academicLevel)
        );
        if (!request.shouldRefresh()) {
            Optional<AiCacheDAO.CachedEntry> cached = cacheDAO.findValid("SUBJECT_NOTES", cacheKey, SHARED_SCOPE);
            if (cached.isPresent()) {
                SubjectNotesResponse parsed = tryReadNotesCache(cached.get().responseJson());
                if (parsed != null) {
                    usageDAO.record(userId, "SUBJECT_NOTES", DataSource.AI_CACHE.name(),
                            cached.get().modelName(), null, null, 0, "CACHE_HIT");
                    return new SubjectNotesResponse(
                            DataSource.AI_CACHE, true, geminiClient.isReady(), cached.get().modelName(),
                            request.subjectId(), subjectTitle, academicLevel,
                            parsed.overview(),
                            nonNullList(parsed.keyConcepts()),
                            nonNullList(parsed.definitions()),
                            nonNullList(parsed.explanations()),
                            nonNullList(parsed.examples()),
                            nonNullList(parsed.formulasOrCode()),
                            nonNullList(parsed.examPoints()),
                            parsed.summary(),
                            relatedDbItems
                    );
                }
            }
        }

        if (!geminiClient.isReady()) {
            usageDAO.record(userId, "SUBJECT_NOTES", DataSource.DATABASE.name(), null, null, null, 0, "DB_ONLY");
            return buildDbOnlyNotes(
                    request.subjectId(), subjectTitle, academicLevel, subject, dbResources, relatedDbItems
            );
        }

        String prompt = AiPromptBuilder.subjectNotesPrompt(
                subjectTitle,
                subject == null ? null : subject.description(),
                topic.isBlank() ? "Full subject overview" : topic,
                depth,
                difficulty,
                academicLevel,
                dbResources
        );
        TimedGeminiResponse ai = callGemini(userId, "SUBJECT_NOTES", prompt, schemas.subjectNotesSchema(), 0.3);
        DataSource source = dbResources.isEmpty() ? DataSource.GEMINI_AI : DataSource.DATABASE_PLUS_AI;
        SubjectNotesResponse result = validateAndBuildSubjectNotes(
                source,
                ai.response().modelName(),
                request.subjectId(),
                subjectTitle,
                academicLevel,
                ai.response().text(),
                relatedDbItems
        );
        cacheDAO.save(
                "SUBJECT_NOTES", cacheKey, SHARED_SCOPE,
                request.subjectId(), null, null,
                source.name(), ai.response().modelName(),
                writeJson(result), sharedTtl()
        );
        return result;
    }

    private SubjectNotesResponse buildDbOnlyNotes(
            Integer subjectId,
            String subjectTitle,
            String academicLevel,
            SubjectContext subject,
            List<ResourceContext> dbResources,
            List<ResourceItem> relatedDbItems) {
        String overview = (subject != null && subject.description() != null && !subject.description().isBlank())
                ? subject.description().trim()
                : "AI notes are currently disabled. Showing database metadata only.";
        List<String> explanations = dbResources.stream()
                .filter(r -> r.description() != null && !r.description().isBlank())
                .map(r -> r.title() + ": " + r.description().trim())
                .toList();
        return new SubjectNotesResponse(
                DataSource.DATABASE, false, false, null,
                subjectId, subjectTitle, academicLevel,
                overview,
                List.of(),
                List.of(),
                explanations,
                List.of(),
                List.of(),
                List.of(),
                "Enable Gemini AI on the backend to generate full structured notes.",
                relatedDbItems
        );
    }

    private SubjectNotesResponse validateAndBuildSubjectNotes(
            DataSource source,
            String modelName,
            Integer subjectId,
            String subjectTitle,
            String academicLevel,
            String rawJson,
            List<ResourceItem> relatedDbItems) {
        JsonNode node = parseNode(rawJson);
        if (!node.isObject()) {
            throw new AiInvalidResponseException("Gemini AI returned invalid subject notes structure.");
        }
        String overview = node.path("overview").asText("").trim();
        String summary = node.path("summary").asText("").trim();
        List<String> keyConcepts = readNonBlankStrings(node.path("keyConcepts"));
        List<NoteDefinition> definitions = readDefinitions(node.path("definitions"));
        List<String> explanations = readNonBlankStrings(node.path("explanations"));
        List<NoteExample> examples = readExamples(node.path("examples"));
        List<String> formulasOrCode = readNonBlankStrings(node.path("formulasOrCode"));
        List<String> examPoints = readNonBlankStrings(node.path("examPoints"));

        if (overview.isBlank() || keyConcepts.isEmpty() || definitions.isEmpty()
                || explanations.isEmpty() || examples.isEmpty() || examPoints.isEmpty()
                || summary.isBlank()) {
            throw new AiInvalidResponseException(
                    "Gemini AI returned incomplete subject notes (missing a core section)."
            );
        }
        return new SubjectNotesResponse(
                source, false, true, modelName,
                subjectId, subjectTitle, academicLevel,
                overview, keyConcepts, definitions, explanations,
                examples, formulasOrCode, examPoints, summary, relatedDbItems
        );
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

    private List<NoteDefinition> readDefinitions(JsonNode arrayNode) {
        List<NoteDefinition> items = new ArrayList<>();
        if (arrayNode != null && arrayNode.isArray()) {
            for (JsonNode entry : arrayNode) {
                if (entry.isObject()) {
                    String term = entry.path("term").asText("").trim();
                    String definition = entry.path("definition").asText("").trim();
                    if (!term.isBlank() && !definition.isBlank()) {
                        items.add(new NoteDefinition(term, definition));
                    }
                }
            }
        }
        return items;
    }

    private List<NoteExample> readExamples(JsonNode arrayNode) {
        List<NoteExample> items = new ArrayList<>();
        if (arrayNode != null && arrayNode.isArray()) {
            for (JsonNode entry : arrayNode) {
                if (entry.isObject()) {
                    String title = entry.path("title").asText("").trim();
                    String explanation = entry.path("explanation").asText("").trim();
                    if (!title.isBlank() && !explanation.isBlank()) {
                        items.add(new NoteExample(title, explanation));
                    }
                }
            }
        }
        return items;
    }

    private SubjectNotesResponse tryReadNotesCache(String json) {
        try {
            SubjectNotesResponse parsed = objectMapper.readValue(json, SubjectNotesResponse.class);
            if (!isCompleteNotes(parsed)) {
                return null;
            }
            return parsed;
        } catch (IOException ignored) {
            return null;
        }
    }

    private static <T> List<T> nonNullList(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static boolean isCompleteNotes(SubjectNotesResponse notes) {
        return notes != null
                && notes.overview() != null && !notes.overview().isBlank()
                && notes.keyConcepts() != null && !notes.keyConcepts().isEmpty()
                && notes.keyConcepts().stream().allMatch(value -> value != null && !value.isBlank())
                && notes.definitions() != null && !notes.definitions().isEmpty()
                && notes.definitions().stream().allMatch(definition -> definition != null
                        && definition.term() != null && !definition.term().isBlank()
                        && definition.definition() != null && !definition.definition().isBlank())
                && notes.explanations() != null && !notes.explanations().isEmpty()
                && notes.explanations().stream().allMatch(value -> value != null && !value.isBlank())
                && notes.examples() != null && !notes.examples().isEmpty()
                && notes.examples().stream().allMatch(example -> example != null
                        && example.title() != null && !example.title().isBlank()
                        && example.explanation() != null && !example.explanation().isBlank())
                && notes.examPoints() != null && !notes.examPoints().isEmpty()
                && notes.examPoints().stream().allMatch(value -> value != null && !value.isBlank())
                && notes.summary() != null && !notes.summary().isBlank();
    }

    public ExplanationResponse explainTopic(long userId, ExplanationRequest request) {
        SubjectContext subject = request.subjectId() == null
                ? null
                : contextService.findSubject(request.subjectId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Subject not found."));
        String level = (request.level() == null ? Difficulty.INTERMEDIATE : request.level()).name();
        String topic = request.topic().trim();
        String customSubjectName = normalizeCustomSubjectName(request.subjectName());
        List<ResourceContext> dbResources = contextService.findMatchingResources(
                userId, request.subjectId(), null, null, null, topic, 5
        );

        String cacheKey = AiCacheDAO.hashKey(
                "explain|" + (request.subjectId() == null ? 0 : request.subjectId())
                        + "|" + normalize(customSubjectName)
                        + "|" + normalize(topic) + "|" + level);
        if (!request.shouldRefresh()) {
            Optional<AiCacheDAO.CachedEntry> cached = cacheDAO.findValid("TOPIC_EXPLANATION", cacheKey, SHARED_SCOPE);
            if (cached.isPresent()) {
                usageDAO.record(userId, "TOPIC_EXPLANATION", DataSource.AI_CACHE.name(),
                        cached.get().modelName(), null, null, 0, "CACHE_HIT");
                ExplanationResponse parsed = tryReadExplanationCache(cached.get().responseJson());
                if (parsed != null) {
                    return new ExplanationResponse(
                            DataSource.AI_CACHE, true, geminiClient.isReady(), cached.get().modelName(),
                            topic, level, parsed.definition(), parsed.intuition(),
                            parsed.stepByStep(), parsed.workedExample(),
                            parsed.commonMistakes(), parsed.relatedTopics()
                    );
                }
            }
        }

        if (!geminiClient.isReady()) {
            if (!dbResources.isEmpty() || (subject != null && subject.description() != null)) {
                String fallbackDef = !dbResources.isEmpty() && dbResources.get(0).description() != null
                        ? dbResources.get(0).description()
                        : subject.description();
                usageDAO.record(userId, "TOPIC_EXPLANATION", DataSource.DATABASE.name(), null, null, null, 0, "DB_ONLY");
                return new ExplanationResponse(
                        DataSource.DATABASE, false, false, null, topic, level,
                        fallbackDef,
                        "Gemini AI is disabled; showing matching database description.",
                        List.of(), "", List.of(), List.of()
                );
            }
            throw new AiUnavailableException(
                    "No database explanation found for this topic and Gemini AI is currently disabled.");
        }

        String prompt = AiPromptBuilder.explanationPrompt(
                topic, level, subject, customSubjectName, dbResources);
        TimedGeminiResponse ai = callGemini(userId, "TOPIC_EXPLANATION", prompt, schemas.explanationSchema(), 0.35);
        JsonNode node = parseNode(ai.response().text());
        DataSource source = dbResources.isEmpty() ? DataSource.GEMINI_AI : DataSource.DATABASE_PLUS_AI;
        ExplanationResponse result = new ExplanationResponse(
                source, false, true, ai.response().modelName(), topic, level,
                node.path("definition").asText(""),
                node.path("intuition").asText(""),
                readNonBlankStrings(node.path("stepByStep")),
                node.path("workedExample").asText(""),
                readNonBlankStrings(node.path("commonMistakes")),
                readNonBlankStrings(node.path("relatedTopics"))
        );
        if (!isCompleteExplanation(result)) {
            throw new AiInvalidResponseException(
                    "Gemini AI returned an incomplete topic explanation."
            );
        }
        cacheDAO.save(
                "TOPIC_EXPLANATION", cacheKey, SHARED_SCOPE,
                request.subjectId(), null, null,
                source.name(), ai.response().modelName(),
                writeJson(result), sharedTtl()
        );
        return result;
    }

    private ExplanationResponse tryReadExplanationCache(String json) {
        try {
            ExplanationResponse parsed = objectMapper.readValue(json, ExplanationResponse.class);
            return isCompleteExplanation(parsed) ? parsed : null;
        } catch (IOException ignored) {
            return null;
        }
    }

    private static boolean isCompleteExplanation(ExplanationResponse response) {
        return response != null
                && response.definition() != null && !response.definition().isBlank()
                && response.intuition() != null && !response.intuition().isBlank()
                && response.stepByStep() != null && !response.stepByStep().isEmpty()
                && response.stepByStep().stream().allMatch(step -> step != null && !step.isBlank())
                && response.workedExample() != null && !response.workedExample().isBlank();
    }

    public ResourceRecommendResponse recommendResources(long userId, ResourceRecommendRequest request) {
        SubjectContext subject = request.subjectId() == null
                ? null
                : contextService.findSubject(request.subjectId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Subject not found."));
        SkillContext skill = request.skillId() == null
                ? null
                : contextService.findSkill(request.skillId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Skill not found."));
        int maxItems = request.maxItems() == null ? 6 : request.maxItems();
        String difficulty = request.difficulty() == null ? null : request.difficulty().name();
        String requestedType = normalizeResourceTypeFilter(request.type());
        String topic = request.topic() == null ? "" : request.topic().trim();
        StudentProfileContext profile = contextService.findStudentProfile(userId).orElse(null);
        String academicLevel = contextService.resolveAcademicLevel(profile, subject);
        String effectiveTopic = topic.isBlank()
                ? (subject != null ? subject.subjectName() : (skill != null ? skill.skillName() : "Engineering fundamentals"))
                : topic;
        boolean programmingTopic = isProgrammingTopic(
                effectiveTopic,
                subject == null ? null : subject.subjectName(),
                skill == null ? null : skill.skillName()
        );

        List<ResourceContext> dbResources = new ArrayList<>(contextService.findMatchingResources(
                userId, request.subjectId(), request.skillId(), difficulty, requestedType,
                topic.isBlank() ? null : topic, maxItems
        ));
        dbResources.removeIf(resource -> !programmingTopic
                && AiResourceRecommendationRules.isCodingPracticeResource(
                        platformForResourceUrl(resource.url()), resource.type()));

        // Fill the learning section from subject resources without displacing practice resources.
        if (request.subjectId() != null && !topic.isBlank()
                && countLearningContexts(dbResources) < maxItems) {
            Set<Integer> seenIds = new HashSet<>();
            dbResources.forEach(r -> seenIds.add(r.resourceId()));
            List<ResourceContext> subjectFallback = contextService.findMatchingResources(
                    userId, request.subjectId(), request.skillId(), difficulty, requestedType,
                    null, maxItems
            );
            for (ResourceContext candidate : subjectFallback) {
                if (seenIds.add(candidate.resourceId())
                        && (programmingTopic
                        || !AiResourceRecommendationRules.isCodingPracticeResource(
                                platformForResourceUrl(candidate.url()), candidate.type()))) {
                    dbResources.add(candidate);
                    if (countLearningContexts(dbResources) >= maxItems) {
                        break;
                    }
                }
            }
        }
        int practiceTarget = Math.min(PRACTICE_RESOURCE_TARGET, maxItems);
        int currentPracticeCount = countPracticeContexts(dbResources);
        if (currentPracticeCount < practiceTarget) {
            Set<Integer> seenIds = new HashSet<>();
            dbResources.forEach(resource -> seenIds.add(resource.resourceId()));
            List<ResourceContext> practiceCandidates = contextService.findMatchingResources(
                    userId, request.subjectId(), request.skillId(), difficulty,
                    null, topic.isBlank() ? null : topic, maxItems * 3
            );
            for (ResourceContext candidate : practiceCandidates) {
                String platform = platformForResourceUrl(candidate.url());
                if (seenIds.add(candidate.resourceId())
                        && AiResourceRecommendationRules.isPracticeResource(platform, candidate.type())
                        && (programmingTopic
                        || !AiResourceRecommendationRules.isCodingPracticeResource(
                                platform, candidate.type()))) {
                    dbResources.add(candidate);
                    currentPracticeCount++;
                    if (currentPracticeCount >= practiceTarget) {
                        break;
                    }
                }
            }
        }
        String relevanceContext = buildRelevanceContext(topic, subject, skill);
        List<ResourceItem> dbItems = toDbResourceItems(dbResources, relevanceContext);
        dbItems = verifyResourceUrls(dbItems);

        int dbLearningCount = countLearningItems(dbItems);
        int dbPracticeCount = countPracticeItems(dbItems);
        if (dbLearningCount >= maxItems && dbPracticeCount >= practiceTarget
                && !request.shouldRefresh()) {
            usageDAO.record(userId, "AI_RESOURCES", DataSource.DATABASE.name(), null, null, null, 0, "DB_ONLY");
            return new ResourceRecommendResponse(
                    DataSource.DATABASE, false, geminiClient.isReady(), null,
                    dbItems, List.of(), null
            );
        }

        int learningNeeded = Math.max(0, maxItems - dbLearningCount);
        int practiceNeeded = Math.max(0, practiceTarget - dbPracticeCount);
        int needed = request.shouldRefresh()
                ? maxItems
                : Math.min(maxItems, Math.max(1, learningNeeded + practiceNeeded));
        String cacheKey = AiCacheDAO.hashKey(
                "resources-v8|" + (request.subjectId() == null ? 0 : request.subjectId())
                        + "|" + (request.skillId() == null ? 0 : request.skillId())
                        + "|" + normalize(topic)
                        + "|" + normalize(difficulty)
                        + "|" + normalize(requestedType)
                        + "|" + normalize(academicLevel)
                        + "|" + needed
        );
        if (!request.shouldRefresh()) {
            Optional<AiCacheDAO.CachedEntry> cached = cacheDAO.findValid("AI_RESOURCES", cacheKey, SHARED_SCOPE);
            if (cached.isPresent()) {
                List<ResourceItem> cachedAi = tryReadResourceCache(cached.get().responseJson());
                if (cachedAi != null) {
                    cachedAi = verifyResourceUrls(cachedAi);
                    usageDAO.record(userId, "AI_RESOURCES", DataSource.AI_CACHE.name(),
                            cached.get().modelName(), null, null, 0, "CACHE_HIT");
                    return new ResourceRecommendResponse(
                            DataSource.AI_CACHE, true, geminiClient.isReady(), cached.get().modelName(),
                            dbItems, cachedAi, AI_RESOURCE_DISCLAIMER
                    );
                }
            }
        }

        if (!geminiClient.isReady()) {
            usageDAO.record(userId, "AI_RESOURCES", DataSource.DATABASE.name(), null, null, null, 0, "DB_ONLY");
            String disabledNote = dbItems.isEmpty()
                    ? "No matching resources were found in the database and Gemini AI is currently disabled."
                    : "Gemini AI is currently disabled. Showing verified database resources only.";
            return new ResourceRecommendResponse(
                    DataSource.DATABASE, false, false, null,
                    dbItems, List.of(), disabledNote
            );
        }

        String prompt = AiPromptBuilder.resourcesPrompt(
                effectiveTopic,
                subject == null ? null : subject.subjectName(),
                skill == null ? null : skill.skillName(),
                academicLevel,
                difficulty,
                requestedType,
                needed,
                programmingTopic,
                dbResources
        );
        TimedGeminiResponse ai = callGemini(userId, "AI_RESOURCES", prompt, schemas.resourcesSchema(), 0.3);
        List<ResourceItem> suggested = validateAndBuildAiResources(
                ai.response().text(), dbResources, needed, difficulty, requestedType, programmingTopic
        );
        int aiPracticeNeeded = Math.max(0, practiceTarget - dbPracticeCount);
        while (countPracticeItems(dbItems) + countPracticeItems(suggested) < practiceTarget
                && suggested.size() >= needed) {
            int learningIndex = -1;
            for (int i = suggested.size() - 1; i >= 0; i--) {
                ResourceItem item = suggested.get(i);
                if (!AiResourceRecommendationRules.isPracticeResource(item.platform(), item.type())) {
                    learningIndex = i;
                    break;
                }
            }
            if (learningIndex < 0) {
                break;
            }
            suggested.remove(learningIndex);
        }
        suggested = addPlatformFallbacks(
                suggested, dbItems, needed, topic.isBlank() ? effectiveTopic : topic,
                difficulty, requestedType, programmingTopic, aiPracticeNeeded
        );
        if (suggested.isEmpty()) {
            if (dbItems.isEmpty()) {
                usageDAO.record(userId, "AI_RESOURCES", DataSource.GEMINI_AI.name(),
                        ai.response().modelName(), ai.response().promptTokens(),
                        ai.response().outputTokens(), ai.latencyMs(), "NO_RELEVANT_RESOURCES");
                return new ResourceRecommendResponse(
                        DataSource.GEMINI_AI, false, true, ai.response().modelName(),
                        List.of(), List.of(),
                        "No relevant resources passed URL, platform, type, and topic filters."
                );
            }
            return new ResourceRecommendResponse(
                    DataSource.DATABASE, false, true, ai.response().modelName(),
                    dbItems, List.of(),
                    "Gemini did not return any safe, usable resource links. Showing database resources instead."
            );
        }
        suggested = verifyResourceUrls(suggested);
        if (suggested.stream().anyMatch(item -> DataSource.GEMINI_AI.name().equals(item.source()))) {
            cacheDAO.save(
                    "AI_RESOURCES", cacheKey, SHARED_SCOPE,
                    request.subjectId(), request.skillId(), null,
                    DataSource.GEMINI_AI.name(), ai.response().modelName(),
                    writeJson(suggested), sharedTtl()
            );
        }
        DataSource source = dbItems.isEmpty() ? DataSource.GEMINI_AI : DataSource.DATABASE_PLUS_AI;
        return new ResourceRecommendResponse(
                source, false, true, ai.response().modelName(),
                dbItems, suggested, AI_RESOURCE_DISCLAIMER
        );
    }

    private List<ResourceItem> addPlatformFallbacks(
            List<ResourceItem> suggested,
            List<ResourceItem> databaseItems,
            int maximum,
            String topic,
            String difficulty,
            String requestedType,
            boolean programmingTopic,
            int practiceNeeded) {
        List<ResourceItem> combined = new ArrayList<>(suggested);
        List<ResourceItem> candidates = platformFallbackCandidates(
                topic, difficulty, requestedType, programmingTopic);
        Set<String> seenTitles = new HashSet<>();
        Set<String> seenUrls = new HashSet<>();
        for (ResourceItem existing : databaseItems) {
            addResourceIdentity(existing, seenTitles, seenUrls);
        }
        for (ResourceItem existing : combined) {
            addResourceIdentity(existing, seenTitles, seenUrls);
        }

        int remainingPractice = Math.max(0, practiceNeeded - countPracticeItems(combined));
        for (ResourceItem candidate : candidates) {
            if (remainingPractice == 0) {
                break;
            }
            if (!AiResourceRecommendationRules.isPracticeResource(
                    candidate.platform(), candidate.type())) {
                continue;
            }
            int minimumPracticeAfterReplacement = Math.min(
                    practiceNeeded, countPracticeItems(combined) + 1);
            if (combined.size() >= maximum
                    && !makeRoomForMissingCategory(
                            combined, minimumPracticeAfterReplacement)) {
                continue;
            }
            if (addFallbackIfNew(candidate, combined, seenTitles, seenUrls)) {
                remainingPractice--;
            }
        }
        Set<String> representedCategories = new HashSet<>();
        databaseItems.forEach(item ->
                representedCategories.add(resourceCategory(item.type(), item.platform())));
        combined.forEach(item ->
                representedCategories.add(resourceCategory(item.type(), item.platform())));
        for (ResourceItem candidate : candidates) {
            if (!AiResourceRecommendationRules.isPracticeResource(
                    candidate.platform(), candidate.type())
                    && !representedCategories.contains(
                            resourceCategory(candidate.type(), candidate.platform()))) {
                if (combined.size() >= maximum
                        && !makeRoomForMissingCategory(combined, practiceNeeded)) {
                    continue;
                }
                if (!addFallbackIfNew(candidate, combined, seenTitles, seenUrls)) {
                    continue;
                }
                representedCategories.add(resourceCategory(candidate.type(), candidate.platform()));
            }
        }
        for (ResourceItem candidate : candidates) {
            if (combined.size() >= maximum) {
                break;
            }
            if (!AiResourceRecommendationRules.isPracticeResource(
                    candidate.platform(), candidate.type())) {
                addFallbackIfNew(candidate, combined, seenTitles, seenUrls);
            }
        }
        for (ResourceItem candidate : candidates) {
            if (combined.size() >= maximum) {
                break;
            }
            addFallbackIfNew(candidate, combined, seenTitles, seenUrls);
        }
        return combined;
    }

    private static boolean makeRoomForMissingCategory(
            List<ResourceItem> suggested,
            int minimumPracticeCount) {
        for (int index = suggested.size() - 1; index >= 0; index--) {
            ResourceItem existing = suggested.get(index);
            boolean practice = AiResourceRecommendationRules.isPracticeResource(
                    existing.platform(), existing.type());
            if (practice && countPracticeItems(suggested) <= minimumPracticeCount) {
                continue;
            }
            String category = resourceCategory(existing.type(), existing.platform());
            long categoryCount = suggested.stream()
                    .filter(item -> category.equals(
                            resourceCategory(item.type(), item.platform())))
                    .count();
            if (categoryCount > 1) {
                suggested.remove(index);
                return true;
            }
        }
        return false;
    }

    private static void addResourceIdentity(
            ResourceItem item,
            Set<String> seenTitles,
            Set<String> seenUrls) {
        if (item.title() != null) {
            seenTitles.add(normalize(item.title()));
        }
        String safeUrl = sanitizeResourceUrl(item.url());
        if (!safeUrl.isBlank()) {
            seenUrls.add(AiResourceRecommendationRules.canonicalUrl(URI.create(safeUrl)));
        }
    }

    private static boolean addFallbackIfNew(
            ResourceItem candidate,
            List<ResourceItem> resources,
            Set<String> seenTitles,
            Set<String> seenUrls) {
        String title = normalize(candidate.title());
        URI uri = URI.create(candidate.url());
        String url = AiResourceRecommendationRules.canonicalUrl(uri);
        if (seenTitles.contains(title) || seenUrls.contains(url)) {
            return false;
        }
        seenTitles.add(title);
        seenUrls.add(url);
        resources.add(candidate);
        return true;
    }

    private static List<ResourceItem> platformFallbackCandidates(
            String topic,
            String difficulty,
            String requestedType,
            boolean programmingTopic) {
        List<ResourceItem> candidates = new ArrayList<>();
        String safeTopic = topic == null || topic.isBlank() ? "engineering" : topic.trim();
        String language = topicLanguage(safeTopic);
        String searchTerms = (difficulty == null ? "" : difficulty.toLowerCase(Locale.ROOT) + " ")
                + safeTopic;

        if (programmingTopic) {
            String leetCodeTagUrl = leetCodeTagUrl(safeTopic);
            if (leetCodeTagUrl != null) {
                addPlatformFallback(candidates, "LeetCode", "LEETCODE", "CODING_CHALLENGE",
                        leetCodeTagUrl, safeTopic, difficulty, "coding practice");
            }

            String hackerRankPath = hackerRankPracticePath(language, safeTopic);
            if (hackerRankPath != null) {
                addPlatformFallback(candidates, "HackerRank", "HACKERRANK", "CODING_CHALLENGE",
                        "https://www.hackerrank.com" + hackerRankPath,
                        safeTopic, difficulty, "coding exercises");
            }
            addPlatformFallback(candidates, "Codewars", "CODEWARS", "CODING_CHALLENGE",
                    "https://www.codewars.com/kata/search/?q="
                            + encodeQuery(searchTerms + " programming"),
                    safeTopic, difficulty, "coding kata");

            String exercismTrack = exercismTrack(language);
            if (exercismTrack != null) {
                addPlatformFallback(candidates, "Exercism", "EXERCISM", "EXERCISE",
                        "https://exercism.org/tracks/" + exercismTrack,
                        safeTopic, difficulty, "programming exercises");
            }
            String freeCodeCampPath = freeCodeCampPath(language);
            if (freeCodeCampPath != null) {
                addPlatformFallback(candidates, "freeCodeCamp", "FREECODECAMP", "EXERCISE",
                        freeCodeCampPath, safeTopic, difficulty, "coding exercises");
            }
            addPlatformFallback(candidates, "GeeksforGeeks", "GEEKSFORGEEKS", "EXERCISE",
                    "https://www.geeksforgeeks.org/?s="
                            + encodeQuery(searchTerms + " practice problems"),
                    safeTopic, difficulty, "practice problems");

        } else {
            addPlatformFallback(candidates, "Khan Academy", "KHAN_ACADEMY", "EXERCISE",
                    "https://www.khanacademy.org/search?page_search_query="
                            + encodeQuery(searchTerms + " exercises"),
                    safeTopic, difficulty, "subject exercises");
        }

        if (requestedType == null || "VIDEO".equals(requestedType)) {
            addPlatformFallback(candidates, "YouTube", "YOUTUBE", "VIDEO",
                    "https://www.youtube.com/results?search_query="
                            + encodeQuery(searchTerms + " tutorial"),
                    safeTopic, difficulty, "video tutorials");
        }
        if (requestedType == null || "PDF".equals(requestedType)) {
            addPlatformFallback(candidates, "MIT OpenCourseWare", "MIT_OCW", "PDF",
                    "https://ocw.mit.edu/search/?q=" + encodeQuery(searchTerms + " notes"),
                    safeTopic, difficulty, "PDF study notes");
        }
        if (requestedType == null || "BOOK".equals(requestedType)) {
            addPlatformFallback(candidates, "Google Books", "GOOGLE_BOOKS", "BOOK",
                    "https://books.google.com/books?q=" + encodeQuery(searchTerms + " textbook"),
                    safeTopic, difficulty, "books");
        }
        if (requestedType == null || "DOCUMENTATION".equals(requestedType)) {
            String documentationUrl = officialDocumentationUrl(language, searchTerms);
            if (documentationUrl != null) {
                addPlatformFallback(candidates, "Official documentation", "OFFICIAL_DOCUMENTATION",
                        "DOCUMENTATION", documentationUrl, safeTopic, difficulty,
                        "official documentation");
            }
            if (language != null && Set.of("javascript", "html", "css").contains(language)) {
                addPlatformFallback(candidates, "MDN Web Docs", "MDN_WEB_DOCS", "DOCUMENTATION",
                        "https://developer.mozilla.org/en-US/search?q=" + encodeQuery(searchTerms),
                        safeTopic, difficulty, "web documentation");
            }
            if ("sql".equals(language)) {
                addPlatformFallback(candidates, "W3Schools", "W3SCHOOLS", "DOCUMENTATION",
                        "https://www.w3schools.com/sql/",
                        safeTopic, difficulty, "SQL documentation");
            }
        }
        if (requestedType == null || "COURSE".equals(requestedType)) {
            String freeCodeCampPath = freeCodeCampPath(language);
            if (freeCodeCampPath != null) {
                addPlatformFallback(candidates, "freeCodeCamp", "FREECODECAMP", "COURSE",
                        freeCodeCampPath, safeTopic, difficulty, "curriculum");
            }
            addPlatformFallback(candidates, "Coursera", "COURSERA", "COURSE",
                    "https://www.coursera.org/search?query="
                            + encodeQuery(searchTerms + " course"),
                    safeTopic, difficulty, "online courses");
            addPlatformFallback(candidates, "edX", "EDX", "COURSE",
                    "https://www.edx.org/search?q=" + encodeQuery(searchTerms + " course"),
                    safeTopic, difficulty, "online courses");
            addPlatformFallback(candidates, "Udemy", "UDEMY", "COURSE",
                    "https://www.udemy.com/courses/search/?q="
                            + encodeQuery(searchTerms + " course"),
                    safeTopic, difficulty, "online courses");
        }
        if (requestedType == null || "TUTORIAL".equals(requestedType)) {
            String w3SchoolsPath = w3SchoolsPath(language);
            if (w3SchoolsPath != null) {
                addPlatformFallback(candidates, "W3Schools", "W3SCHOOLS", "TUTORIAL",
                        w3SchoolsPath, safeTopic, difficulty, "tutorial");
            }
            if (programmingTopic) {
                addPlatformFallback(candidates, "GeeksforGeeks", "GEEKSFORGEEKS", "TUTORIAL",
                        "https://www.geeksforgeeks.org/?s="
                                + encodeQuery(searchTerms + " tutorial"),
                        safeTopic, difficulty, "tutorials");
            }
        }
        if (requestedType == null || "REPOSITORY".equals(requestedType)) {
            addPlatformFallback(candidates, "GitHub", "GITHUB", "REPOSITORY",
                    "https://github.com/search?q=" + encodeQuery(searchTerms)
                            + "&type=repositories",
                    safeTopic, difficulty, "learning repositories");
        }
        return candidates;
    }

    private static void addPlatformFallback(
            List<ResourceItem> candidates,
            String platformLabel,
            String platform,
            String type,
            String url,
            String topic,
            String difficulty,
            String resourceKind) {
        boolean practice = AiResourceRecommendationRules.isPracticeResource(platform, type);
        if (!practice && !AiResourceRecommendationRules.platformSupportsType(platform, type)) {
            return;
        }
        URI uri = validateAiResourceUrl(sanitizeResourceUrl(url));
        if (uri == null
                || !platform.equals(platformForResource(uri, type))
                || !AiResourceRecommendationRules.platformSupportsType(platform, type)
                || AiResourceRecommendationRules.isGenericHomepage(uri, platform)) {
            return;
        }
        String title = topic + " " + resourceKind + " on " + platformLabel;
        String description = "Opens the official " + platformLabel
                + " page as a starting point for " + topic + " " + resourceKind
                + ". This is a platform fallback, not a specific independently verified item.";
        String relevance = "The platform is suitable for finding " + topic + " "
                + resourceKind + "; a particular resource has not been verified.";
        candidates.add(new ResourceItem(
                null,
                title,
                type,
                resourceCategory(type, platform),
                platform,
                uri.toASCIIString(),
                description,
                difficulty,
                null,
                true,
                false,
                false,
                relevance,
                false,
                false,
                "NOT_STARTED",
                "PLATFORM_FALLBACK"
        ));
    }

    private static String encodeQuery(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String topicLanguage(String topic) {
        String normalized = topic.toLowerCase(Locale.ROOT);
        if (normalized.contains("javascript") || normalized.matches(".*\\bjs\\b.*")) {
            return "javascript";
        }
        if (normalized.contains("python")) {
            return "python";
        }
        if (normalized.contains("java")) {
            return "java";
        }
        if (normalized.contains("sql")) {
            return "sql";
        }
        if (normalized.contains("c++") || normalized.contains("cpp")) {
            return "cpp";
        }
        if (normalized.equals("c") || normalized.contains("c programming")
                || normalized.contains("c language")) {
            return "c";
        }
        if (normalized.contains("html")) {
            return "html";
        }
        if (normalized.contains("css")) {
            return "css";
        }
        return null;
    }

    private static String hackerRankPracticePath(String language, String topic) {
        if (language != null) {
            return switch (language) {
                case "java", "python", "sql", "cpp", "c", "javascript" -> "/domains/" + language;
                default -> null;
            };
        }
        String normalized = topic.toLowerCase(Locale.ROOT);
        return normalized.contains("data structure") || normalized.contains("algorithm")
                ? "/domains/data-structures"
                : null;
    }

    private static String leetCodeTagUrl(String topic) {
        String normalized = topic.toLowerCase(Locale.ROOT);
        if (normalized.contains("array")) {
            return "https://leetcode.com/tag/array/";
        }
        if (normalized.contains("linked list")) {
            return "https://leetcode.com/tag/linked-list/";
        }
        if (normalized.contains("dynamic programming")) {
            return "https://leetcode.com/tag/dynamic-programming/";
        }
        if (normalized.contains("tree")) {
            return "https://leetcode.com/tag/tree/";
        }
        if (normalized.contains("graph")) {
            return "https://leetcode.com/tag/graph/";
        }
        if (normalized.contains("string")) {
            return "https://leetcode.com/tag/string/";
        }
        if (normalized.contains("sql")) {
            return "https://leetcode.com/tag/database/";
        }
        return null;
    }

    private static String exercismTrack(String language) {
        if (language == null) {
            return null;
        }
        return switch (language) {
            case "java", "python", "javascript", "sql", "cpp", "c" -> language;
            default -> null;
        };
    }

    private static String freeCodeCampPath(String language) {
        if ("javascript".equals(language)) {
            return "https://www.freecodecamp.org/learn/javascript-algorithms-and-data-structures/";
        }
        if ("python".equals(language)) {
            return "https://www.freecodecamp.org/learn/scientific-computing-with-python/";
        }
        return null;
    }

    private static String w3SchoolsPath(String language) {
        if (language == null) {
            return null;
        }
        return switch (language) {
            case "java", "python", "sql" -> "https://www.w3schools.com/" + language + "/";
            case "javascript" -> "https://www.w3schools.com/js/";
            case "cpp" -> "https://www.w3schools.com/cpp/";
            case "html" -> "https://www.w3schools.com/html/";
            case "css" -> "https://www.w3schools.com/css/";
            default -> null;
        };
    }

    private static String officialDocumentationUrl(String language, String searchTerms) {
        if (language == null) {
            return null;
        }
        return switch (language) {
            case "java" -> "https://docs.oracle.com/en/java/";
            case "python" -> "https://docs.python.org/3/search.html?q=" + encodeQuery(searchTerms);
            default -> null;
        };
    }

    private List<ResourceItem> validateAndBuildAiResources(
            String rawJson,
            List<ResourceContext> dbResources,
            int maxNeeded,
            String requestedDifficulty,
            String requestedType,
            boolean programmingTopic) {
        JsonNode root = parseNode(rawJson);
        JsonNode array = root.path("resources");
        if (!root.isObject() || !array.isArray()) {
            throw new AiInvalidResponseException("Gemini AI returned invalid learning resources structure.");
        }

        Set<String> seenTitles = new HashSet<>();
        Set<String> seenUrls = new HashSet<>();
        for (ResourceContext db : dbResources) {
            if (db.title() != null) {
                seenTitles.add(normalize(db.title()));
            }
            String dbUrl = sanitizeResourceUrl(db.url());
            if (!dbUrl.isBlank()) {
                seenUrls.add(AiResourceRecommendationRules.canonicalUrl(URI.create(dbUrl)));
            }
        }

        List<ResourceItem> suggested = new ArrayList<>();
        for (JsonNode item : array) {
            if (!item.isObject()) {
                continue;
            }
            String title = item.path("title").asText("").trim();
            String description = item.path("description").asText("").trim();
            if (title.isBlank() || description.isBlank()) {
                continue;
            }
            String url = sanitizeResourceUrl(item.path("url").asText(""));
            String type = normalizeAiResourceType(item.path("type").asText("WEBSITE"));
            URI validatedUri = validateAiResourceUrl(url);
            if (validatedUri == null) {
                continue;
            }
            url = validatedUri.toASCIIString();
            if (isPdfResourceUrl(validatedUri)) {
                type = "PDF";
            }
            String platform = platformForResource(validatedUri, type);
            boolean practiceResource = AiResourceRecommendationRules.isPracticeResource(platform, type);
            if (!AiResourceRecommendationRules.platformSupportsType(platform, type)
                    || AiResourceRecommendationRules.isGenericHomepage(validatedUri, platform)) {
                continue;
            }
            if (!programmingTopic
                    && AiResourceRecommendationRules.isCodingPracticeResource(platform, type)) {
                continue;
            }
            if (!practiceResource && requestedType != null && !requestedType.equals(type)) {
                continue;
            }
            if ("PDF".equals(type) && !isReliablePdfResourceUrl(validatedUri, platform)) {
                continue;
            }
            String diff = normalizeAiDifficulty(item.path("difficulty").asText("INTERMEDIATE"));
            if (requestedDifficulty != null && !requestedDifficulty.equals(diff)) {
                continue;
            }
            String relevance = item.path("relevance").asText("").trim();
            if (relevance.isBlank()) {
                continue;
            }
            String normalizedTitle = normalize(title);
            String normalizedUrl = AiResourceRecommendationRules.canonicalUrl(validatedUri);
            if (seenTitles.contains(normalizedTitle) || seenUrls.contains(normalizedUrl)) {
                continue;
            }
            seenTitles.add(normalizedTitle);
            seenUrls.add(normalizedUrl);
            int estimatedMinutes = Math.max(
                    5, Math.min(600, item.path("estimatedMinutes").asInt(30)));

            suggested.add(new ResourceItem(
                    null,
                    title,
                    type,
                    resourceCategory(type, platform),
                    platform,
                    url,
                    description,
                    diff,
                    estimatedMinutes,
                    true,
                    false,
                    false,
                    relevance,
                    false,
                    false,
                    "NOT_STARTED",
                    DataSource.GEMINI_AI.name()
            ));
            if (suggested.size() >= maxNeeded) {
                break;
            }
        }
        return suggested;
    }

    static String sanitizeResourceUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return "";
        }
        String trimmed = rawUrl.trim();
        if (trimmed.length() > 500 || trimmed.chars().anyMatch(Character::isWhitespace)) {
            return "";
        }
        try {
            URI uri = new URI(trimmed);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null || host.isBlank()) {
                return "";
            }
            String lowerScheme = scheme.toLowerCase(Locale.ROOT);
            if (!"http".equals(lowerScheme) && !"https".equals(lowerScheme)) {
                return "";
            }
            String lowerHost = host.toLowerCase(Locale.ROOT);
            if (PLACEHOLDER_HOSTS.contains(lowerHost)
                    || lowerHost.endsWith(".local")
                    || lowerHost.endsWith(".invalid")
                    || !lowerHost.contains(".")) {
                return "";
            }
            return uri.toASCIIString();
        } catch (URISyntaxException ignored) {
            return "";
        }
    }

    private static String normalizeResourceTypeFilter(String type) {
        if (type == null || type.isBlank()) {
            return null;
        }
        String upper = type.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_RESOURCE_TYPES.contains(upper)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported resource type: " + type + "."
            );
        }
        return upper;
    }

    private static String normalizeAiResourceType(String type) {
        if (type == null || type.isBlank()) {
            return "WEBSITE";
        }
        String upper = type.trim().toUpperCase(Locale.ROOT);
        if ("PDF_NOTES".equals(upper)) {
            return "PDF";
        }
        if ("OFFICIAL_DOCUMENTATION".equals(upper)) {
            return "DOCUMENTATION";
        }
        if ("ONLINE_COURSE".equals(upper)) {
            return "COURSE";
        }
        if ("VIDEO_TUTORIAL".equals(upper)) {
            return "VIDEO";
        }
        return ALLOWED_RESOURCE_TYPES.contains(upper) ? upper : "WEBSITE";
    }

    private static URI validateAiResourceUrl(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        try {
            URI uri = new URI(url);
            return isSafeHttpsResourceUrl(uri)
                    ? uri
                    : null;
        } catch (URISyntaxException exception) {
            return null;
        }
    }

    private static boolean isSafeHttpsResourceUrl(URI uri) {
        String host = uri.getHost();
        if (!"https".equalsIgnoreCase(uri.getScheme())
                || host == null
                || host.isBlank()
                || uri.getRawUserInfo() != null
                || (uri.getPort() != -1 && uri.getPort() != 443)) {
            return false;
        }
        String lowerHost = host.toLowerCase(Locale.ROOT);
        return !PLACEHOLDER_HOSTS.contains(lowerHost)
                && !lowerHost.endsWith(".example")
                && !lowerHost.endsWith(".example.com")
                && !lowerHost.endsWith(".example.org")
                && !lowerHost.endsWith(".example.net")
                && !lowerHost.endsWith(".test")
                && !lowerHost.endsWith(".local")
                && !lowerHost.endsWith(".invalid")
                && !lowerHost.endsWith(".localhost")
                && !lowerHost.matches("[0-9.]+")
                && lowerHost.contains(".");
    }

    private List<ResourceItem> verifyResourceUrls(List<ResourceItem> resources) {
        List<Boolean> reachabilityChecks = new ArrayList<>(resources.size());
        List<CompletableFuture<Boolean>> checks = resources.stream()
                .map(item -> {
                    if (!item.urlValidated() || item.url() == null || item.url().isBlank()) {
                        reachabilityChecks.add(false);
                        return CompletableFuture.completedFuture(false);
                    }
                    try {
                        URI uri = URI.create(item.url());
                        boolean supported = resourceUrlVerifier.supports(uri);
                        reachabilityChecks.add(supported);
                        if (!supported) {
                            return CompletableFuture.completedFuture(false);
                        }
                        return resourceUrlVerifier.verify(uri)
                                .exceptionally(exception -> false);
                    } catch (IllegalArgumentException exception) {
                        reachabilityChecks.add(false);
                        return CompletableFuture.completedFuture(false);
                    }
                })
                .toList();
        try {
            CompletableFuture.allOf(checks.toArray(CompletableFuture[]::new))
                    .get(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.FINE, "Learning resource URL checks were interrupted.");
        } catch (ExecutionException | TimeoutException exception) {
            LOGGER.log(Level.FINE, "One or more learning resource URL checks did not finish in time.");
        }

        List<ResourceItem> verified = new ArrayList<>(resources.size());
        for (int i = 0; i < resources.size(); i++) {
            ResourceItem item = resources.get(i);
            CompletableFuture<Boolean> check = checks.get(i);
            boolean urlVerified = check.isDone()
                    && !check.isCompletedExceptionally()
                    && Boolean.TRUE.equals(check.getNow(false));
            verified.add(new ResourceItem(
                    item.resourceId(),
                    item.title(),
                    item.type(),
                    item.category(),
                    item.platform(),
                    item.url(),
                    item.description(),
                    item.difficulty(),
                    item.estimatedMinutes(),
                    item.urlValidated(),
                    reachabilityChecks.get(i),
                    urlVerified,
                    item.relevance(),
                    item.isVerified(),
                    item.bookmarked(),
                    item.completionStatus(),
                    item.source()
            ));
        }
        return verified;
    }

    private static boolean isPlatformHost(String host, String... domains) {
        for (String domain : domains) {
            if (host.equals(domain) || host.endsWith("." + domain)) {
                return true;
            }
        }
        return false;
    }

    private static String platformForResource(URI uri, String type) {
        if (uri == null) {
            return "UNLINKED";
        }
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        if (isPlatformHost(host, "youtube.com", "youtu.be")) {
            return "YOUTUBE";
        }
        if (isPlatformHost(host, "leetcode.com")) {
            return "LEETCODE";
        }
        if (isPlatformHost(host, "hackerrank.com")) {
            return "HACKERRANK";
        }
        if (isPlatformHost(host, "geeksforgeeks.org")) {
            return "GEEKSFORGEEKS";
        }
        if (isPlatformHost(host, "coursera.org")) {
            return "COURSERA";
        }
        if (isPlatformHost(host, "udemy.com")) {
            return "UDEMY";
        }
        if (isPlatformHost(host, "freecodecamp.org")) {
            return "FREECODECAMP";
        }
        if (isPlatformHost(host, "w3schools.com")) {
            return "W3SCHOOLS";
        }
        if (isPlatformHost(host, "developer.mozilla.org")) {
            return "MDN_WEB_DOCS";
        }
        if (isPlatformHost(host, "edx.org")) {
            return "EDX";
        }
        if (isPlatformHost(host, "books.google.com")) {
            return "GOOGLE_BOOKS";
        }
        if (isPlatformHost(host, "dev.java", "docs.oracle.com", "docs.python.org",
                "docs.spring.io", "learn.microsoft.com", "docs.microsoft.com",
                "git-scm.com", "sqlbolt.com")) {
            return "OFFICIAL_DOCUMENTATION";
        }
        if (isPlatformHost(host, "codewars.com")) {
            return "CODEWARS";
        }
        if (isPlatformHost(host, "exercism.org")) {
            return "EXERCISM";
        }
        if (isPlatformHost(host, "codingbat.com")) {
            return "CODINGBAT";
        }
        if (isPlatformHost(host, "khanacademy.org")) {
            return "KHAN_ACADEMY";
        }
        if (isPlatformHost(host, "phet.colorado.edu")) {
            return "PHET";
        }
        if (isPlatformHost(host, "brilliant.org")) {
            return "BRILLIANT";
        }
        if (isPlatformHost(host, "github.com")) {
            return "GITHUB";
        }
        if (isPlatformHost(host, "ocw.mit.edu")) {
            return "MIT_OCW";
        }
        if (isPlatformHost(host, "nptel.ac.in")) {
            return "NPTEL";
        }
        if ("PDF".equals(type)) {
            return "PDF_NOTES";
        }
        return "DOCUMENTATION".equals(type) ? "OFFICIAL_DOCUMENTATION" : "OTHER";
    }

    private static String platformForResourceUrl(String url) {
        String sanitized = sanitizeResourceUrl(url);
        if (sanitized.isBlank()) {
            return "UNLINKED";
        }
        try {
            return platformForResource(new URI(sanitized), "");
        } catch (URISyntaxException exception) {
            return "UNLINKED";
        }
    }

    private static boolean isProgrammingTopic(String topic, String subjectName, String skillName) {
        String normalizedTopic = topic == null ? "" : topic.trim().toLowerCase(Locale.ROOT);
        if ("c".equals(normalizedTopic) || "go".equals(normalizedTopic)) {
            return true;
        }
        String normalized = String.join(" ", topic, subjectName == null ? "" : subjectName,
                        skillName == null ? "" : skillName)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9+#]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
        String padded = " " + normalized + " ";
        return PROGRAMMING_TOPIC_TERMS.stream()
                .anyMatch(term -> padded.contains(" " + term + " "));
    }

    private static int countLearningContexts(List<ResourceContext> resources) {
        return (int) resources.stream()
                .filter(resource -> !AiResourceRecommendationRules.isPracticeResource(
                        platformForResourceUrl(resource.url()), resource.type()))
                .count();
    }

    private static int countPracticeContexts(List<ResourceContext> resources) {
        return (int) resources.stream()
                .filter(resource -> AiResourceRecommendationRules.isPracticeResource(
                        platformForResourceUrl(resource.url()), resource.type()))
                .count();
    }

    private static int countLearningItems(List<ResourceItem> resources) {
        return (int) resources.stream()
                .filter(resource -> !AiResourceRecommendationRules.isPracticeResource(
                        resource.platform(), resource.type()))
                .count();
    }

    private static int countPracticeItems(List<ResourceItem> resources) {
        return (int) resources.stream()
                .filter(resource -> AiResourceRecommendationRules.isPracticeResource(
                        resource.platform(), resource.type()))
                .count();
    }

    private static String normalizeAiDifficulty(String difficulty) {
        if (difficulty == null || difficulty.isBlank()) {
            return "INTERMEDIATE";
        }
        String upper = difficulty.trim().toUpperCase(Locale.ROOT);
        return ALLOWED_DIFFICULTIES.contains(upper) ? upper : "INTERMEDIATE";
    }

    private static String buildRelevanceContext(
            String topic,
            SubjectContext subject,
            SkillContext skill) {
        if (topic != null && !topic.isBlank()) {
            return topic;
        }
        if (subject != null) {
            return subject.subjectName();
        }
        if (skill != null) {
            return skill.skillName();
        }
        return "engineering study";
    }

    private List<ResourceItem> tryReadResourceCache(String json) {
        try {
            List<ResourceItem> items = objectMapper.readValue(json, new TypeReference<>() {});
            if (items == null || items.isEmpty()) {
                return null;
            }
            return items;
        } catch (IOException ignored) {
            return null;
        }
    }

    public QuizGenerateResponse generateQuiz(long userId, QuizGenerateRequest request) {
        SubjectContext subject = request.subjectId() == null
                ? null
                : contextService.findSubject(request.subjectId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Subject not found."));
        SkillContext skill = request.skillId() == null
                ? null
                : contextService.findSkill(request.skillId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Skill not found."));
        String customSubjectName = normalizeCustomSubjectName(request.subjectName());
        String topic = resolveTopic(request.topic(), subject, skill, customSubjectName);
        String difficulty = normalizeQuizDifficulty(request.difficulty());
        int count = request.questionCount() == null ? 5 : request.questionCount();
        StudentProfileContext profile = contextService.findStudentProfile(userId).orElse(null);
        String academicLevel = contextService.resolveAcademicLevel(profile, subject);

        String cacheKey = AiCacheDAO.hashKey(
                "quiz|" + (request.subjectId() == null ? 0 : request.subjectId())
                        + "|" + normalize(customSubjectName)
                        + "|" + (request.skillId() == null ? 0 : request.skillId())
                        + "|" + normalize(topic)
                        + "|" + difficulty
                        + "|" + count
                        + "|" + normalize(academicLevel));
        List<StoredQuizQuestion> questions = null;
        String modelName = null;
        boolean cachedHit = false;
        DataSource source = null;

        Optional<AiCacheDAO.CachedEntry> cached = request.shouldRefresh()
                ? Optional.empty()
                : cacheDAO.findValid("QUIZ", cacheKey, SHARED_SCOPE);

        if (cached.isPresent()) {
            List<StoredQuizQuestion> cachedQuestions = tryReadQuizCache(
                    cached.get().responseJson(), difficulty, count);
            if (cachedQuestions != null) {
                questions = cachedQuestions;
                modelName = cached.get().modelName();
                cachedHit = true;
                source = DataSource.AI_CACHE;
                usageDAO.record(userId, "QUIZ", source.name(), modelName, null, null, 0, "CACHE_HIT");
            }
        }

        if (questions == null) {
            if (!geminiClient.isReady()) {
                throw new AiUnavailableException(
                        "Gemini AI is currently disabled; quizzes cannot be generated right now.");
            }
            List<ResourceContext> resources = contextService.findMatchingResources(
                    userId, request.subjectId(), request.skillId(), null, null, topic, 5
            );
            String prompt = AiPromptBuilder.quizPrompt(
                    topic,
                    subject == null ? customSubjectName : subject.subjectName(),
                    skill == null ? null : skill.skillName(),
                    academicLevel,
                    difficulty,
                    count,
                    resources
            );
            TimedGeminiResponse ai = callGemini(userId, "QUIZ", prompt, schemas.quizSchema(), 0.4);
            questions = parseQuizQuestions(ai.response().text(), difficulty, count);
            modelName = ai.response().modelName();
            source = resources.isEmpty() ? DataSource.GEMINI_AI : DataSource.DATABASE_PLUS_AI;
            cacheDAO.save(
                    "QUIZ", cacheKey, SHARED_SCOPE,
                    request.subjectId(), request.skillId(), null,
                    source.name(), modelName, writeJson(questions), sharedTtl()
            );
        }

        long quizId = quizDAO.create(
                userId,
                request.subjectId(),
                request.skillId(),
                topic,
                difficulty,
                questions.size(),
                writeJson(questions),
                modelName
        );
        List<PublicQuizQuestion> publicQuestions = questions.stream()
                .map(q -> new PublicQuizQuestion(
                        q.index(), q.question(), q.options(), q.difficulty(), q.questionCategory()))
                .toList();
        return new QuizGenerateResponse(
                quizId, source, cachedHit, modelName,
                topic, difficulty, academicLevel, questions.size(), "GENERATED", publicQuestions
        );
    }

    public QuizSubmitResponse submitQuiz(long userId, long quizId, QuizSubmitRequest request) {
        AiQuizDAO.QuizRecord quiz = quizDAO.findByIdAndUser(quizId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz not found."));
        if ("SUBMITTED".equalsIgnoreCase(quiz.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This quiz has already been submitted.");
        }
        List<StoredQuizQuestion> questions = readJsonList(quiz.questionsJson(), new TypeReference<>() {});
        List<Integer> selected = request.selectedIndices();
        if (selected.size() != questions.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Expected " + questions.size() + " answers, but received " + selected.size() + "."
            );
        }

        int score = 0;
        List<QuizQuestionResult> results = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            StoredQuizQuestion q = questions.get(i);
            Integer rawChoice = selected.get(i);
            if (rawChoice == null || rawChoice < -1 || rawChoice >= q.options().size()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Answer index at position " + i + " must be between 0 and " + (q.options().size() - 1) + "."
                );
            }
            int choice = rawChoice;
            boolean correct = choice == q.correctIndex();
            if (correct) {
                score++;
            }
            String feedback = buildQuestionFeedback(q, choice, correct);
            results.add(new QuizQuestionResult(
                    q.index(), q.question(), q.options(), choice, q.correctIndex(),
                    correct, q.explanation(), feedback, q.questionCategory()
            ));
        }
        if (!quizDAO.submitAttempt(quizId, userId, writeJson(selected), score)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This quiz could not be submitted.");
        }
        if (activityHistoryService.recordQuizCompletion(userId, quizId)) {
            skillTrackingService.trackDirectSkill(userId, quiz.skillId());
            skillTrackingService.trackSubjectSkills(userId, quiz.subjectId());
        }
        double percentage = questions.isEmpty() ? 0.0 : Math.round(((score * 100.0) / questions.size()) * 10.0) / 10.0;
        return new QuizSubmitResponse(
                quizId, score, questions.size(),
                percentage, buildOverallFeedback(score, questions.size(), percentage),
                "SUBMITTED", Instant.now(), results
        );
    }

    public List<QuizSummaryResponse> listQuizzes(long userId) {
        return quizDAO.findAllByUser(userId, 50).stream()
                .map(q -> new QuizSummaryResponse(
                        q.attemptId(), q.subjectId(), q.skillId(), q.topic(),
                        q.difficulty(), q.questionCount(), q.score(), q.maxScore(),
                        q.status(), q.createdAt(), q.submittedAt()
                ))
                .toList();
    }

    public Object getQuiz(long userId, long quizId) {
        AiQuizDAO.QuizRecord quiz = quizDAO.findByIdAndUser(quizId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz not found."));
        List<StoredQuizQuestion> questions = readJsonList(quiz.questionsJson(), new TypeReference<>() {});
        if ("SUBMITTED".equalsIgnoreCase(quiz.status()) && quiz.answersJson() != null) {
            List<Integer> selected = readJsonList(quiz.answersJson(), new TypeReference<>() {});
            List<QuizQuestionResult> results = new ArrayList<>();
            for (int i = 0; i < questions.size(); i++) {
                StoredQuizQuestion q = questions.get(i);
                int choice = i < selected.size() && selected.get(i) != null ? selected.get(i) : -1;
                boolean correct = choice == q.correctIndex();
                results.add(new QuizQuestionResult(
                        q.index(), q.question(), q.options(), choice, q.correctIndex(),
                        correct, q.explanation(), buildQuestionFeedback(q, choice, correct),
                        q.questionCategory()
                ));
            }
            int score = quiz.score() == null ? 0 : quiz.score();
            double pct = questions.isEmpty() ? 0.0 : Math.round(((score * 100.0) / questions.size()) * 10.0) / 10.0;
            return new QuizSubmitResponse(
                    quiz.attemptId(), score, quiz.maxScore(),
                    pct, buildOverallFeedback(score, quiz.maxScore(), pct),
                    quiz.status(), quiz.submittedAt(), results
            );
        }
        List<PublicQuizQuestion> publicQuestions = questions.stream()
                .map(q -> new PublicQuizQuestion(
                        q.index(), q.question(), q.options(), q.difficulty(), q.questionCategory()))
                .toList();
        return new QuizGenerateResponse(
                quiz.attemptId(), DataSource.DATABASE, true, quiz.modelName(),
                quiz.topic(), quiz.difficulty(), null, quiz.questionCount(), quiz.status(), publicQuestions
        );
    }

    public PracticeQuestionsResponse generatePracticeQuestions(
            long userId,
            PracticeQuestionsRequest request) {
        SubjectContext subject = request.subjectId() == null
                ? null
                : contextService.findSubject(request.subjectId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Subject not found."));
        SkillContext skill = request.skillId() == null
                ? null
                : contextService.findSkill(request.skillId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Skill not found."));
        String customSubjectName = normalizeCustomSubjectName(request.subjectName());
        String topic = resolveTopic(request.topic(), subject, skill, customSubjectName);
        String difficulty = normalizeQuizDifficulty(request.difficulty());
        String questionType = (request.questionType() == null
                ? PracticeQuestionType.CONCEPTUAL
                : request.questionType()).name();
        int count = request.count() == null ? 5 : request.count();
        StudentProfileContext profile = contextService.findStudentProfile(userId).orElse(null);
        String academicLevel = contextService.resolveAcademicLevel(profile, subject);

        String cacheKey = AiCacheDAO.hashKey(
                "practice|" + (request.subjectId() == null ? 0 : request.subjectId())
                        + "|" + normalize(customSubjectName)
                        + "|" + (request.skillId() == null ? 0 : request.skillId())
                        + "|" + normalize(topic)
                        + "|" + difficulty
                        + "|" + questionType
                        + "|" + count
                        + "|" + normalize(academicLevel));
        if (!request.shouldRefresh()) {
            Optional<AiCacheDAO.CachedEntry> cached = cacheDAO.findValid("PRACTICE_QUESTIONS", cacheKey, SHARED_SCOPE);
            if (cached.isPresent()) {
                List<PracticeQuestionItem> items = tryReadPracticeCache(
                        cached.get().responseJson(), questionType, difficulty, count);
                if (items != null) {
                    usageDAO.record(userId, "PRACTICE_QUESTIONS", DataSource.AI_CACHE.name(),
                            cached.get().modelName(), null, null, 0, "CACHE_HIT");
                    return new PracticeQuestionsResponse(
                            DataSource.AI_CACHE, true, geminiClient.isReady(),
                            cached.get().modelName(), topic, academicLevel, items
                    );
                }
            }
        }

        if (!geminiClient.isReady()) {
            List<ResourceContext> resources = contextService.findMatchingResources(
                    userId, request.subjectId(), request.skillId(), null, null, topic, 3
            );
            List<PracticeQuestionItem> dbFallback = buildDbPracticeFallback(
                    topic, difficulty, questionType, subject, skill, resources
            );
            if (!dbFallback.isEmpty()) {
                usageDAO.record(userId, "PRACTICE_QUESTIONS", DataSource.DATABASE.name(),
                        null, null, null, 0, "DB_ONLY");
                return new PracticeQuestionsResponse(
                        DataSource.DATABASE, false, false, null, topic, academicLevel, dbFallback
                );
            }
            throw new AiUnavailableException(
                    "Gemini AI is currently disabled; practice questions cannot be generated right now.");
        }

        String prompt = AiPromptBuilder.practiceQuestionsPrompt(
                topic,
                subject == null ? customSubjectName : subject.subjectName(),
                skill == null ? null : skill.skillName(),
                academicLevel,
                difficulty,
                questionType,
                count
        );
        TimedGeminiResponse ai = callGemini(userId, "PRACTICE_QUESTIONS", prompt, schemas.practiceQuestionsSchema(), 0.4);
        List<PracticeQuestionItem> items = validateAndBuildPracticeQuestions(
                ai.response().text(), questionType, difficulty, count
        );
        cacheDAO.save(
                "PRACTICE_QUESTIONS", cacheKey, SHARED_SCOPE,
                request.subjectId(), request.skillId(), null,
                DataSource.GEMINI_AI.name(), ai.response().modelName(),
                writeJson(items), sharedTtl()
        );
        return new PracticeQuestionsResponse(
                DataSource.GEMINI_AI, false, true, ai.response().modelName(), topic, academicLevel, items
        );
    }

    private List<StoredQuizQuestion> parseQuizQuestions(
            String json,
            String requestedDifficulty,
            int requestedCount) {
        JsonNode root = parseNode(json);
        JsonNode array = root.path("questions");
        if (!root.isObject() || !array.isArray() || array.size() != requestedCount) {
            throw new AiInvalidResponseException(
                    "Gemini AI returned an incomplete quiz (question count did not match the request).");
        }
        List<StoredQuizQuestion> result = new ArrayList<>();
        Set<String> seenQuestions = new HashSet<>();
        int index = 0;
        for (JsonNode q : array) {
            if (!q.isObject()) {
                throw new AiInvalidResponseException("Gemini AI returned a malformed quiz question.");
            }
            String questionText = q.path("question").asText("").trim();
            List<String> options = readNonBlankStrings(q.path("options"));
            String explanation = q.path("explanation").asText("").trim();
            JsonNode correctNode = q.path("correctIndex");
            if (questionText.isBlank()
                    || options.size() != 4
                    || options.stream().map(option -> normalize(option)).distinct().count() != 4
                    || !correctNode.isInt()
                    || explanation.isBlank()) {
                throw new AiInvalidResponseException(
                        "Gemini AI returned a malformed MCQ (must have question, 4 distinct options, valid correctIndex, and explanation)."
                );
            }
            int correctIndex = correctNode.asInt();
            if (correctIndex < 0 || correctIndex >= 4) {
                throw new AiInvalidResponseException(
                        "Gemini AI returned an out-of-range MCQ correctIndex."
                );
            }
            if (!seenQuestions.add(normalize(questionText))) {
                throw new AiInvalidResponseException("Gemini AI returned a duplicate quiz question.");
            }
            String rawCategory = q.path("questionCategory").asText("").trim().toUpperCase(Locale.ROOT);
            if (!ALLOWED_QUESTION_CATEGORIES.contains(rawCategory)) {
                throw new AiInvalidResponseException("Gemini AI returned an invalid quiz question category.");
            }
            String rawDifficulty = q.path("difficulty").asText("").trim().toUpperCase(Locale.ROOT);
            if (!ALLOWED_DIFFICULTIES.contains(rawDifficulty)
                    || !requestedDifficulty.equals(rawDifficulty)) {
                throw new AiInvalidResponseException(
                        "Gemini AI returned a quiz question with the wrong difficulty.");
            }
            result.add(new StoredQuizQuestion(
                    index++,
                    questionText,
                    options,
                    correctIndex,
                    explanation,
                    rawDifficulty,
                    rawCategory
            ));
        }
        if (result.isEmpty()) {
            throw new AiInvalidResponseException("Gemini AI returned invalid quiz options.");
        }
        return result;
    }

    private List<PracticeQuestionItem> validateAndBuildPracticeQuestions(
            String json,
            String requestedType,
            String requestedDifficulty,
            int requestedCount) {
        JsonNode root = parseNode(json);
        JsonNode array = root.path("questions");
        if (!root.isObject() || !array.isArray() || array.size() != requestedCount) {
            throw new AiInvalidResponseException(
                    "Gemini AI returned an incomplete practice set (question count did not match the request).");
        }
        List<PracticeQuestionItem> items = new ArrayList<>();
        Set<String> seenQuestions = new HashSet<>();
        for (JsonNode q : array) {
            if (!q.isObject()) {
                throw new AiInvalidResponseException("Gemini AI returned a malformed practice question.");
            }
            String questionText = q.path("question").asText("").trim();
            String modelAnswer = q.path("modelAnswer").asText("").trim();
            List<String> hints = readNonBlankStrings(q.path("hints"));
            List<String> keyPoints = readNonBlankStrings(q.path("keyPoints"));
            String questionType = q.path("questionType").asText("").trim().toUpperCase(Locale.ROOT);
            String difficulty = q.path("difficulty").asText("").trim().toUpperCase(Locale.ROOT);
            JsonNode estimatedMinutes = q.path("estimatedMinutes");
            if (questionText.isBlank() || modelAnswer.isBlank()
                    || hints.isEmpty() || keyPoints.isEmpty()
                    || !seenQuestions.add(normalize(questionText))
                    || !requestedType.equals(questionType)
                    || !ALLOWED_DIFFICULTIES.contains(difficulty)
                    || !requestedDifficulty.equals(difficulty)
                    || !estimatedMinutes.isInt() || estimatedMinutes.asInt() < 1) {
                throw new AiInvalidResponseException(
                        "Gemini AI returned an incomplete or mismatched practice question.");
            }
            items.add(new PracticeQuestionItem(
                    questionText,
                    questionType,
                    difficulty,
                    hints,
                    modelAnswer,
                    keyPoints,
                    estimatedMinutes.asInt()
            ));
        }
        return items;
    }

    private List<PracticeQuestionItem> buildDbPracticeFallback(
            String topic,
            String difficulty,
            String questionType,
            SubjectContext subject,
            SkillContext skill,
            List<ResourceContext> resources) {
        if (subject == null && skill == null && resources.isEmpty()) {
            return List.of();
        }
        List<PracticeQuestionItem> fallback = new ArrayList<>();
        if (subject != null && subject.description() != null && !subject.description().isBlank()) {
            fallback.add(new PracticeQuestionItem(
                    "Explain the core concepts of " + topic + " within " + subject.subjectName() + ".",
                    questionType,
                    difficulty,
                    List.of("Review the syllabus description for " + subject.subjectCode() + "."),
                    subject.description().trim(),
                    List.of(subject.subjectName(), topic),
                    15
            ));
        }
        if (skill != null && skill.description() != null && !skill.description().isBlank()) {
            fallback.add(new PracticeQuestionItem(
                    "How is " + skill.skillName() + " applied to solve problems in " + topic + "?",
                    questionType,
                    difficulty,
                    List.of("Focus on " + (skill.skillCategory() == null ? "core principles" : skill.skillCategory()) + "."),
                    skill.description().trim(),
                    List.of(skill.skillName()),
                    15
            ));
        }
        for (ResourceContext r : resources) {
            if (r.description() != null && !r.description().isBlank()) {
                fallback.add(new PracticeQuestionItem(
                        "Summarize the key takeaways from '" + r.title() + "' related to " + topic + ".",
                        questionType,
                        difficulty,
                        List.of("Refer to database resource: " + r.title()),
                        r.description().trim(),
                        List.of(r.title()),
                        10
                ));
            }
        }
        return fallback;
    }

    private static String normalizeQuizDifficulty(String raw) {
        if (raw == null || raw.isBlank()) {
            return "INTERMEDIATE";
        }
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "EASY", "BEGINNER" -> "BEGINNER";
            case "MEDIUM", "INTERMEDIATE" -> "INTERMEDIATE";
            case "HARD", "ADVANCED" -> "ADVANCED";
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported difficulty '" + raw + "'. Use EASY/BEGINNER, MEDIUM/INTERMEDIATE, or HARD/ADVANCED."
            );
        };
    }

    private static String normalizeQuestionCategory(String raw) {
        if (raw == null || raw.isBlank()) {
            return "CONCEPTUAL";
        }
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        return ALLOWED_QUESTION_CATEGORIES.contains(upper) ? upper : "CONCEPTUAL";
    }

    private static String buildQuestionFeedback(
            StoredQuizQuestion q,
            int choice,
            boolean correct) {
        String correctText = q.options().get(q.correctIndex());
        if (correct) {
            return "Correct! " + q.explanation();
        }
        String chosenText = (choice >= 0 && choice < q.options().size())
                ? q.options().get(choice)
                : "No answer";
        return "Incorrect (you selected '" + chosenText + "'; correct answer: '" + correctText + "'). "
                + q.explanation();
    }

    private static String buildOverallFeedback(int score, int maxScore, double percentage) {
        if (percentage >= 80.0) {
            return "Strong mastery (" + score + "/" + maxScore + "). Review any missed explanations and advance to harder practice.";
        }
        if (percentage >= 50.0) {
            return "Good progress (" + score + "/" + maxScore + "). Review the explanations for missed questions to close conceptual gaps.";
        }
        return "Needs review (" + score + "/" + maxScore + "). Study the explanations below and revisit the core subject notes before retrying.";
    }

    private List<StoredQuizQuestion> tryReadQuizCache(
            String json,
            String requestedDifficulty,
            int requestedCount) {
        try {
            List<StoredQuizQuestion> items = objectMapper.readValue(json, new TypeReference<>() {});
            if (items == null || items.size() != requestedCount) {
                return null;
            }
            Set<String> seenQuestions = new HashSet<>();
            for (StoredQuizQuestion q : items) {
                if (q == null || q.question() == null || q.question().isBlank()
                        || q.options() == null || q.options().size() != 4
                        || q.options().stream().anyMatch(option -> option == null || option.isBlank())
                        || q.options().stream().map(option -> normalize(option)).distinct().count() != 4
                        || q.correctIndex() < 0 || q.correctIndex() >= 4
                        || q.explanation() == null || q.explanation().isBlank()
                        || !requestedDifficulty.equals(q.difficulty())
                        || q.questionCategory() == null
                        || !ALLOWED_QUESTION_CATEGORIES.contains(q.questionCategory())
                        || !seenQuestions.add(normalize(q.question()))) {
                    return null;
                }
            }
            return items;
        } catch (IOException ignored) {
            return null;
        }
    }

    private List<PracticeQuestionItem> tryReadPracticeCache(
            String json,
            String requestedType,
            String requestedDifficulty,
            int requestedCount) {
        try {
            List<PracticeQuestionItem> items = objectMapper.readValue(json, new TypeReference<>() {});
            if (items == null || items.size() != requestedCount) {
                return null;
            }
            Set<String> seenQuestions = new HashSet<>();
            for (PracticeQuestionItem item : items) {
                if (item == null || item.question() == null || item.question().isBlank()
                        || item.modelAnswer() == null || item.modelAnswer().isBlank()
                        || item.hints() == null || item.hints().isEmpty()
                        || item.hints().stream().anyMatch(hint -> hint == null || hint.isBlank())
                        || item.keyPoints() == null || item.keyPoints().isEmpty()
                        || item.keyPoints().stream().anyMatch(point -> point == null || point.isBlank())
                        || !requestedType.equals(item.questionType())
                        || !requestedDifficulty.equals(item.difficulty())
                        || item.estimatedMinutes() < 1
                        || !seenQuestions.add(normalize(item.question()))) {
                    return null;
                }
            }
            return items;
        } catch (IOException ignored) {
            return null;
        }
    }

    private TimedGeminiResponse callGemini(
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
            usageDAO.record(userId, featureType, DataSource.GEMINI_AI.name(),
                    response.modelName(), response.promptTokens(), response.outputTokens(),
                    latency, "SUCCESS");
            return new TimedGeminiResponse(response, latency);
        } catch (RuntimeException exception) {
            long latency = System.currentTimeMillis() - start;
            usageDAO.record(userId, featureType, DataSource.GEMINI_AI.name(),
                    geminiClient.modelName(), null, null, latency, "ERROR");
            throw exception;
        }
    }

    private List<ResourceItem> toDbResourceItems(
            List<ResourceContext> dbResources,
            String relevanceContext) {
        String relevance = "Database catalogue resource for " + relevanceContext;
        return dbResources.stream()
                .map(r -> {
                    URI safeUri = null;
                    String sanitizedUrl = sanitizeResourceUrl(r.url());
                    try {
                        URI parsed = new URI(sanitizedUrl);
                        if (isSafeHttpsResourceUrl(parsed)) {
                            safeUri = parsed;
                        }
                    } catch (URISyntaxException ignored) {
                        // Keep the catalog item but do not expose an unsafe open action.
                    }
                    return new ResourceItem(
                            r.resourceId(),
                            r.title(),
                            r.type(),
                            resourceCategory(r.type(), platformForResource(safeUri, r.type())),
                            platformForResource(safeUri, r.type()),
                            safeUri == null ? "" : safeUri.toASCIIString(),
                            r.description(),
                            r.difficulty(),
                            null,
                            safeUri != null,
                            false,
                            false,
                            relevance,
                            r.verified(),
                            r.bookmarked(),
                            r.completionStatus() == null ? "NOT_STARTED" : r.completionStatus(),
                            DataSource.DATABASE.name()
                    );
                })
                .toList();
    }

    private List<ResourceItem> toDbResourceItems(List<ResourceContext> dbResources) {
        return toDbResourceItems(dbResources, "this subject");
    }

    private String resolveTopic(
            String requestedTopic,
            SubjectContext subject,
            SkillContext skill,
            String customSubjectName) {
        if (requestedTopic != null && !requestedTopic.isBlank()) {
            return requestedTopic.trim();
        }
        if (skill != null) {
            return skill.skillName();
        }
        if (subject != null) {
            return subject.subjectName();
        }
        if (customSubjectName != null && !customSubjectName.isBlank()) {
            return customSubjectName;
        }
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Provide topic, subjectId, subjectName, or skillId.");
    }

    private String normalizeCustomSubjectName(String subjectName) {
        if (subjectName == null || subjectName.trim().isBlank()) {
            return null;
        }
        return subjectName.trim();
    }

    private Duration sharedTtl() {
        return Duration.ofHours(properties.getCacheTtlHours());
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
            throw new IllegalStateException("Failed to read cached AI payload.", exception);
        }
    }

    private <T> List<T> readJsonList(String json, TypeReference<List<T>> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read cached AI list payload.", exception);
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to serialize AI payload.", exception);
        }
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private record TimedGeminiResponse(GeminiResponse response, long latencyMs) {
    }
}
