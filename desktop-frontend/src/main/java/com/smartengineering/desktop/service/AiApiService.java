package com.smartengineering.desktop.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.AuthSession;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

public class AiApiService {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(45);

    private final AuthSession session;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final URI baseUri;
    private final Duration requestTimeout;

    public AiApiService(AuthSession session) {
        this(
                session,
                HttpClient.newBuilder()
                        .connectTimeout(CONNECT_TIMEOUT)
                        .build(),
                defaultBaseUri(),
                REQUEST_TIMEOUT
        );
    }

    AiApiService(
            AuthSession session,
            HttpClient httpClient,
            URI baseUri,
            Duration requestTimeout) {
        this.session = Objects.requireNonNull(session, "session");
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
        this.baseUri = Objects.requireNonNull(baseUri, "baseUri");
        this.requestTimeout = Objects.requireNonNull(requestTimeout, "requestTimeout");
        this.objectMapper = new ObjectMapper()
                .findAndRegisterModules()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    static URI baseUriFor(String apiUrl) {
        return BackendApiConfiguration.apiEndpointUri(apiUrl, "ai");
    }

    public static boolean isSafeResourceUrl(String resourceUrl) {
        if (resourceUrl == null || resourceUrl.isBlank()
                || resourceUrl.length() > 500
                || resourceUrl.chars().anyMatch(Character::isWhitespace)) {
            return false;
        }
        try {
            URI uri = new URI(resourceUrl);
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || host == null
                    || host.isBlank()
                    || uri.getRawUserInfo() != null
                    || (uri.getPort() != -1 && uri.getPort() != 443)) {
                return false;
            }
            String normalizedHost = host.toLowerCase(java.util.Locale.ROOT);
            return !normalizedHost.equals("localhost")
                    && !normalizedHost.endsWith(".localhost")
                    && !normalizedHost.endsWith(".local")
                    && !normalizedHost.endsWith(".invalid")
                    && !normalizedHost.endsWith(".example")
                    && !normalizedHost.endsWith(".example.com")
                    && !normalizedHost.endsWith(".example.org")
                    && !normalizedHost.endsWith(".example.net")
                    && !normalizedHost.startsWith("example.")
                    && !normalizedHost.endsWith(".test")
                    && !normalizedHost.matches("[0-9.]+")
                    && normalizedHost.contains(".");
        } catch (URISyntaxException exception) {
            return false;
        }
    }

    private static URI defaultBaseUri() {
        return BackendApiConfiguration.apiEndpointUri("ai");
    }

    public CompletableFuture<AiStatusResponse> getStatus() {
        return get("/status", AiStatusResponse.class);
    }

    public CompletableFuture<SubjectNotesResponse> generateSubjectNotes(SubjectNotesRequest request) {
        Objects.requireNonNull(request, "request");
        return post("/notes", request, SubjectNotesResponse.class);
    }

    public CompletableFuture<ExplanationResponse> explainTopic(ExplanationRequest request) {
        Objects.requireNonNull(request, "request");
        return post("/explanations", request, ExplanationResponse.class);
    }

    public CompletableFuture<ResourceRecommendResponse> recommendResources(
            ResourceRecommendRequest request) {
        Objects.requireNonNull(request, "request");
        return post("/resources/recommend", request, ResourceRecommendResponse.class);
    }

    public CompletableFuture<RoadmapSuggestResponse> suggestRoadmap(RoadmapSuggestRequest request) {
        Objects.requireNonNull(request, "request");
        return post("/roadmaps/suggest", request, RoadmapSuggestResponse.class);
    }

    public CompletableFuture<QuizGenerateResponse> generateQuiz(QuizGenerateRequest request) {
        Objects.requireNonNull(request, "request");
        return post("/quizzes/generate", request, QuizGenerateResponse.class);
    }

