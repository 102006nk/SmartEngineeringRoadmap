package com.smartengineering.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.AiApiService.AssistantChatRequest;
import com.smartengineering.desktop.service.AiApiService.CareerGuidanceRequest;
import com.smartengineering.desktop.service.AiApiService.ExplanationRequest;
import com.smartengineering.desktop.service.AiApiService.PracticeQuestionsRequest;
import com.smartengineering.desktop.service.AiApiService.QuizGenerateRequest;
import com.smartengineering.desktop.service.AiApiService.ResourceRecommendRequest;
import com.smartengineering.desktop.service.AiApiService.RoadmapSuggestRequest;
import com.smartengineering.desktop.service.AiApiService.SkillRecommendationsRequest;
import com.smartengineering.desktop.service.AiApiService.StudyRecommendationsRequest;
import com.smartengineering.desktop.service.AiApiService.SubjectNotesRequest;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiApiServiceTest {

    private HttpServer server;
    private int port;
    private final AtomicReference<String> capturedAuth = new AtomicReference<>();
    private final AtomicReference<String> capturedPath = new AtomicReference<>();
    private final AtomicReference<String> capturedBody = new AtomicReference<>();
    private volatile int status = 200;
    private volatile String responseBody = "{}";

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        port = server.getAddress().getPort();
        server.createContext("/", exchange -> {
            capturedBody.set(new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            ));
            capturedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            capturedPath.set(exchange.getRequestURI().getPath());
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void validatesBaseUrlConfiguration() {
        assertEquals(URI.create("http://localhost:8080/api/ai"), AiApiService.baseUriFor(null));
        assertEquals(URI.create("https://api.example.com/api/ai"),
                AiApiService.baseUriFor("https://api.example.com/"));
        assertThrows(IllegalArgumentException.class, () -> AiApiService.baseUriFor("ftp://bad"));
    }

    @Test
    void sendsAcademicContextOnlyWhenConsentIsExplicitlyGranted() throws Exception {
        AiApiService service = newService();
        responseBody = """
                {"conversationId":12,"reply":"General advice","source":"DATABASE_PLUS_AI"}
                """;
        ObjectMapper mapper = new ObjectMapper();

        service.assistantChat(new AssistantChatRequest(
                null, "What should I study?", null, null, false
        )).join();
        JsonNode withoutConsent = mapper.readTree(capturedBody.get());
        assertFalse(withoutConsent.path("includeProgressContext").asBoolean());
        assertFalse(withoutConsent.hasNonNull("subjectId"));
        assertFalse(withoutConsent.hasNonNull("careerId"));

        service.assistantChat(new AssistantChatRequest(
                null, "What should I study?", null, null, true
        )).join();
        JsonNode withConsent = mapper.readTree(capturedBody.get());
        assertTrue(withConsent.path("includeProgressContext").asBoolean());
        assertFalse(withConsent.hasNonNull("subjectId"));
        assertFalse(withConsent.hasNonNull("careerId"));
    }

    @Test
    void sendsBearerTokenAndParsesAllTenAiFeatures() {
        AiApiService service = newService();

        // 1. Notes
        responseBody = """
                {"source":"GEMINI_AI","cached":false,"aiAvailable":true,"model":"gemini-2.5-flash",
                 "subjectId":1,"subjectTitle":"CS501 - Data Structures","academicLevel":"Semester 5",
                 "overview":"Overview","keyConcepts":["Trees"],"definitions":[{"term":"AVL","definition":"Balanced BST"}],
                 "explanations":["Height stays O(log n)"],"examples":[{"title":"Insert","explanation":"Rotate"}],
                 "formulasOrCode":[],"examPoints":["Balance factor"],"summary":"Recap","relatedDbResources":[]}
                """;
        var notes = service.generateSubjectNotes(new SubjectNotesRequest(1, null, "AVL", "STANDARD", false)).join();
        assertEquals("Bearer token-123", capturedAuth.get());
        assertEquals("/api/ai/notes", capturedPath.get());
        assertEquals("Overview", notes.overview());
        assertEquals(1, notes.definitions().size());

        // 2. Explanations
        responseBody = """
                {"source":"GEMINI_AI","cached":false,"aiAvailable":true,"model":"gemini-2.5-flash",
                 "topic":"Paging","level":"INTERMEDIATE","definition":"Memory paging","intuition":"Fixed frames",
                 "stepByStep":["Split address"],"workedExample":"4KB page","commonMistakes":["Fragmentation"],"relatedTopics":["TLB"]}
                """;
        assertEquals("Memory paging",
                service.explainTopic(new ExplanationRequest(1, "Paging", "INTERMEDIATE", false)).join().definition());
        assertEquals("/api/ai/explanations", capturedPath.get());

        // 3. Learning Resources
        responseBody = """
                {"source":"DATABASE_PLUS_AI","cached":false,"aiAvailable":true,"model":"gemini-2.5-flash",
                 "databaseResources":[],"aiSuggestedResources":[{"title":"MIT OCW","type":"COURSE","url":"https://ocw.mit.edu",
                 "category":"ONLINE_COURSES","platform":"OTHER","description":"Course","difficulty":"INTERMEDIATE","estimatedMinutes":45,
                 "urlValidated":true,"urlReachabilityChecked":true,"urlVerified":true,"relevance":"Algorithms","isVerified":false,"bookmarked":false,
                 "completionStatus":"NOT_STARTED","source":"GEMINI_AI"}],"disclaimer":"Unverified"}
                """;
        var resources = service.recommendResources(new ResourceRecommendRequest(1, null, "Trees", null, null, 4, false)).join();
        assertFalse(resources.aiSuggestedResources().get(0).isVerified());
        assertEquals(45, resources.aiSuggestedResources().get(0).estimatedMinutes());
        assertTrue(resources.aiSuggestedResources().get(0).urlValidated());
        assertTrue(resources.aiSuggestedResources().get(0).urlReachabilityChecked());
        assertTrue(resources.aiSuggestedResources().get(0).urlVerified());
        assertEquals("ONLINE_COURSES", resources.aiSuggestedResources().get(0).category());
        assertTrue(AiApiService.isSafeResourceUrl("https://leetcode.com/problems/two-sum/"));
        assertTrue(AiApiService.isSafeResourceUrl("https://www.youtube.com/watch?v=8hly31xKli0"));
        assertFalse(AiApiService.isSafeResourceUrl("javascript:alert(1)"));
        assertFalse(AiApiService.isSafeResourceUrl("http://example.com/resource"));
        assertFalse(AiApiService.isSafeResourceUrl("https://docs.example.org/resource"));
        assertFalse(AiApiService.isSafeResourceUrl("https://docs.example.test/resource"));
        assertFalse(AiApiService.isSafeResourceUrl("https://127.0.0.1/resource"));
        assertEquals("/api/ai/resources/recommend", capturedPath.get());

        // 4. Roadmap Suggestions
        responseBody = """
                {"source":"DATABASE_PLUS_AI","cached":false,"aiAvailable":true,"model":"gemini-2.5-flash",
                 "careerName":"Software Engineer","summary":"Plan","currentOverallProgress":50.0,
                 "existingDbRoadmapItems":[],"inProgressSkills":[],"missingSkills":["SQL"],
                 "suggestedMilestones":[{"stage":"Stage 1: Foundations","learningOrder":1,"week":1,"title":"SQL",
                 "focusSkill":"SQL","relatedSubject":"DBMS","difficulty":"BEGINNER","estimatedHours":8,
                 "topics":["Joins"],"prerequisites":[],"whyImportant":"Core","tasks":["Practice"],"miniProject":"Schema"}],
                 "disclaimer":"Read-only"}
                """;
        assertEquals(1, service.suggestRoadmap(new RoadmapSuggestRequest(null, "Software Engineer", 8, false))
                .join().suggestedMilestones().size());
        assertEquals("/api/ai/roadmaps/suggest", capturedPath.get());

        // 5. Quiz generate & submit + Practice questions
        responseBody = """
                {"quizId":77,"source":"GEMINI_AI","cached":false,"model":"gemini-2.5-flash",
                 "topic":"Trees","difficulty":"INTERMEDIATE","academicLevel":"Semester 5","questionCount":1,
                 "status":"GENERATED","questions":[{"index":0,"question":"Height?","options":["1","log n","n","n^2"],
                 "difficulty":"INTERMEDIATE","questionCategory":"CONCEPTUAL"}]}
                """;
        var quiz = service.generateQuiz(new QuizGenerateRequest(1, null, "Trees", "MEDIUM", 1, false)).join();
        assertEquals(77L, quiz.quizId());
        assertEquals("/api/ai/quizzes/generate", capturedPath.get());

        responseBody = """
                {"quizId":77,"score":1,"maxScore":1,"percentage":100.0,"overallFeedback":"Great!",
                 "status":"SUBMITTED","submittedAt":"2026-12-28T06:00:00Z","results":[]}
                """;
        assertEquals(100.0, service.submitQuiz(77L, List.of(1)).join().percentage());
        assertEquals("/api/ai/quizzes/77/submit", capturedPath.get());

        responseBody = """
                {"source":"GEMINI_AI","cached":false,"aiAvailable":true,"model":"gemini-2.5-flash",
                 "topic":"Trees","academicLevel":"Semester 5","questions":[{"question":"Explain AVL",
                 "questionType":"CONCEPTUAL","difficulty":"MEDIUM","hints":["Balance"],"modelAnswer":"Rotations",
                 "keyPoints":["O(log n)"],"estimatedMinutes":10}]}
                """;
        assertEquals(1, service.generatePracticeQuestions(
                new PracticeQuestionsRequest(1, null, "Trees", "MEDIUM", "CONCEPTUAL", 1, false))
                .join().questions().size());
        assertEquals("/api/ai/practice-questions", capturedPath.get());

        // 6. Career Guidance & Skill Recommendations
        responseBody = """
                {"source":"DATABASE_PLUS_AI","cached":false,"aiAvailable":true,"model":"gemini-2.5-flash",
                 "careerName":"Software Engineer","academicLevel":"Semester 5","fitSummary":"Strong fit",
                 "recommendedCareerPaths":[{"careerName":"Software Engineer","matchReason":"Java"}],
                 "matchedSkills":["Java"],"missingSkills":["SQL"],"nextSteps":["Learn SQL"],
                 "recommendedProjects":["API"],"interviewFocusAreas":["DSA"]}
                """;
        assertEquals("Strong fit",
                service.getCareerGuidance(new CareerGuidanceRequest(1, "Tips?", false)).join().fitSummary());
        assertEquals("/api/ai/career-guidance", capturedPath.get());

        responseBody = """
                {"source":"DATABASE_PLUS_AI","cached":false,"aiAvailable":true,"model":"gemini-2.5-flash",
                 "careerName":"Software Engineer","recommendations":[],"summary":"Focus SQL"}
                """;
        assertEquals("Focus SQL",
                service.recommendSkills(new SkillRecommendationsRequest(1, false)).join().summary());
        assertEquals("/api/ai/recommendations/skills", capturedPath.get());

        // 7. Study Recommendations & Weekly Priorities
        responseBody = """
                {"source":"DATABASE_PLUS_AI","cached":false,"aiAvailable":true,"model":"gemini-2.5-flash",
                 "academicLevel":"Semester 5","currentOverallProgress":40.0,"pendingTasksCount":2,
                 "upcomingSchedulesCount":1,"recommendations":[],"weeklyPriorities":["Finish SQL"],
                 "pacingTips":["45m blocks"],"summary":"Stay consistent"}
                """;
        assertEquals(1, service.recommendStudyPlan(new StudyRecommendationsRequest(LocalDate.now(), false))
                .join().weeklyPriorities().size());
        assertEquals("/api/ai/recommendations/study", capturedPath.get());

        // 8. Assistant Chat & Conversations
        responseBody = """
                {"conversationId":12,"reply":"Hello student!","source":"DATABASE_PLUS_AI",
                 "model":"gemini-2.5-flash","promptTokens":10,"outputTokens":5}
                """;
        var chat = service.assistantChat(new AssistantChatRequest(null, "Hi", null, null, true)).join();
        assertEquals(12L, chat.conversationId());
        assertEquals("Hello student!", chat.reply());
        assertEquals("/api/ai/assistant/chat", capturedPath.get());
    }

    @Test
    void parsesProblemDetailErrorsCleanly() {
        AiApiService service = newService();
        status = 503;
        responseBody = """
                {"status":503,"detail":"Google Gemini AI is currently disabled or not configured on the backend."}
                """;

        CompletionException ex = assertThrows(
                CompletionException.class,
                () -> service.recommendStudyPlan(new StudyRecommendationsRequest(LocalDate.now(), false)).join()
        );
        assertTrue(AiApiService.userMessage(ex).contains("disabled"));
    }

    private AiApiService newService() {
        AuthSession session = new AuthSession(
                "token-123", 1L, "Test Student", "student@example.invalid",
                "STUDENT", Instant.now().plusSeconds(600)
        );
        return new AiApiService(
                session,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build(),
                URI.create("http://127.0.0.1:" + port + "/api/ai"),
                Duration.ofSeconds(5)
        );
    }
}
