package com.smartengineering.backend.ai.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class AiDtos {

    private AiDtos() {
    }

    public enum Difficulty {
        BEGINNER,
        INTERMEDIATE,
        ADVANCED
    }

    public enum NoteDepth {
        CONCISE,
        STANDARD,
        DETAILED
    }

    public enum PracticeQuestionType {
        SHORT,
        LONG,
        NUMERICAL,
        CODING,
        CONCEPTUAL
    }

    public enum DataSource {
        DATABASE,
        AI_CACHE,
        DATABASE_PLUS_AI,
        GEMINI_AI
    }

    // --- Status ---
    public record AiStatusResponse(
            boolean enabled,
            boolean configured,
            boolean ready,
            String model,
            int rateLimitPerMinute) {
    }

    // --- 1. Subject Notes ---
    public record SubjectNotesRequest(
            @Positive Integer subjectId,
            @Size(max = 150) String subjectName,
            @Size(max = 200) String topic,
            Difficulty difficulty,
            NoteDepth depth,
            Boolean refresh) {
        public SubjectNotesRequest(
                Integer subjectId,
                String subjectName,
                String topic,
                NoteDepth depth,
                Boolean refresh) {
            this(subjectId, subjectName, topic, null, depth, refresh);
        }
        public boolean shouldRefresh() {
            return Boolean.TRUE.equals(refresh);
        }
    }

    public record NoteDefinition(
            String term,
            String definition) {
    }

    public record NoteExample(
            String title,
            String explanation) {
    }

    public record SubjectNotesResponse(
            DataSource source,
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

    // --- 2. Detailed Topic Explanations ---
    public record ExplanationRequest(
            @Positive Integer subjectId,
            @Size(max = 150) String subjectName,
            @NotBlank @Size(max = 200) String topic,
            Difficulty level,
            Boolean refresh) {
        public ExplanationRequest(
                Integer subjectId,
                String topic,
                Difficulty level,
                Boolean refresh) {
            this(subjectId, null, topic, level, refresh);
        }
        public boolean shouldRefresh() {
            return Boolean.TRUE.equals(refresh);
        }
    }

    public record ExplanationResponse(
            DataSource source,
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

    // --- 3. Learning Resources ---
    public record ResourceRecommendRequest(
            @Positive Integer subjectId,
            @Positive Integer skillId,
            @Size(max = 200) String topic,
            Difficulty difficulty,
            @Size(max = 30) String type,
            @Min(1) @Max(15) Integer maxItems,
            Boolean refresh) {
        public boolean shouldRefresh() {
            return Boolean.TRUE.equals(refresh);
        }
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
            DataSource source,
            boolean cached,
            boolean aiAvailable,
            String model,
            List<ResourceItem> databaseResources,
            List<ResourceItem> aiSuggestedResources,
            String disclaimer) {
    }

    // --- 4. Personalized Learning Roadmap (Advisory) ---
    public record RoadmapSuggestRequest(
            @Positive Integer careerId,
            @Size(max = 150) String careerGoal,
            @Min(1) @Max(52) Integer targetWeeks,
            Boolean refresh) {
        public boolean shouldRefresh() {
            return Boolean.TRUE.equals(refresh);
        }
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
            DataSource source,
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

    // --- 5. Quizzes & MCQs ---
    public record QuizGenerateRequest(
            @Positive Integer subjectId,
            @Size(max = 150) String subjectName,
            @Positive Integer skillId,
            @Size(max = 200) String topic,
            @Size(max = 20) String difficulty,
            @Min(1) @Max(20) Integer questionCount,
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
        public boolean shouldRefresh() {
            return Boolean.TRUE.equals(refresh);
        }
    }

    public record StoredQuizQuestion(
            int index,
            String question,
            List<String> options,
            int correctIndex,
            String explanation,
            String difficulty,
            String questionCategory) {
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
            DataSource source,
            boolean cached,
            String model,
            String topic,
            String difficulty,
            String academicLevel,
            int questionCount,
            String status,
            List<PublicQuizQuestion> questions) {
    }

    public record QuizSubmitRequest(
            @NotNull @Size(min = 1, max = 20) List<Integer> selectedIndices) {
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

    // --- 6. Practice Questions & Answers ---
    public record PracticeQuestionsRequest(
            @Positive Integer subjectId,
            @Size(max = 150) String subjectName,
            @Positive Integer skillId,
            @Size(max = 200) String topic,
            @Size(max = 20) String difficulty,
            PracticeQuestionType questionType,
            @Min(1) @Max(15) Integer count,
            Boolean refresh) {
        public PracticeQuestionsRequest(
                Integer subjectId,
                Integer skillId,
                String topic,
                String difficulty,
                String questionType,
                Integer count,
                Boolean refresh) {
            this(subjectId, null, skillId, topic, difficulty,
                    questionType == null ? null : PracticeQuestionType.valueOf(questionType),
                    count, refresh);
        }
        public boolean shouldRefresh() {
            return Boolean.TRUE.equals(refresh);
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
            DataSource source,
            boolean cached,
            boolean aiAvailable,
            String model,
            String topic,
            String academicLevel,
            List<PracticeQuestionItem> questions) {
    }

    // --- 7. Career Guidance ---
    public record CareerGuidanceRequest(
            @Positive Integer careerId,
            @Size(max = 500) String question,
            Boolean refresh) {
        public boolean shouldRefresh() {
            return Boolean.TRUE.equals(refresh);
        }
    }

    public record CareerPathMatch(
            String careerName,
            String matchReason) {
    }

    public record CareerGuidanceResponse(
            DataSource source,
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

    // --- 8. Skill Improvement Recommendations ---
    public record SkillRecommendationsRequest(
            @Positive Integer careerId,
            Boolean refresh) {
        public boolean shouldRefresh() {
            return Boolean.TRUE.equals(refresh);
        }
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
            DataSource source,
            boolean cached,
            boolean aiAvailable,
            String model,
            String careerName,
            List<SkillRecommendationItem> recommendations,
            String summary) {
    }

    // --- 9. Personalized Study Recommendations ---
    public record StudyRecommendationsRequest(
            LocalDate focusDate,
            Boolean refresh) {
        public boolean shouldRefresh() {
            return Boolean.TRUE.equals(refresh);
        }
    }

    public record StudyRecommendationItem(
            String title,
            String priority,
            int suggestedMinutes,
            String reason,
            String action) {
    }

    public record StudyRecommendationsResponse(
            DataSource source,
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

    // --- 10. AI Academic Assistant ---
    public record AssistantChatRequest(
            @Positive Long conversationId,
            @NotBlank @Size(max = 2000) String message,
            @Positive Integer subjectId,
            @Positive Integer careerId,
            Boolean includeProgressContext) {
    }

    public record AssistantChatResponse(
            long conversationId,
            String reply,
            DataSource source,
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
