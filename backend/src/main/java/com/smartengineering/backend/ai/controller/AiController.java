package com.smartengineering.backend.ai.controller;

import com.smartengineering.backend.ai.client.GeminiClient;
import com.smartengineering.backend.ai.config.GeminiProperties;
import com.smartengineering.backend.ai.dto.AiDtos.AiStatusResponse;
import com.smartengineering.backend.ai.dto.AiDtos.AssistantChatRequest;
import com.smartengineering.backend.ai.dto.AiDtos.AssistantChatResponse;
import com.smartengineering.backend.ai.dto.AiDtos.CareerGuidanceRequest;
import com.smartengineering.backend.ai.dto.AiDtos.CareerGuidanceResponse;
import com.smartengineering.backend.ai.dto.AiDtos.ConversationDetailResponse;
import com.smartengineering.backend.ai.dto.AiDtos.ConversationSummary;
import com.smartengineering.backend.ai.dto.AiDtos.ExplanationRequest;
import com.smartengineering.backend.ai.dto.AiDtos.ExplanationResponse;
import com.smartengineering.backend.ai.dto.AiDtos.NoteDepth;
import com.smartengineering.backend.ai.dto.AiDtos.PracticeQuestionsRequest;
import com.smartengineering.backend.ai.dto.AiDtos.PracticeQuestionsResponse;
import com.smartengineering.backend.ai.dto.AiDtos.QuizGenerateRequest;
import com.smartengineering.backend.ai.dto.AiDtos.QuizGenerateResponse;
import com.smartengineering.backend.ai.dto.AiDtos.QuizSubmitRequest;
import com.smartengineering.backend.ai.dto.AiDtos.QuizSubmitResponse;
import com.smartengineering.backend.ai.dto.AiDtos.QuizSummaryResponse;
import com.smartengineering.backend.ai.dto.AiDtos.ResourceRecommendRequest;
import com.smartengineering.backend.ai.dto.AiDtos.ResourceRecommendResponse;
import com.smartengineering.backend.ai.dto.AiDtos.RoadmapSuggestRequest;
import com.smartengineering.backend.ai.dto.AiDtos.RoadmapSuggestResponse;
import com.smartengineering.backend.ai.dto.AiDtos.SkillRecommendationsRequest;
import com.smartengineering.backend.ai.dto.AiDtos.SkillRecommendationsResponse;
import com.smartengineering.backend.ai.dto.AiDtos.StudyRecommendationsRequest;
import com.smartengineering.backend.ai.dto.AiDtos.StudyRecommendationsResponse;
import com.smartengineering.backend.ai.dto.AiDtos.SubjectNotesRequest;
import com.smartengineering.backend.ai.dto.AiDtos.SubjectNotesResponse;
import com.smartengineering.backend.ai.service.AiAdvisoryService;
import com.smartengineering.backend.ai.service.AiAssistantService;
import com.smartengineering.backend.ai.service.AiContentService;
import com.smartengineering.backend.auth.AuthenticatedUser;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/ai")
@Profile("!roadmap")
public class AiController {

    private final GeminiProperties properties;
    private final GeminiClient geminiClient;
    private final AiContentService contentService;
    private final AiAdvisoryService advisoryService;
    private final AiAssistantService assistantService;

    public AiController(
            GeminiProperties properties,
            GeminiClient geminiClient,
            AiContentService contentService,
            AiAdvisoryService advisoryService,
            AiAssistantService assistantService) {
        this.properties = properties;
        this.geminiClient = geminiClient;
        this.contentService = contentService;
        this.advisoryService = advisoryService;
        this.assistantService = assistantService;
    }

    @GetMapping("/status")
    public AiStatusResponse status() {
        return new AiStatusResponse(
                properties.isEnabled(),
                properties.isConfigured(),
                geminiClient.isReady(),
                geminiClient.modelName(),
                properties.getRateLimitPerMinute()
        );
    }

    // 1. Engineering Subject Notes
    @PostMapping("/notes")
    public SubjectNotesResponse generateNotes(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody SubjectNotesRequest request) {
        return contentService.generateSubjectNotes(user.userId(), request);
    }