    public CompletableFuture<QuizSubmitResponse> submitQuiz(
            long quizId,
            List<Integer> selectedIndices) {
        if (quizId <= 0) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("The quiz ID must be positive."));
        }
        Objects.requireNonNull(selectedIndices, "selectedIndices");
        return post(
                "/quizzes/" + quizId + "/submit",
                new QuizSubmitRequest(selectedIndices),
                QuizSubmitResponse.class
        );
    }

    public CompletableFuture<List<QuizSummaryResponse>> listQuizzes() {
        return getList("/quizzes", new TypeReference<>() {
        });
    }

    public CompletableFuture<PracticeQuestionsResponse> generatePracticeQuestions(
            PracticeQuestionsRequest request) {
        Objects.requireNonNull(request, "request");
        return post("/practice-questions", request, PracticeQuestionsResponse.class);
    }

    public CompletableFuture<CareerGuidanceResponse> getCareerGuidance(
            CareerGuidanceRequest request) {
        Objects.requireNonNull(request, "request");
        return post("/career-guidance", request, CareerGuidanceResponse.class);
    }

    public CompletableFuture<SkillRecommendationsResponse> recommendSkills(
            SkillRecommendationsRequest request) {
        Objects.requireNonNull(request, "request");
        return post("/recommendations/skills", request, SkillRecommendationsResponse.class);
    }

    public CompletableFuture<StudyRecommendationsResponse> recommendStudyPlan(
            StudyRecommendationsRequest request) {
        Objects.requireNonNull(request, "request");
        return post("/recommendations/study", request, StudyRecommendationsResponse.class);
    }

    public CompletableFuture<AssistantChatResponse> assistantChat(AssistantChatRequest request) {
        Objects.requireNonNull(request, "request");
        return post("/assistant/chat", request, AssistantChatResponse.class);
    }

    public CompletableFuture<List<ConversationSummary>> listConversations() {
        return getList("/assistant/conversations", new TypeReference<>() {
        });
    }

    public CompletableFuture<ConversationDetailResponse> getConversation(long conversationId) {
        if (conversationId <= 0) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("The conversation ID must be positive."));
        }
        return get("/assistant/conversations/" + conversationId, ConversationDetailResponse.class);
    }

    public CompletableFuture<Void> deleteConversation(long conversationId) {
        if (conversationId <= 0) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("The conversation ID must be positive."));
        }
        HttpRequest httpRequest = requestBuilder("/assistant/conversations/" + conversationId)
                .DELETE()
                .build();
        return httpClient.sendAsync(httpRequest, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    requireSuccess(response);
                    return null;
                });
    }

    private <T> CompletableFuture<T> get(String path, Class<T> responseType) {
        HttpRequest httpRequest = requestBuilder(path).GET().build();
        return sendJson(httpRequest, responseType);
    }

    private <T> CompletableFuture<List<T>> getList(
            String path,
            TypeReference<List<T>> responseType) {
        HttpRequest httpRequest = requestBuilder(path).GET().build();
        return httpClient.sendAsync(httpRequest, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    requireSuccess(response);
                    try {
                        List<T> values = objectMapper.readValue(response.body(), responseType);
                        return values == null ? List.of() : List.copyOf(values);
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    private <T> CompletableFuture<T> post(String path, Object body, Class<T> responseType) {
        String jsonBody;
        try {
            jsonBody = objectMapper.writeValueAsString(body);
        } catch (IOException exception) {
            return CompletableFuture.failedFuture(exception);
        }
        HttpRequest httpRequest = requestBuilder(path)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        return sendJson(httpRequest, responseType);
    }

    private <T> CompletableFuture<T> sendJson(
            HttpRequest httpRequest,
            Class<T> responseType) {
        return httpClient.sendAsync(httpRequest, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    requireSuccess(response);
                    try {
                        return objectMapper.readValue(response.body(), responseType);
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    private HttpRequest.Builder requestBuilder(String path) {
        return HttpRequest.newBuilder()
                .uri(URI.create(baseUri.toString() + path))
                .timeout(requestTimeout)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + session.accessToken());
    }

    private void requireSuccess(HttpResponse<String> response) {
        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            return;
        }
        String detail = null;
        try {
            if (response.body() != null && !response.body().isBlank()) {
                JsonNode error = objectMapper.readTree(response.body());
                if (error.hasNonNull("detail")) {
                    detail = error.path("detail").asText();
                } else if (error.hasNonNull("message")) {
                    detail = error.path("message").asText();
                }
            }
        } catch (IOException ignored) {
            // Fall back to status-based message below.
        }
        throw new CompletionException(new ApiResponseException(response.statusCode(), detail));
    }

    public static String userMessage(Throwable error) {
        Throwable cause = error;
        while ((cause instanceof CompletionException || cause instanceof ExecutionException)
                && cause.getCause() != null
                && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        if (cause instanceof ApiResponseException apiError) {
            if (apiError.detail() != null && !apiError.detail().isBlank()) {
                return apiError.detail();
            }
            return switch (apiError.statusCode()) {
                case 400 -> "The AI request was invalid. Check your inputs and try again.";
                case 401 -> "Your session has expired. Please sign in again.";
                case 403 -> "AI features are available for student accounts only.";
                case 404 -> "The requested subject, career, or item was not found.";
                case 429 -> "AI rate limit reached. Please wait a moment and try again.";
                case 502 -> "The AI service returned an invalid response. Please try again.";
                case 503 -> "Google Gemini AI is currently disabled or unavailable on the backend.";
                default -> "AI request failed (HTTP " + apiError.statusCode() + ").";
            };
        }
        if (cause instanceof HttpTimeoutException) {
            return "The AI service timed out. Please try again.";
        }
        if (hasCause(error, ConnectException.class) || hasCause(error, UnknownHostException.class)) {
            return "Cannot connect to the backend server. Please verify it is running.";
        }
        if (cause instanceof IOException) {
            return "The AI service returned an unreadable response.";
        }
        return cause != null && cause.getMessage() != null && !cause.getMessage().isBlank()
                ? cause.getMessage()
                : "AI request could not be completed. Please try again.";
    }

    private static boolean hasCause(Throwable error, Class<? extends Throwable> type) {
        Throwable cause = error;
        while (cause != null) {
            if (type.isInstance(cause)) {
                return true;
            }
            if (cause.getCause() == cause) {
                break;
            }
            cause = cause.getCause();
        }
        return false;
    }

    public static final class ApiResponseException extends IOException {
        private final int statusCode;
        private final String detail;

        public ApiResponseException(int statusCode, String detail) {
            super("AI API returned HTTP " + statusCode
                    + (detail == null || detail.isBlank() ? "" : ": " + detail));
            this.statusCode = statusCode;
            this.detail = detail;
        }

        public int statusCode() {
            return statusCode;
        }

        public String detail() {
            return detail;
        }
    }

    // --- DTOs matching backend /api/ai/** contracts ---

    public record AiStatusResponse(
            boolean enabled,
            boolean configured,
            boolean ready,
            String model,
            int rateLimitPerMinute) {
    }

    public record SubjectNotesRequest(
            Integer subjectId,
            String subjectName,
            String topic,
            String difficulty,
            String depth,
            Boolean refresh) {
        public SubjectNotesRequest(
                Integer subjectId,
                String subjectName,
                String topic,
                String depth,
                Boolean refresh) {
            this(subjectId, subjectName, topic, null, depth, refresh);
        }
    }

    public record NoteDefinition(String term, String definition) {
    }

    public record NoteExample(String title, String explanation) {
    }

    public record SubjectNotesResponse(
            String source,
            boolean cached,
            boolean aiAvailable,
            String model,
            Integer subjectId,
            String subjectTitle,
            String academicLevel,
            String overview,
            List<String> keyConcepts,
            List<NoteDefinition> definitions,
            List<String> explanations,
            List<NoteExample> examples,
            List<String> formulasOrCode,
            List<String> examPoints,
            String summary,
            List<ResourceItem> relatedDbResources) {
    }

    public record ExplanationRequest(
            Integer subjectId,
            String subjectName,
            String topic,
            String level,
            Boolean refresh) {
        public ExplanationRequest(
                Integer subjectId,
                String topic,
                String level,
                Boolean refresh) {
            this(subjectId, null, topic, level, refresh);
        }
    }

    public record ExplanationResponse(
            String source,
            boolean cached,
            boolean aiAvailable,
            String model,
            String topic,
            String level,
            String definition,
            String intuition,
            List<String> stepByStep,
            String workedExample,
            List<String> commonMistakes,
            List<String> relatedTopics) {
    }

    public record ResourceRecommendRequest(
            Integer subjectId,
            Integer skillId,
            String topic,
            String difficulty,
            String type,
            Integer maxItems,
            Boolean refresh) {
    }

    public record ResourceItem(
            Integer resourceId,
            String title,
            String type,
            String category,
            String platform,
            String url,
            String description,
            String difficulty,
            Integer estimatedMinutes,
            boolean urlValidated,
            boolean urlReachabilityChecked,
            boolean urlVerified,
            String relevance,
            boolean isVerified,
            boolean bookmarked,
            String completionStatus,
            String source) {
    }

    public record ResourceRecommendResponse(
            String source,
            boolean cached,
            boolean aiAvailable,
            String model,
            List<ResourceItem> databaseResources,
            List<ResourceItem> aiSuggestedResources,
            String disclaimer) {
    }

    public record RoadmapSuggestRequest(
            Integer careerId,
            String careerGoal,
            Integer targetWeeks,
            Boolean refresh) {
    }

    public record RoadmapMilestone(
            String stage,
            int learningOrder,
            int week,
            String title,
            String focusSkill,
            String relatedSubject,
            String difficulty,
            int estimatedHours,
            List<String> topics,
            List<String> prerequisites,
            String whyImportant,
            List<String> tasks,
            String miniProject) {
    }

    public record RoadmapSuggestResponse(
            String source,
            boolean cached,
            boolean aiAvailable,
            String model,
            String careerName,
            String summary,
            double currentOverallProgress,
            List<String> existingDbRoadmapItems,
            List<String> inProgressSkills,
            List<String> missingSkills,
            List<RoadmapMilestone> suggestedMilestones,
            String disclaimer) {
    }

    public record QuizGenerateRequest(
            Integer subjectId,
            String subjectName,
            Integer skillId,
            String topic,
            String difficulty,
            Integer questionCount,
            Boolean refresh) {
        public QuizGenerateRequest(
                Integer subjectId,
                Integer skillId,
                String topic,
                String difficulty,
                Integer questionCount,
                Boolean refresh) {
            this(subjectId, null, skillId, topic, difficulty, questionCount, refresh);
        }
    }

    public record PublicQuizQuestion(
            int index,
            String question,
            List<String> options,
            String difficulty,
            String questionCategory) {
    }

    public record QuizGenerateResponse(
            long quizId,
            String source,
            boolean cached,
            String model,
            String topic,
            String difficulty,
            String academicLevel,
            int questionCount,
            String status,
            List<PublicQuizQuestion> questions) {
    }

    public record QuizSubmitRequest(List<Integer> selectedIndices) {
    }

    public record QuizQuestionResult(
            int index,
            String question,
            List<String> options,
            int selectedIndex,
            int correctIndex,
            boolean correct,
            String explanation,
            String feedback,
            String questionCategory) {
    }

    public record QuizSubmitResponse(
            long quizId,
            int score,
            int maxScore,
            double percentage,
            String overallFeedback,
            String status,
            Instant submittedAt,
            List<QuizQuestionResult> results) {
    }

    public record QuizSummaryResponse(
            long quizId,
            Integer subjectId,
            Integer skillId,
            String topic,
            String difficulty,
            int questionCount,
            Integer score,
            int maxScore,
            String status,
            Instant createdAt,
            Instant submittedAt) {
    }

    public record PracticeQuestionsRequest(
            Integer subjectId,
            String subjectName,
            Integer skillId,
            String topic,
            String difficulty,
            String questionType,
            Integer count,
            Boolean refresh) {
        public PracticeQuestionsRequest(
                Integer subjectId,
                Integer skillId,
                String topic,
                String difficulty,
                String questionType,
                Integer count,
                Boolean refresh) {
            this(subjectId, null, skillId, topic, difficulty, questionType, count, refresh);
        }
    }

    public record PracticeQuestionItem(
            String question,
            String questionType,
            String difficulty,
            List<String> hints,
            String modelAnswer,
            List<String> keyPoints,
            int estimatedMinutes) {
    }

    public record PracticeQuestionsResponse(
            String source,
            boolean cached,
            boolean aiAvailable,
            String model,
            String topic,
            String academicLevel,
            List<PracticeQuestionItem> questions) {
    }

    public record CareerGuidanceRequest(
            Integer careerId,
            String question,
            Boolean refresh) {
    }

    public record CareerPathMatch(String careerName, String matchReason) {
    }

    public record CareerGuidanceResponse(
            String source,
            boolean cached,
            boolean aiAvailable,
            String model,
            String careerName,
            String academicLevel,
            String fitSummary,
            List<CareerPathMatch> recommendedCareerPaths,
            List<String> matchedSkills,
            List<String> missingSkills,
            List<String> nextSteps,
            List<String> recommendedProjects,
            List<String> interviewFocusAreas) {
    }

    public record SkillRecommendationsRequest(Integer careerId, Boolean refresh) {
    }

    public record SkillRecommendationItem(
            Integer skillId,
            String skillName,
            String importance,
            String currentProficiency,
            String targetLevel,
            String priority,
            int estimatedHours,
            List<String> actionSteps,
            String practiceProject) {
    }

    public record SkillRecommendationsResponse(
            String source,
            boolean cached,
            boolean aiAvailable,
            String model,
            String careerName,
            List<SkillRecommendationItem> recommendations,
            String summary) {
    }

    public record StudyRecommendationsRequest(LocalDate focusDate, Boolean refresh) {
    }

    public record StudyRecommendationItem(
            String title,
            String priority,
            int suggestedMinutes,
            String reason,
            String action) {
    }

    public record StudyRecommendationsResponse(
            String source,
            boolean cached,
            boolean aiAvailable,
            String model,
            String academicLevel,
            double currentOverallProgress,
            int pendingTasksCount,
            int upcomingSchedulesCount,
            List<StudyRecommendationItem> recommendations,
            List<String> weeklyPriorities,
            List<String> pacingTips,
            String summary) {
    }

    public record AssistantChatRequest(
            Long conversationId,
            String message,
            Integer subjectId,
            Integer careerId,
            Boolean includeProgressContext) {
    }

    public record AssistantChatResponse(
            long conversationId,
            String reply,
            String source,
            String model,
            Integer promptTokens,
            Integer outputTokens) {
    }

    public record ConversationSummary(
            long conversationId,
            String title,
            Integer subjectId,
            Integer careerId,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record ConversationMessage(
            long messageId,
            String role,
            String content,
            String sourceMode,
            String modelName,
            Instant createdAt) {
    }

    public record ConversationDetailResponse(
            long conversationId,
            String title,
            Integer subjectId,
            Integer careerId,
            Instant createdAt,
            Instant updatedAt,
            List<ConversationMessage> messages) {
    }
}