    @GetMapping("/subjects/{subjectId}/notes")
    public SubjectNotesResponse subjectNotes(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable @Positive int subjectId,
            @RequestParam(required = false) @Size(max = 200) String topic,
            @RequestParam(required = false) NoteDepth depth,
            @RequestParam(defaultValue = "false") boolean refresh) {
        return contentService.generateSubjectNotes(
                user.userId(),
                new SubjectNotesRequest(subjectId, null, topic, depth, refresh)
        );
    }

    // 2. Detailed Topic Explanations
    @PostMapping("/explanations")
    public ExplanationResponse explain(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ExplanationRequest request) {
        return contentService.explainTopic(user.userId(), request);
    }

    // 3. AI-Generated Learning Resources
    @PostMapping("/resources/recommend")
    public ResourceRecommendResponse recommendResources(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ResourceRecommendRequest request) {
        return contentService.recommendResources(user.userId(), request);
    }

    // 4. Personalized Learning Roadmaps (Advisory)
    @PostMapping("/roadmaps/suggest")
    public RoadmapSuggestResponse suggestRoadmap(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody RoadmapSuggestRequest request) {
        return advisoryService.suggestRoadmap(user.userId(), request);
    }

    // 5. Quizzes & MCQs
    @PostMapping("/quizzes/generate")
    public QuizGenerateResponse generateQuiz(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody QuizGenerateRequest request) {
        return contentService.generateQuiz(user.userId(), request);
    }

    @PostMapping("/quizzes/{quizId}/submit")
    public QuizSubmitResponse submitQuiz(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable @Positive long quizId,
            @Valid @RequestBody QuizSubmitRequest request) {
        return contentService.submitQuiz(user.userId(), quizId, request);
    }

    @GetMapping("/quizzes")
    public List<QuizSummaryResponse> listQuizzes(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return contentService.listQuizzes(user.userId());
    }

    @GetMapping("/quizzes/{quizId}")
    public Object getQuiz(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable @Positive long quizId) {
        return contentService.getQuiz(user.userId(), quizId);
    }

    // 6. Practice Questions & Answers
    @PostMapping("/practice-questions")
    public PracticeQuestionsResponse practiceQuestions(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody PracticeQuestionsRequest request) {
        return contentService.generatePracticeQuestions(user.userId(), request);
    }

    // 7. Career Guidance
    @PostMapping("/career-guidance")
    public CareerGuidanceResponse careerGuidance(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CareerGuidanceRequest request) {
        return advisoryService.getCareerGuidance(user.userId(), request);
    }

    // 8. Skill Improvement Recommendations
    @PostMapping("/recommendations/skills")
    public SkillRecommendationsResponse skillRecommendations(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody SkillRecommendationsRequest request) {
        return advisoryService.recommendSkills(user.userId(), request);
    }

    // 9. Personalized Study Recommendations
    @PostMapping("/recommendations/study")
    public StudyRecommendationsResponse studyRecommendations(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody StudyRecommendationsRequest request) {
        return advisoryService.recommendStudyPlan(user.userId(), request);
    }

    // 10. AI Academic Assistant
    @PostMapping("/assistant/chat")
    public AssistantChatResponse assistantChat(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody AssistantChatRequest request) {
        return assistantService.chat(user.userId(), request);
    }

    @GetMapping("/assistant/conversations")
    public List<ConversationSummary> listConversations(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return assistantService.listConversations(user.userId());
    }

    @GetMapping("/assistant/conversations/{conversationId}")
    public ConversationDetailResponse getConversation(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable @Positive long conversationId) {
        return assistantService.getConversation(user.userId(), conversationId);
    }

    @DeleteMapping("/assistant/conversations/{conversationId}")
    public ResponseEntity<Void> deleteConversation(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable @Positive long conversationId) {
        assistantService.deleteConversation(user.userId(), conversationId);
        return ResponseEntity.noContent().build();
    }
}
