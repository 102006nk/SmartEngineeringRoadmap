package com.smartengineering.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.smartengineering.backend.ai.client.GeminiClient;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiUnavailableException;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiUpstreamException;
import com.smartengineering.backend.ai.context.AiContextService;
import com.smartengineering.backend.ai.controller.AiControllerExceptionHandler;
import com.smartengineering.backend.ai.dao.AiUsageDAO;
import com.smartengineering.backend.ai.prompt.AiPromptBuilder;
import com.smartengineering.backend.ai.service.ResourceUrlVerifier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.net.URI;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "gemini.enabled=${GEMINI_ENABLED:false}",
                "gemini.api-key=${GEMINI_API_KEY:}",
                "GEMINI_ENABLED=false",
                "GEMINI_API_KEY=super-secret-never-expose"
        }
)
@Import(AiIntegrationTests.FakeGeminiConfiguration.class)
class AiIntegrationTests extends ApiIntegrationTestSupport {

    private static final Set<String> UNREACHABLE_RESOURCE_HOSTS = ConcurrentHashMap.newKeySet();
    private static final Set<String> UNREACHABLE_RESOURCE_URLS = ConcurrentHashMap.newKeySet();

    @Autowired
    private FakeGeminiClient fakeGeminiClient;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AiContextService aiContextService;

    @BeforeEach
    void resetFakeGemini() {
        fakeGeminiClient.reset();
        UNREACHABLE_RESOURCE_HOSTS.clear();
        UNREACHABLE_RESOURCE_URLS.clear();
    }

    @Test
    void statusEnforcesAuthAndNeverExposesApiKeyAndAdminIsBlockedFromStudentRoutes()
            throws Exception {
        assertEquals(401, send(null, "GET", "/api/ai/status", null).statusCode());
        assertEquals(401, send(null, "POST", "/api/ai/notes", "{\"subjectName\":\"DBMS\"}").statusCode());

        Account student = registerAccount();
        HttpResponse<String> statusResponse = send(student.token(), "GET", "/api/ai/status", null);
        assertEquals(200, statusResponse.statusCode());
        assertFalse(statusResponse.body().contains("super-secret-never-expose"));
        JsonNode statusJson = readJson(statusResponse.body());
        assertFalse(statusJson.path("enabled").asBoolean());
        assertTrue(statusJson.path("configured").asBoolean());
        assertFalse(statusJson.path("ready").asBoolean());
        assertEquals("gemini-3.5-flash-lite", statusJson.path("model").asText());
        assertEquals(15, statusJson.path("rateLimitPerMinute").asInt());

        // Create an ADMIN account and verify /api/ai/status is allowed while /api/ai/notes is 403.
        String adminEmail = "ai-admin-" + UUID.randomUUID() + "@example.invalid";
        jdbcTemplate.update(
                "INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, 'ADMIN')",
                "AI Admin", adminEmail, passwordEncoder.encode(TEST_PASSWORD)
        );
        HttpResponse<String> adminLogin = send(
                null, "POST", "/api/auth/login",
                "{\"email\":\"" + adminEmail + "\",\"password\":\"" + TEST_PASSWORD + "\"}"
        );
        assertEquals(200, adminLogin.statusCode());
        String adminToken = readJson(adminLogin.body()).path("accessToken").asText();
        try {
            assertEquals(200, send(adminToken, "GET", "/api/ai/status", null).statusCode());
            assertEquals(403, send(adminToken, "POST", "/api/ai/notes", "{\"subjectName\":\"DBMS\"}").statusCode());
        } finally {
            jdbcTemplate.update("DELETE FROM users WHERE email = ?", adminEmail);
        }
    }

    @Test
    void dbFirstFallbackWorksWhenGeminiIsDisabled() throws Exception {
        fakeGeminiClient.ready = false;
        Account student = registerAccount();
        long careerId = createCareer("AI Test Career " + UUID.randomUUID(), "Test career description");
        trackCareer(careerId);
        long resourceId = createResource("DB Verified Guide", "DOCUMENTATION", "https://example.invalid/db");
        trackResource(resourceId);

        // Resources return DB rows without calling Gemini.
        HttpResponse<String> resourcesResp = send(
                student.token(), "POST", "/api/ai/resources/recommend",
                "{\"topic\":\"DB Verified\",\"maxItems\":3}"
        );
        assertEquals(200, resourcesResp.statusCode());
        JsonNode resourcesJson = readJson(resourcesResp.body());
        assertEquals("DATABASE", resourcesJson.path("source").asText());
        assertFalse(resourcesJson.path("aiAvailable").asBoolean());
        assertTrue(resourcesJson.path("databaseResources").size() >= 1);
        assertEquals(0, resourcesJson.path("aiSuggestedResources").size());
        assertEquals(0, fakeGeminiClient.calls.size());

        // Notes return DB fallback when AI disabled.
        HttpResponse<String> notesResp = send(
                student.token(), "POST", "/api/ai/notes",
                "{\"subjectName\":\"Operating Systems\"}"
        );
        assertEquals(200, notesResp.statusCode());
        assertEquals("DATABASE", readJson(notesResp.body()).path("source").asText());

        // Advisory endpoints degrade gracefully to DATABASE.
        assertEquals(200, send(student.token(), "POST", "/api/ai/career-guidance",
                "{\"careerId\":" + careerId + "}").statusCode());
        assertEquals(200, send(student.token(), "POST", "/api/ai/recommendations/skills",
                "{\"careerId\":" + careerId + "}").statusCode());
        assertEquals(200, send(student.token(), "POST", "/api/ai/recommendations/study", "{}").statusCode());
        assertEquals(200, send(student.token(), "POST", "/api/ai/roadmaps/suggest",
                "{\"careerId\":" + careerId + "}").statusCode());

        // Pure-AI endpoints return 503 when Gemini is disabled.
        assertEquals(503, send(student.token(), "POST", "/api/ai/quizzes/generate",
                "{\"topic\":\"Normalization\",\"questionCount\":2}").statusCode());
        assertEquals(503, send(student.token(), "POST", "/api/ai/practice-questions",
                "{\"topic\":\"Deadlocks\",\"count\":2}").statusCode());
        assertEquals(503, send(student.token(), "POST", "/api/ai/assistant/chat",
                "{\"message\":\"Explain paging\"}").statusCode());
    }

    @Test
    void notesAndResourcesCacheCorrectlyAndNeverAutoInsertResources() throws Exception {
        fakeGeminiClient.ready = true;
        Account student = registerAccount();

        fakeGeminiClient.nextResponse = """
                {
                  "overview": "OS manages hardware and processes.",
                  "keyConcepts": ["Processes", "Threads", "Paging"],
                  "definitions": [
                    { "term": "Process", "definition": "A program in execution with its own address space." }
                  ],
                  "explanations": ["The OS scheduler shares CPU time across runnable processes."],
                  "examples": [
                    { "title": "Round-Robin Scheduling", "explanation": "Each process runs for a fixed time quantum." }
                  ],
                  "formulasOrCode": ["TAT = CT - AT"],
                  "examPoints": ["Compare paging vs segmentation"],
                  "summary": "Core OS summary."
                }
                """;
        String uniqueSubject = "OS Cache Test " + UUID.randomUUID();
        HttpResponse<String> first = send(
                student.token(), "POST", "/api/ai/notes",
                "{\"subjectName\":\"" + uniqueSubject + "\",\"depth\":\"STANDARD\"}"
        );
        assertEquals(200, first.statusCode());
        JsonNode firstJson = readJson(first.body());
        assertFalse(firstJson.path("cached").asBoolean());
        assertEquals("General undergraduate engineering", firstJson.path("academicLevel").asText());
        assertEquals(1, firstJson.path("definitions").size());
        assertEquals("Process", firstJson.path("definitions").get(0).path("term").asText());
        assertEquals(1, firstJson.path("explanations").size());
        assertEquals(1, firstJson.path("examples").size());
        assertEquals(1, fakeGeminiClient.calls.size());

        // Second identical call serves from cache without calling Gemini again.
        HttpResponse<String> second = send(
                student.token(), "POST", "/api/ai/notes",
                "{\"subjectName\":\"" + uniqueSubject + "\",\"depth\":\"STANDARD\"}"
        );
        assertEquals(200, second.statusCode());
        JsonNode secondJson = readJson(second.body());
        assertTrue(secondJson.path("cached").asBoolean());
        assertEquals("AI_CACHE", secondJson.path("source").asText());
        assertEquals(1, secondJson.path("definitions").size());
        assertEquals(1, fakeGeminiClient.calls.size());

        // refresh=true bypasses cache and calls Gemini again.
        HttpResponse<String> refreshed = send(
                student.token(), "POST", "/api/ai/notes",
                "{\"subjectName\":\"" + uniqueSubject + "\",\"depth\":\"STANDARD\",\"refresh\":true}"
        );
        assertEquals(200, refreshed.statusCode());
        assertFalse(readJson(refreshed.body()).path("cached").asBoolean());
        assertEquals(2, fakeGeminiClient.calls.size());

        // Resource fallback marks AI suggestions unverified and does not insert into learning_resources.
        Integer beforeCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM learning_resources", Integer.class);
        fakeGeminiClient.nextResponse = """
                {
                  "resources": [
                    {
                      "title": "MIT OCW OS",
                      "type": "COURSE",
                      "url": "https://ocw.mit.edu/courses/6-1810-operating-system-engineering-fall-2023/",
                      "description": "Free OS course.",
                      "difficulty": "INTERMEDIATE",
                      "relevance": "Covers core operating system concepts."
                    }
                  ]
                }
                """;
        String uniqueTopic = "ZetaQuantumUnique" + UUID.randomUUID();
        HttpResponse<String> resResp = send(
                student.token(), "POST", "/api/ai/resources/recommend",
                "{\"topic\":\"" + uniqueTopic + "\",\"maxItems\":2}"
        );
        assertEquals(200, resResp.statusCode());
        JsonNode aiItem = readJson(resResp.body()).path("aiSuggestedResources").get(0);
        assertFalse(aiItem.path("isVerified").asBoolean());
        assertEquals("GEMINI_AI", aiItem.path("source").asText());
        assertEquals("Covers core operating system concepts.", aiItem.path("relevance").asText());
        Integer afterCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM learning_resources", Integer.class);
        assertEquals(beforeCount, afterCount);
    }

    @Test
    void resourceSuggestionsCoverPlatformsAndSeparateContentFromUrlVerification()
            throws Exception {
        fakeGeminiClient.ready = true;
        Account student = registerAccount();
        fakeGeminiClient.nextResponse = """
                {
                  "resources": [
                    {
                      "title": "Array algorithms video",
                      "type": "VIDEO",
                      "platform": "YOUTUBE",
                      "url": "https://www.youtube.com/watch?v=8hly31xKli0",
                      "description": "A walkthrough of array algorithms.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 45,
                      "relevance": "Introduces the requested array topic."
                    },
                    {
                      "title": "Two Sum",
                      "type": "CODING_CHALLENGE",
                      "platform": "LEETCODE",
                      "url": "https://leetcode.com/problems/two-sum/",
                      "description": "Practice a foundational array problem.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 30,
                      "relevance": "Direct practice."
                    },
                    {
                      "title": "Array DS challenge",
                      "type": "CODING_CHALLENGE",
                      "platform": "HACKERRANK",
                      "url": "https://www.hackerrank.com/challenges/arrays-ds/problem",
                      "description": "Solve an array data structures challenge.",
                      "difficulty": "INTERMEDIATE",
                      "estimatedMinutes": 35,
                      "relevance": "Applies array operations."
                    },
                    {
                      "title": "Array data structure guide",
                      "type": "TUTORIAL",
                      "platform": "GEEKSFORGEEKS",
                      "url": "https://www.geeksforgeeks.org/dsa/array-data-structure/",
                      "description": "Review array operations and complexity.",
                      "difficulty": "INTERMEDIATE",
                      "estimatedMinutes": 25,
                      "relevance": "Explains array fundamentals."
                    },
                    {
                      "title": "Algorithms course",
                      "type": "COURSE",
                      "platform": "COURSERA",
                      "url": "https://www.coursera.org/learn/algorithms-part1",
                      "description": "A structured algorithms course.",
                      "difficulty": "ADVANCED",
                      "estimatedMinutes": 90,
                      "relevance": "Builds deeper algorithmic skills."
                    },
                    {
                      "title": "Algorithm lecture notes",
                      "type": "PDF",
                      "platform": "PDF_NOTES",
                      "url": "https://ocw.mit.edu/courses/6-006-introduction-to-algorithms-spring-2020/477c78e0af2df61fa205bcc6cb613ceb_MIT6_006S20_lec1.pdf",
                      "description": "Lecture notes covering algorithm analysis.",
                      "difficulty": "ADVANCED",
                      "estimatedMinutes": 40,
                      "relevance": "Supports advanced study."
                    }
                  ]
                }
                """;

        HttpResponse<String> response = send(
                student.token(),
                "POST",
                "/api/ai/resources/recommend",
                "{\"topic\":\"Array algorithms " + UUID.randomUUID() + "\",\"maxItems\":6}"
        );

        assertEquals(200, response.statusCode());
        JsonNode resources = readJson(response.body()).path("aiSuggestedResources");
        assertEquals(6, resources.size());
        assertTrue(resources.findValuesAsText("platform").containsAll(
                List.of("YOUTUBE", "LEETCODE", "HACKERRANK", "GEEKSFORGEEKS", "COURSERA")));
        assertTrue(resources.findValuesAsText("source").contains("PLATFORM_FALLBACK"));
        for (JsonNode resource : resources) {
            assertFalse(resource.path("isVerified").asBoolean());
            assertTrue(resource.path("urlValidated").asBoolean());
            assertTrue(resource.path("urlVerified").asBoolean());
            if (!"PLATFORM_FALLBACK".equals(resource.path("source").asText())) {
                assertTrue(resource.path("estimatedMinutes").asInt() > 0);
            }
            assertTrue(resource.path("url").asText().startsWith("https://"));
        }
        String prompt = fakeGeminiClient.calls.get(0).turns().get(0).text();
        assertTrue(prompt.contains("specifically relevant to the requested topic"));
        assertTrue(prompt.contains("Never invent course names"));
        assertTrue(prompt.contains("FREECODECAMP"));

        fakeGeminiClient.nextResponse = """
                {
                  "resources": [
                    {
                      "title": "Beginner array lesson",
                      "type": "VIDEO",
                      "url": "https://www.youtube.com/watch?v=8hly31xKli0",
                      "description": "Beginner lesson.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 20,
                      "relevance": "Introductory."
                    },
                    {
                      "title": "Advanced array challenge",
                      "type": "CODING_CHALLENGE",
                      "url": "https://leetcode.com/problems/two-sum/",
                      "description": "Advanced challenge.",
                      "difficulty": "ADVANCED",
                      "estimatedMinutes": 40,
                      "relevance": "Advanced practice."
                    }
                  ]
                }
                """;
        HttpResponse<String> difficultyFiltered = send(
                student.token(),
                "POST",
                "/api/ai/resources/recommend",
                "{\"topic\":\"Beginner Arrays " + UUID.randomUUID()
                        + "\",\"difficulty\":\"BEGINNER\",\"maxItems\":3}"
        );
        assertEquals(200, difficultyFiltered.statusCode());
        JsonNode filteredItems = readJson(difficultyFiltered.body()).path("aiSuggestedResources");
        assertEquals(3, filteredItems.size());
        assertTrue(filteredItems.findValuesAsText("difficulty").stream()
                .allMatch("BEGINNER"::equals));
        assertTrue(fakeGeminiClient.calls.get(1).turns().get(0).text().contains("every recommendation must match"));

        HttpResponse<String> typeFiltered = send(
                student.token(),
                "POST",
                "/api/ai/resources/recommend",
                "{\"topic\":\"Coding Arrays " + UUID.randomUUID()
                        + "\",\"type\":\"CODING_CHALLENGE\",\"maxItems\":3}"
        );
        assertEquals(200, typeFiltered.statusCode());
        JsonNode typedItems = readJson(typeFiltered.body()).path("aiSuggestedResources");
        assertTrue(typedItems.size() >= 1);
        assertTrue(typedItems.findValuesAsText("type").stream()
                .allMatch(type -> Set.of("CODING_CHALLENGE", "EXERCISE").contains(type)));
        assertTrue(fakeGeminiClient.calls.get(2).turns().get(0).text()
                .contains("every Learn item must match it exactly"));
        String schema = fakeGeminiClient.calls.get(2).responseSchema().toString();
        assertTrue(schema.contains("W3SCHOOLS"));
        assertTrue(schema.contains("MDN_WEB_DOCS"));
        assertTrue(schema.contains("EDX"));
        assertTrue(schema.contains("LEETCODE"));
        assertTrue(schema.contains("HACKERRANK"));
        assertTrue(schema.contains("CODEWARS"));
        assertTrue(schema.contains("EXERCISM"));
        assertTrue(schema.contains("GEEKSFORGEEKS"));
        assertTrue(schema.contains("FREECODECAMP"));
    }

    @Test
    void suggestionsRecognizeW3SchoolsMdnAndEdxPlatforms() throws Exception {
        fakeGeminiClient.ready = true;
        Account student = registerAccount();
        fakeGeminiClient.nextResponse = """
                {
                  "resources": [
                    {
                      "title": "HTML Tutorial",
                      "type": "TUTORIAL",
                      "platform": "W3SCHOOLS",
                      "url": "https://www.w3schools.com/html/",
                      "description": "Learn HTML markup and page structure.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 45,
                      "relevance": "Builds foundational web development skills."
                    },
                    {
                      "title": "HTML Elements Reference",
                      "type": "DOCUMENTATION",
                      "platform": "MDN_WEB_DOCS",
                      "url": "https://developer.mozilla.org/en-US/docs/Web/HTML/Element",
                      "description": "Reference for standard HTML elements.",
                      "difficulty": "INTERMEDIATE",
                      "estimatedMinutes": 20,
                      "relevance": "Provides authoritative element usage details."
                    },
                    {
                      "title": "Web Development Course",
                      "type": "COURSE",
                      "platform": "EDX",
                      "url": "https://www.edx.org/learn/web-development",
                      "description": "Structured introduction to web development.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 90,
                      "relevance": "Connects HTML with broader web development concepts."
                    }
                  ]
                }
                """;

        HttpResponse<String> response = send(
                student.token(),
                "POST",
                "/api/ai/resources/recommend",
                "{\"topic\":\"Web Development " + UUID.randomUUID() + "\",\"maxItems\":8}"
        );

        assertEquals(200, response.statusCode());
        JsonNode resources = readJson(response.body()).path("aiSuggestedResources");
        assertTrue(resources.findValuesAsText("platform")
                .containsAll(List.of("W3SCHOOLS", "MDN_WEB_DOCS", "EDX")));
        assertTrue(resources.findValuesAsText("source").contains("PLATFORM_FALLBACK"));
        for (JsonNode resource : resources) {
            assertTrue(resource.path("urlValidated").asBoolean());
            assertTrue(resource.path("urlVerified").asBoolean());
        }
    }

    @Test
    void practicePlatformsRemainWhenLearnResourceTypeIsFiltered() throws Exception {
        fakeGeminiClient.ready = true;
        Account student = registerAccount();
        fakeGeminiClient.nextResponse = """
                {
                  "resources": [
                    {
                      "title": "Java algorithm lecture",
                      "type": "VIDEO",
                      "url": "https://www.youtube.com/watch?v=8hly31xKli0",
                      "description": "A Java-specific algorithm tutorial.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 25,
                      "relevance": "Explains Java implementation of algorithms."
                    },
                    {
                      "title": "Java language specification",
                      "type": "BOOK",
                      "url": "https://openstax.org/books/introductory-programming/pages/1-introduction",
                      "description": "The official Java language specification.",
                      "difficulty": "ADVANCED",
                      "estimatedMinutes": 120,
                      "relevance": "Provides authoritative details about Java."
                    },
                    {
                      "title": "Java lecture notes",
                      "type": "PDF",
                      "url": "https://ocw.mit.edu/courses/6-006-introduction-to-algorithms-spring-2020/477c78e0af2df61fa205bcc6cb613ceb_MIT6_006S20_lec1.pdf",
                      "description": "Lecture notes for studying algorithms.",
                      "difficulty": "INTERMEDIATE",
                      "estimatedMinutes": 40,
                      "relevance": "Supports understanding of Java algorithm topics."
                    },
                    {
                      "title": "Two Sum",
                      "type": "CODING_CHALLENGE",
                      "url": "https://leetcode.com/problems/two-sum/",
                      "description": "Practice implementing a Java array solution.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 30,
                      "relevance": "Exercises Java arrays and hash maps."
                    },
                    {
                      "title": "Java practice exercises",
                      "type": "CODING_CHALLENGE",
                      "url": "https://www.hackerrank.com/domains/java",
                      "description": "Solve Java programming exercises.",
                      "difficulty": "INTERMEDIATE",
                      "estimatedMinutes": 45,
                      "relevance": "Builds Java fluency with incremental challenges."
                    },
                    {
                      "title": "Java kata",
                      "type": "CODING_CHALLENGE",
                      "url": "https://www.codewars.com/kata/55c45be3b2079eccff00010f",
                      "description": "Practice a Java coding kata.",
                      "difficulty": "INTERMEDIATE",
                      "estimatedMinutes": 30,
                      "relevance": "Applies Java syntax in a short challenge."
                    },
                    {
                      "title": "Java exercises track",
                      "type": "EXERCISE",
                      "url": "https://exercism.org/tracks/java",
                      "description": "Work through Java programming exercises.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 35,
                      "relevance": "Develops Java skills through focused exercises."
                    },
                    {
                      "title": "Java exercises on GeeksforGeeks",
                      "type": "EXERCISE",
                      "url": "https://www.geeksforgeeks.org/problems/array-search/1",
                      "description": "Solve Java programming exercises.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 35,
                      "relevance": "Develops Java coding skills."
                    },
                    {
                      "title": "Java practice on freeCodeCamp",
                      "type": "CODING_CHALLENGE",
                      "url": "https://www.freecodecamp.org/learn/javascript-algorithms-and-data-structures/",
                      "description": "Practice programming fundamentals with JavaScript.",
                      "difficulty": "INTERMEDIATE",
                      "estimatedMinutes": 35,
                      "relevance": "Builds problem-solving skills relevant to programming."
                    }
                  ]
                }
                """;

        for (String resourceType : List.of("PDF", "BOOK", "VIDEO")) {
            HttpResponse<String> response = send(
                    student.token(),
                    "POST",
                    "/api/ai/resources/recommend",
                    "{\"topic\":\"Programming practice " + UUID.randomUUID() + "\",\"type\":\"" + resourceType
                            + "\",\"maxItems\":9,\"refresh\":true}"
            );
            assertEquals(200, response.statusCode());
            JsonNode recommendations = readJson(response.body()).path("aiSuggestedResources");
            assertTrue(recommendations.findValuesAsText("platform")
                    .containsAll(List.of(
                            "LEETCODE", "HACKERRANK", "CODEWARS", "EXERCISM",
                            "GEEKSFORGEEKS", "FREECODECAMP"
                    )));
            assertTrue(recommendations.findValuesAsText("category").stream()
                    .filter("CODING_PRACTICE"::equals).count() >= 6);
            assertTrue(recommendations.findValuesAsText("type").stream()
                    .filter(resourceType::equals).count() >= 1);
            assertTrue(recommendations.findValuesAsText("type").stream()
                    .anyMatch("CODING_CHALLENGE"::equals));
        }
    }

    @Test
    void resourceCategoriesKeepSafeExternalPdfAndBookLinksUnverified() throws Exception {
        fakeGeminiClient.ready = true;
        Account student = registerAccount();
        UNREACHABLE_RESOURCE_HOSTS.add("openstax.org");
        UNREACHABLE_RESOURCE_HOSTS.add("math.mit.edu");
        fakeGeminiClient.nextResponse = """
                {
                  "resources": [
                    {
                      "title": "Java video tutorial",
                      "type": "VIDEO",
                      "platform": "YOUTUBE",
                      "url": "https://www.youtube.com/watch?v=8hly31xKli0",
                      "description": "Learn Java programming.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 25,
                      "relevance": "Introduces Java."
                    },
                    {
                      "title": "Java study notes",
                      "type": "PDF",
                      "platform": "PDF_NOTES",
                      "url": "https://math.mit.edu/~example/java-notes.pdf",
                      "description": "Java study notes in PDF format.",
                      "difficulty": "INTERMEDIATE",
                      "estimatedMinutes": 30,
                      "relevance": "Provides Java notes."
                    },
                    {
                      "title": "OpenStax Java programming book",
                      "type": "BOOK",
                      "platform": "OTHER",
                      "url": "https://openstax.org/books/introductory-programming/pages/1-introduction",
                      "description": "An online book for programming study.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 90,
                      "relevance": "Supports Java study."
                    },
                    {
                      "title": "Java documentation",
                      "type": "DOCUMENTATION",
                      "platform": "OFFICIAL_DOCUMENTATION",
                      "url": "https://docs.oracle.com/en/java/",
                      "description": "Official Java documentation.",
                      "difficulty": "ADVANCED",
                      "estimatedMinutes": 30,
                      "relevance": "Authoritative Java reference."
                    },
                    {
                      "title": "Java course",
                      "type": "COURSE",
                      "platform": "COURSERA",
                      "url": "https://www.coursera.org/learn/java-programming",
                      "description": "A course on Java programming.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 60,
                      "relevance": "Structured Java learning."
                    },
                    {
                      "title": "Java coding practice",
                      "type": "CODING_CHALLENGE",
                      "platform": "LEETCODE",
                      "url": "https://leetcode.com/problems/two-sum/",
                      "description": "Solve a Java coding problem.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 30,
                      "relevance": "Practices Java."
                    }
                  ]
                }
                """;

        HttpResponse<String> response = send(
                student.token(),
                "POST",
                "/api/ai/resources/recommend",
                "{\"topic\":\"Java " + UUID.randomUUID() + "\",\"maxItems\":10,\"refresh\":true}"
        );

        assertEquals(200, response.statusCode());
        JsonNode resources = readJson(response.body()).path("aiSuggestedResources");
        assertTrue(resources.findValuesAsText("category").containsAll(List.of(
                "VIDEO_TUTORIALS", "PDF_STUDY_NOTES", "BOOKS",
                "OFFICIAL_DOCUMENTATION", "ONLINE_COURSES", "CODING_PRACTICE"
        )), resources.toString());
        assertTrue(resources.findValuesAsText("source").contains("PLATFORM_FALLBACK"));
        assertFalse(resources.findValuesAsText("source").isEmpty());
        JsonNode pdf = resources.get(1);
        JsonNode book = resources.get(2);
        assertTrue(pdf.path("urlValidated").asBoolean());
        assertFalse(pdf.path("urlReachabilityChecked").asBoolean());
        assertFalse(pdf.path("urlVerified").asBoolean());
        assertTrue(book.path("urlValidated").asBoolean());
        assertFalse(book.path("urlReachabilityChecked").asBoolean());
        assertFalse(book.path("urlVerified").asBoolean());
        assertFalse(book.path("isVerified").asBoolean());
        assertTrue(resources.get(0).path("urlReachabilityChecked").asBoolean());
        assertTrue(resources.get(0).path("urlVerified").asBoolean());

        for (String type : List.of("PDF", "BOOK")) {
            HttpResponse<String> filtered = send(
                    student.token(),
                    "POST",
                    "/api/ai/resources/recommend",
                    "{\"topic\":\"Java " + UUID.randomUUID() + "\",\"type\":\"" + type
                            + "\",\"maxItems\":8,\"refresh\":true}"
            );
            assertEquals(200, filtered.statusCode());
            JsonNode filteredResources = readJson(filtered.body()).path("aiSuggestedResources");
            assertTrue(filteredResources.findValuesAsText("category")
                    .contains(type.equals("PDF") ? "PDF_STUDY_NOTES" : "BOOKS"));
            assertTrue(filteredResources.findValuesAsText("category").contains("CODING_PRACTICE"));
        }
    }

    @Test
    void rejectsPdfPagesThatAreNotPdfFilesOrTrustedPdfSearchResults() throws Exception {
        fakeGeminiClient.ready = true;
        fakeGeminiClient.nextResponse = """
                {
                  "resources": [{
                    "title": "Unverified Java PDF",
                    "type": "PDF",
                    "platform": "MIT_OCW",
                    "url": "https://ocw.mit.edu/courses/6-006/",
                    "description": "A course page mislabeled as a PDF.",
                    "difficulty": "BEGINNER",
                    "estimatedMinutes": 30,
                    "relevance": "Claims to be a Java PDF."
                  }]
                }
                """;
        Account student = registerAccount();

        HttpResponse<String> response = send(
                student.token(),
                "POST",
                "/api/ai/resources/recommend",
                "{\"topic\":\"Java arrays " + UUID.randomUUID()
                        + "\",\"type\":\"PDF\",\"maxItems\":6,\"refresh\":true}"
        );

        assertEquals(200, response.statusCode());
        JsonNode resources = readJson(response.body()).path("aiSuggestedResources");
        assertFalse(resources.findValuesAsText("title").contains("Unverified Java PDF"));
        List<String> pdfUrls = new ArrayList<>();
        for (JsonNode resource : resources) {
            if ("PDF".equals(resource.path("type").asText())) {
                pdfUrls.add(resource.path("url").asText());
            }
        }
        assertFalse(pdfUrls.isEmpty());
        assertTrue(pdfUrls.stream().allMatch(url ->
                url.toLowerCase().contains(".pdf")
                        || (url.startsWith("https://ocw.mit.edu/search/")
                                && url.contains("q="))));
    }

    @Test
    void distinguishesCheckedButUnreachableResourceUrlsFromUnverifiedContent()
            throws Exception {
        fakeGeminiClient.ready = true;
        Account student = registerAccount();
        String url = "https://www.youtube.com/watch?v=unreachable123";
        UNREACHABLE_RESOURCE_URLS.add(url);
        fakeGeminiClient.nextResponse = """
                {
                  "resources": [{
                    "title": "Java video resource",
                    "type": "VIDEO",
                    "url": "%s",
                    "description": "A Java lesson.",
                    "difficulty": "BEGINNER",
                    "estimatedMinutes": 20,
                    "relevance": "Teaches Java."
                  }]
                }
                """.formatted(url);

        HttpResponse<String> response = send(
                student.token(),
                "POST",
                "/api/ai/resources/recommend",
                "{\"topic\":\"Java " + UUID.randomUUID()
                        + "\",\"type\":\"VIDEO\",\"maxItems\":4,\"refresh\":true}"
        );

        assertEquals(200, response.statusCode());
        JsonNode resource = readJson(response.body()).path("aiSuggestedResources").get(0);
        assertEquals(url, resource.path("url").asText());
        assertTrue(resource.path("urlReachabilityChecked").asBoolean());
        assertFalse(resource.path("urlVerified").asBoolean());
        assertFalse(resource.path("isVerified").asBoolean());
        assertEquals("GEMINI_AI", resource.path("source").asText());
    }

    @Test
    void programmingTopicExamplesKeepTopicSpecificPracticeSuggestions() throws Exception {
        fakeGeminiClient.ready = true;
        Account student = registerAccount();
        List<String> topics = List.of("Java", "Python", "SQL", "Data Structures and Algorithms");
        List<String> urls = List.of(
                "https://exercism.org/tracks/java",
                "https://exercism.org/tracks/python",
                "https://www.hackerrank.com/domains/sql",
                "https://leetcode.com/tag/array/"
        );
        List<String> platforms = List.of("EXERCISM", "EXERCISM", "HACKERRANK", "LEETCODE");

        for (int i = 0; i < topics.size(); i++) {
            String topic = topics.get(i);
            fakeGeminiClient.nextResponse = """
                    {
                      "resources": [{
                        "title": "%s coding practice",
                        "type": "CODING_CHALLENGE",
                        "url": "%s",
                        "description": "Practice %s exercises.",
                        "difficulty": "INTERMEDIATE",
                        "estimatedMinutes": 30,
                        "relevance": "Direct practice for %s."
                      }]
                    }
                    """.formatted(topic, urls.get(i), topic, topic);
            HttpResponse<String> response = send(
                    student.token(),
                    "POST",
                    "/api/ai/resources/recommend",
                    "{\"topic\":\"" + topic + " " + UUID.randomUUID()
                            + "\",\"maxItems\":3,\"refresh\":true}"
            );

            assertEquals(200, response.statusCode());
            JsonNode resources = readJson(response.body()).path("aiSuggestedResources");
            assertEquals(3, resources.size());
            assertEquals(platforms.get(i), resources.get(0).path("platform").asText());
            assertEquals("GEMINI_AI", resources.get(0).path("source").asText());
            assertTrue(resources.findValuesAsText("source").contains("PLATFORM_FALLBACK"));
            assertTrue(resources.findValuesAsText("category").stream()
                    .allMatch("CODING_PRACTICE"::equals));
            assertTrue(fakeGeminiClient.calls.get(i).turns().get(0).text()
                    .contains("Programming topic: yes"));
            assertTrue(fakeGeminiClient.calls.get(i).turns().get(0).text()
                    .contains("Topic: " + topic));
        }
    }

    @Test
    void platformFallbacksStayTopicRelevantAndPracticeSurvivesLearningTypeFilters()
            throws Exception {
        fakeGeminiClient.ready = true;
        fakeGeminiClient.nextResponse = "{\"resources\":[]}";
        Account student = registerAccount();
        List<String> topics = List.of("Java", "Python", "SQL", "Data Structures and Algorithms");
        List<String> filters = List.of("PDF", "COURSE", "TUTORIAL", "TUTORIAL");

        for (int i = 0; i < topics.size(); i++) {
            String topic = topics.get(i);
            HttpResponse<String> response = send(
                    student.token(),
                    "POST",
                    "/api/ai/resources/recommend",
                    "{\"topic\":\"" + topic + "\",\"type\":\"" + filters.get(i)
                            + "\",\"maxItems\":6,\"refresh\":true}"
            );

            assertEquals(200, response.statusCode());
            JsonNode resources = readJson(response.body()).path("aiSuggestedResources");
            assertFalse(resources.isEmpty());
            assertTrue(resources.findValuesAsText("category").contains("CODING_PRACTICE"));
            assertTrue(resources.findValuesAsText("source").stream()
                    .allMatch("PLATFORM_FALLBACK"::equals));
            assertTrue(resources.findValuesAsText("isVerified").stream()
                    .allMatch(value -> "false".equals(value)));
            assertTrue(resources.findValuesAsText("url").stream()
                    .allMatch(url -> url.startsWith("https://")));
            assertTrue(resources.findValuesAsText("title").stream()
                    .allMatch(title -> title.toLowerCase().contains(topic.toLowerCase())));
            assertTrue(resources.findValuesAsText("relevance").stream()
                    .allMatch(relevance -> relevance.toLowerCase().contains(topic.toLowerCase())));

            if ("Python".equals(topic)) {
                assertTrue(resources.findValuesAsText("platform").contains("FREECODECAMP"));
                assertTrue(resources.findValuesAsText("category").contains("ONLINE_COURSES"));
            }
            if ("SQL".equals(topic)) {
                assertTrue(resources.findValuesAsText("category").contains("TUTORIALS"));
            }
        }
    }

    @Test
    void resourceRecommendationsRejectHomepagesWrongPlatformTypesAndCanonicalDuplicates()
            throws Exception {
        fakeGeminiClient.ready = true;
        Account student = registerAccount();
        fakeGeminiClient.nextResponse = """
                {
                  "resources": [
                    {
                      "title": "Java video homepage",
                      "type": "VIDEO",
                      "url": "https://www.youtube.com/",
                      "description": "A generic video platform homepage.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 20,
                      "relevance": "Not a direct Java resource."
                    },
                    {
                      "title": "Invalid Coursera coding challenge",
                      "type": "CODING_CHALLENGE",
                      "url": "https://www.coursera.org/learn/java-programming",
                      "description": "A course URL mislabeled as a coding challenge.",
                      "difficulty": "INTERMEDIATE",
                      "estimatedMinutes": 30,
                      "relevance": "The platform does not host this resource type."
                    },
                    {
                      "title": "Java programming video",
                      "type": "VIDEO",
                      "url": "https://www.youtube.com/watch?v=java101",
                      "description": "A Java programming tutorial.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 30,
                      "relevance": "Teaches Java fundamentals."
                    },
                    {
                      "title": "Same Java video with tracking",
                      "type": "VIDEO",
                      "url": "https://www.youtube.com/watch?v=java101&utm_source=mail",
                      "description": "The same Java programming tutorial.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 30,
                      "relevance": "Duplicate of the Java video."
                    },
                    {
                      "title": "Java Two Sum problem",
                      "type": "CODING_CHALLENGE",
                      "url": "https://leetcode.com/problems/two-sum/",
                      "description": "Solve Two Sum using Java.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 30,
                      "relevance": "Practices Java arrays and hash maps."
                    },
                    {
                      "title": "LeetCode homepage",
                      "type": "CODING_CHALLENGE",
                      "url": "https://leetcode.com/",
                      "description": "Generic practice homepage.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 10,
                      "relevance": "Not a direct topic-specific problem."
                    },
                    {
                      "title": "Insecure Java video",
                      "type": "VIDEO",
                      "url": "http://www.youtube.com/watch?v=insecure123",
                      "description": "An insecure HTTP link.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 10,
                      "relevance": "Must be rejected because it is not HTTPS."
                    }
                  ]
                }
                """;

        HttpResponse<String> response = send(
                student.token(),
                "POST",
                "/api/ai/resources/recommend",
                "{\"topic\":\"Java " + UUID.randomUUID()
                        + "\",\"type\":\"VIDEO\",\"maxItems\":8,\"refresh\":true}"
        );

        assertEquals(200, response.statusCode());
        JsonNode resources = readJson(response.body()).path("aiSuggestedResources");
        assertTrue(resources.size() >= 3);
        assertTrue(resources.findValuesAsText("platform").containsAll(List.of("YOUTUBE", "LEETCODE")));
        assertTrue(resources.findValuesAsText("url")
                .contains("https://www.youtube.com/watch?v=java101"));
        assertTrue(resources.findValuesAsText("url")
                .contains("https://leetcode.com/problems/two-sum/"));
        assertFalse(resources.findValuesAsText("title").contains("Insecure Java video"));
        assertTrue(resources.findValuesAsText("source").contains("PLATFORM_FALLBACK"));
    }

    @Test
    void insufficientGeminiResourcesUseClearlyLabeledPlatformFallbacks()
            throws Exception {
        fakeGeminiClient.ready = true;
        Account student = registerAccount();
        fakeGeminiClient.nextResponse = """
                {
                  "resources": [
                    {
                      "title": "YouTube homepage",
                      "type": "VIDEO",
                      "url": "https://www.youtube.com/",
                      "description": "Homepage.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 20,
                      "relevance": "Generic."
                    },
                    {
                      "title": "Incorrect course platform type",
                      "type": "CODING_CHALLENGE",
                      "url": "https://www.coursera.org/learn/java-programming",
                      "description": "Mismatched resource type.",
                      "difficulty": "INTERMEDIATE",
                      "estimatedMinutes": 30,
                      "relevance": "Not a hosted coding challenge."
                    }
                  ]
                }
                """;

        HttpResponse<String> response = send(
                student.token(),
                "POST",
                "/api/ai/resources/recommend",
                "{\"topic\":\"Java " + UUID.randomUUID() + "\",\"maxItems\":5,\"refresh\":true}"
        );

        assertEquals(200, response.statusCode());
        JsonNode result = readJson(response.body());
        assertTrue(result.path("databaseResources").isEmpty());
        JsonNode resources = result.path("aiSuggestedResources");
        assertFalse(resources.isEmpty());
        assertTrue(resources.findValuesAsText("source").stream()
                .allMatch("PLATFORM_FALLBACK"::equals));
        assertTrue(resources.findValuesAsText("category").contains("CODING_PRACTICE"));
        assertTrue(resources.findValuesAsText("url").stream()
                .allMatch(url -> url.startsWith("https://")));
        assertTrue(resources.findValuesAsText("isVerified").stream()
                .allMatch(value -> "false".equals(value)));
        assertTrue(result.path("disclaimer").asText().contains("Platform Fallback"));
    }

    @Test
    void missingResourceCategoriesReceiveTopicScopedUnverifiedPlatformFallbacks()
            throws Exception {
        fakeGeminiClient.ready = true;
        fakeGeminiClient.nextResponse = "{\"resources\":[]}";
        Account student = registerAccount();
        String topic = "Java arrays " + UUID.randomUUID();

        HttpResponse<String> response = send(
                student.token(),
                "POST",
                "/api/ai/resources/recommend",
                "{\"topic\":\"" + topic + "\",\"difficulty\":\"BEGINNER\","
                        + "\"maxItems\":8,\"refresh\":true}"
        );

        assertEquals(200, response.statusCode());
        JsonNode resources = readJson(response.body()).path("aiSuggestedResources");
        assertTrue(resources.findValuesAsText("category").containsAll(List.of(
                "VIDEO_TUTORIALS", "PDF_STUDY_NOTES", "BOOKS",
                "OFFICIAL_DOCUMENTATION", "ONLINE_COURSES", "CODING_PRACTICE"
        )));
        assertTrue(resources.findValuesAsText("source").stream()
                .allMatch("PLATFORM_FALLBACK"::equals));
        assertTrue(resources.findValuesAsText("title").stream()
                .allMatch(title -> title.toLowerCase().contains(topic.toLowerCase())));
        assertTrue(resources.findValuesAsText("url").stream()
                .allMatch(url -> url.startsWith("https://")));
        assertTrue(resources.findValuesAsText("url").stream()
                .anyMatch(url -> url.startsWith("https://ocw.mit.edu/search/?q=")));
        assertTrue(resources.findValuesAsText("url").stream()
                .anyMatch(url -> url.startsWith("https://books.google.com/books?q=")));
        assertTrue(resources.findValuesAsText("difficulty").stream()
                .allMatch("BEGINNER"::equals));
        assertTrue(resources.findValuesAsText("isVerified").stream()
                .allMatch(value -> "false".equals(value)));
        Set<String> uniqueUrls = resources.findValuesAsText("url").stream()
                .collect(java.util.stream.Collectors.toSet());
        assertEquals(resources.size(), uniqueUrls.size());
    }

    @Test
    void fallbackCategoriesReplaceRedundantGeminiItemsWithinTheResultLimit()
            throws Exception {
        fakeGeminiClient.ready = true;
        Account student = registerAccount();
        String topic = "Java arrays " + UUID.randomUUID();
        fakeGeminiClient.nextResponse = "{\"resources\":["
                + java.util.stream.IntStream.range(0, 6)
                        .mapToObj(index -> """
                                {
                                  "title": "%s video %d",
                                  "type": "VIDEO",
                                  "url": "https://www.youtube.com/watch?v=balancing%d",
                                  "description": "A Java arrays video.",
                                  "difficulty": "BEGINNER",
                                  "estimatedMinutes": 20,
                                  "relevance": "Teaches Java array concepts."
                                }
                                """.formatted(topic, index, index))
                        .collect(java.util.stream.Collectors.joining(","))
                + "]}";

        HttpResponse<String> response = send(
                student.token(),
                "POST",
                "/api/ai/resources/recommend",
                "{\"topic\":\"" + topic + "\",\"maxItems\":8,\"refresh\":true}"
        );

        assertEquals(200, response.statusCode());
        JsonNode resources = readJson(response.body()).path("aiSuggestedResources");
        assertTrue(resources.size() <= 8);
        assertTrue(resources.findValuesAsText("category").containsAll(List.of(
                "VIDEO_TUTORIALS", "PDF_STUDY_NOTES", "BOOKS",
                "OFFICIAL_DOCUMENTATION", "CODING_PRACTICE"
        )), resources.toString());
        Set<String> uniqueUrls = resources.findValuesAsText("url").stream()
                .collect(java.util.stream.Collectors.toSet());
        assertEquals(resources.size(), uniqueUrls.size());
    }

    @Test
    void resourceSuggestionsDoNotDuplicateDatabaseUrlsWithTrackingVariants()
            throws Exception {
        fakeGeminiClient.ready = true;
        Account student = registerAccount();
        String topic = "Java " + UUID.randomUUID();
        String databaseUrl = "https://www.youtube.com/watch?v=dedupe123";
        createResource(topic + " existing Java lesson", "VIDEO", databaseUrl);
        fakeGeminiClient.nextResponse = """
                {
                  "resources": [
                    {
                      "title": "Duplicate Java lesson with tracking",
                      "type": "VIDEO",
                      "url": "https://www.youtube.com/watch?v=dedupe123&utm_source=newsletter",
                      "description": "A Java programming lesson.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 25,
                      "relevance": "Teaches Java fundamentals."
                    },
                    {
                      "title": "Another Java programming video",
                      "type": "VIDEO",
                      "url": "https://www.youtube.com/watch?v=dedupe124",
                      "description": "A different Java programming lesson.",
                      "difficulty": "INTERMEDIATE",
                      "estimatedMinutes": 30,
                      "relevance": "Adds further Java instruction."
                    }
                  ]
                }
                """;

        HttpResponse<String> response = send(
                student.token(),
                "POST",
                "/api/ai/resources/recommend",
                "{\"topic\":\"" + topic + "\",\"type\":\"VIDEO\",\"maxItems\":5,\"refresh\":true}"
        );

        assertEquals(200, response.statusCode());
        JsonNode result = readJson(response.body());
        JsonNode aiResources = result.path("aiSuggestedResources");
        assertTrue(aiResources.size() > 1);
        assertTrue(aiResources.findValuesAsText("url")
                .contains("https://www.youtube.com/watch?v=dedupe124"));
        assertFalse(aiResources.findValuesAsText("url").contains(databaseUrl));
        assertTrue(aiResources.findValuesAsText("source").contains("PLATFORM_FALLBACK"));
        assertTrue(result.path("databaseResources").findValuesAsText("url").contains(databaseUrl));
    }

    @Test
    void databasePracticeResourceSurvivesLearnTypeFilterWhenGeminiIsDisabled() throws Exception {
        fakeGeminiClient.ready = false;
        Account student = registerAccount();
        String topic = "Java practice " + UUID.randomUUID();
        createResource(
                topic + " LeetCode challenge",
                "CODING_CHALLENGE",
                "https://leetcode.com/problems/two-sum/"
        );

        HttpResponse<String> response = send(
                student.token(),
                "POST",
                "/api/ai/resources/recommend",
                "{\"topic\":\"" + topic + "\",\"type\":\"PDF\",\"maxItems\":5}"
        );

        assertEquals(200, response.statusCode());
        JsonNode resources = readJson(response.body()).path("databaseResources");
        assertTrue(resources.findValuesAsText("platform").contains("LEETCODE"));
        assertEquals(0, fakeGeminiClient.calls.size());
    }

    @Test
    void nonProgrammingTopicsExcludeCodingPracticeAndKeepSubjectExercises() throws Exception {
        fakeGeminiClient.ready = true;
        Account student = registerAccount();
        fakeGeminiClient.nextResponse = """
                {
                  "resources": [
                    {
                      "title": "Unrelated coding challenge",
                      "type": "CODING_CHALLENGE",
                      "url": "https://leetcode.com/problems/two-sum/",
                      "description": "A programming challenge.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 20,
                      "relevance": "Unrelated to engineering mathematics."
                    },
                    {
                      "title": "Unrelated code kata",
                      "type": "CODING_CHALLENGE",
                      "url": "https://www.codewars.com/kata/55c45be3b2079eccff00010f",
                      "description": "A coding exercise.",
                      "difficulty": "INTERMEDIATE",
                      "estimatedMinutes": 20,
                      "relevance": "Unrelated to engineering mathematics."
                    },
                    {
                      "title": "Algebra exercises",
                      "type": "EXERCISE",
                      "url": "https://www.khanacademy.org/math/algebra",
                      "description": "Practice algebra concepts.",
                      "difficulty": "BEGINNER",
                      "estimatedMinutes": 30,
                      "relevance": "Reinforces mathematics used in engineering."
                    },
                    {
                      "title": "Physics simulations",
                      "type": "SIMULATION",
                      "url": "https://phet.colorado.edu/en/simulations",
                      "description": "Explore interactive science simulations.",
                      "difficulty": "INTERMEDIATE",
                      "estimatedMinutes": 25,
                      "relevance": "Supports hands-on study of engineering principles."
                    }
                  ]
                }
                """;

        HttpResponse<String> response = send(
                student.token(),
                "POST",
                "/api/ai/resources/recommend",
                "{\"topic\":\"Engineering Mathematics " + UUID.randomUUID()
                        + "\",\"type\":\"PDF\",\"maxItems\":5}"
        );

        assertEquals(200, response.statusCode());
        JsonNode recommendations = readJson(response.body()).path("aiSuggestedResources");
        assertTrue(recommendations.findValuesAsText("platform")
                .containsAll(List.of("KHAN_ACADEMY", "PHET")));
        assertTrue(recommendations.findValuesAsText("source").contains("PLATFORM_FALLBACK"));
        assertTrue(fakeGeminiClient.calls.get(0).turns().get(0).text().contains("Programming topic: no"));
    }

    @Test
    void quizHidesAnswersScoresServerSideAndIsolatesStudents() throws Exception {
        fakeGeminiClient.ready = true;
        Account owner = registerAccount();
        Account other = registerAccount();

        fakeGeminiClient.nextResponse = """
                {
                  "questions": [
                    {
                      "question": "Which normal form removes partial dependency?",
                      "options": ["1NF", "2NF", "3NF", "BCNF"],
                      "correctIndex": 1,
                      "explanation": "2NF eliminates partial functional dependencies.",
                      "difficulty": "INTERMEDIATE",
                      "questionCategory": "CONCEPTUAL"
                    },
                    {
                      "question": "Which SQL clause filters groups?",
                      "options": ["WHERE", "HAVING", "ORDER BY", "GROUP BY"],
                      "correctIndex": 1,
                      "explanation": "HAVING filters aggregated groups.",
                      "difficulty": "INTERMEDIATE",
                      "questionCategory": "APPLICATION"
                    }
                  ]
                }
                """;
        HttpResponse<String> genResp = send(
                owner.token(), "POST", "/api/ai/quizzes/generate",
                "{\"topic\":\"DBMSQuiz" + UUID.randomUUID() + "\",\"questionCount\":2,\"difficulty\":\"INTERMEDIATE\"}"
        );
        assertEquals(200, genResp.statusCode());
        JsonNode genJson = readJson(genResp.body());
        long quizId = genJson.path("quizId").asLong();
        assertTrue(genJson.path("questions").get(0).path("correctIndex").isMissingNode());
        assertTrue(genJson.path("questions").get(0).path("explanation").isMissingNode());

        // Another student cannot access or submit this quiz.
        assertEquals(404, send(other.token(), "GET", "/api/ai/quizzes/" + quizId, null).statusCode());
        assertEquals(404, send(other.token(), "POST", "/api/ai/quizzes/" + quizId + "/submit",
                "{\"selectedIndices\":[1,1]}").statusCode());

        // Owner submits: 1 right, 1 wrong -> 50.0%.
        HttpResponse<String> submitResp = send(
                owner.token(), "POST", "/api/ai/quizzes/" + quizId + "/submit",
                "{\"selectedIndices\":[1,0]}"
        );
        assertEquals(200, submitResp.statusCode());
        JsonNode submitJson = readJson(submitResp.body());
        assertEquals(1, submitJson.path("score").asInt());
        assertEquals(2, submitJson.path("maxScore").asInt());
        assertEquals(50.0, submitJson.path("percentage").asDouble());

        // Duplicate submission is rejected.
        assertEquals(409, send(owner.token(), "POST", "/api/ai/quizzes/" + quizId + "/submit",
                "{\"selectedIndices\":[1,1]}").statusCode());
    }

    @Test
    void assistantPersistsHistorySanitizesPiiAndIsolatesAccounts() throws Exception {
        fakeGeminiClient.ready = true;
        Account owner = registerAccount();
        Account other = registerAccount();

        fakeGeminiClient.nextResponse = "A deadlock occurs when processes wait cyclically for resources.";
        HttpResponse<String> chat1 = send(
                owner.token(), "POST", "/api/ai/assistant/chat",
                "{\"message\":\"Explain deadlock simply\"}"
        );
        assertEquals(200, chat1.statusCode());
        long conversationId = readJson(chat1.body()).path("conversationId").asLong();
        assertTrue(conversationId > 0);

        // Verify email/password were never sent to Gemini.
        GeminiClient.GeminiRequest firstRequest = fakeGeminiClient.calls.get(0);
        assertFalse(firstRequest.systemInstruction().contains(owner.email()));
        assertFalse(firstRequest.systemInstruction().contains(TEST_PASSWORD));

        // Follow-up turn includes previous history.
        fakeGeminiClient.nextResponse = "You can prevent it with resource ordering.";
        HttpResponse<String> chat2 = send(
                owner.token(), "POST", "/api/ai/assistant/chat",
                "{\"conversationId\":" + conversationId + ",\"message\":\"How do we prevent it?\"}"
        );
        assertEquals(200, chat2.statusCode());
        assertEquals(3, fakeGeminiClient.calls.get(1).turns().size());

        for (int i = 0; i < 20; i++) {
            jdbcTemplate.update("""
                    INSERT INTO ai_messages
                        (conversation_id, role, content, source_mode, model_name,
                         prompt_tokens, output_tokens, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    conversationId, "USER", "history-user-" + i, "DATABASE",
                    null, null, null, java.sql.Timestamp.from(java.time.Instant.now()));
            jdbcTemplate.update("""
                    INSERT INTO ai_messages
                        (conversation_id, role, content, source_mode, model_name,
                         prompt_tokens, output_tokens, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    conversationId, "ASSISTANT", "history-assistant-" + i, "DATABASE",
                    null, null, null, java.sql.Timestamp.from(java.time.Instant.now()));
        }
        fakeGeminiClient.nextResponse = "Continue with the newest topic.";
        assertEquals(200, send(owner.token(), "POST", "/api/ai/assistant/chat",
                "{\"conversationId\":" + conversationId + ",\"message\":\"What next?\"}").statusCode());
        List<GeminiClient.ChatTurn> latestTurns = fakeGeminiClient.calls.get(2).turns();
        assertEquals(33, latestTurns.size());
        assertEquals("history-user-4", latestTurns.get(0).text());
        assertTrue(latestTurns.get(31).text().contains("history-assistant-19"));
        assertTrue(latestTurns.get(32).text().contains("What next?"));

        // Ownership isolation.
        assertEquals(404, send(other.token(), "GET", "/api/ai/assistant/conversations/" + conversationId, null).statusCode());
        assertEquals(404, send(other.token(), "DELETE", "/api/ai/assistant/conversations/" + conversationId, null).statusCode());

        // Owner can fetch and delete.
        HttpResponse<String> detail = send(owner.token(), "GET", "/api/ai/assistant/conversations/" + conversationId, null);
        assertEquals(200, detail.statusCode());
        assertEquals(46, readJson(detail.body()).path("messages").size());
        assertEquals(204, send(owner.token(), "DELETE", "/api/ai/assistant/conversations/" + conversationId, null).statusCode());
        assertEquals(404, send(owner.token(), "GET", "/api/ai/assistant/conversations/" + conversationId, null).statusCode());
    }

    @Test
    void topicExplanationsRejectIncompleteOutputAndCacheOnlyCompleteAnswers() throws Exception {
        Account student = registerAccount();
        String topic = "PagingQuality" + UUID.randomUUID();
        fakeGeminiClient.ready = true;
        fakeGeminiClient.nextResponse = """
                {
                  "definition": "Paging divides virtual memory into pages.",
                  "intuition": "Pages map to available frames.",
                  "stepByStep": ["Split the virtual address into page number and offset."],
                  "workedExample": "",
                  "commonMistakes": [],
                  "relatedTopics": ["Translation lookaside buffer"]
                }
                """;
        assertEquals(502, send(student.token(), "POST", "/api/ai/explanations",
                "{\"topic\":\"" + topic + "\",\"level\":\"INTERMEDIATE\"}").statusCode());

        fakeGeminiClient.nextResponse = """
                {
                  "definition": "Paging divides virtual memory into fixed-size pages.",
                  "intuition": "A page table maps each virtual page to a physical frame.",
                  "stepByStep": [
                    "Split the virtual address into a page number and offset.",
                    "Use the page number to find the frame, then keep the offset."
                  ],
                  "workedExample": "For a 4 KB page, the low 12 address bits are the offset; the remaining bits identify the page.",
                  "commonMistakes": ["Confusing internal fragmentation with external fragmentation."],
                  "relatedTopics": ["Page tables", "Translation lookaside buffer"]
                }
                """;
        HttpResponse<String> valid = send(student.token(), "POST", "/api/ai/explanations",
                "{\"topic\":\"" + topic + "\",\"level\":\"INTERMEDIATE\"}");
        assertEquals(200, valid.statusCode());
        JsonNode answer = readJson(valid.body());
        assertEquals(topic, answer.path("topic").asText());
        assertFalse(answer.path("workedExample").asText().isBlank());
        assertFalse(answer.path("stepByStep").isEmpty());

        fakeGeminiClient.ready = false;
        HttpResponse<String> cached = send(student.token(), "POST", "/api/ai/explanations",
                "{\"topic\":\"" + topic + "\",\"level\":\"INTERMEDIATE\"}");
        assertEquals(200, cached.statusCode());
        assertEquals("AI_CACHE", readJson(cached.body()).path("source").asText());
        assertEquals(2, fakeGeminiClient.calls.size());
    }

    @Test
    void subjectNotesTailorsAcademicLevelValidatesResponsesAndHandlesErrors() throws Exception {
        Account student = registerAccount();
        Account freshman = registerAccount();

        // Missing subjectId and subjectName -> 400.
        assertEquals(400, send(student.token(), "POST", "/api/ai/notes", "{\"topic\":\"Stacks\"}").statusCode());
        // Unknown subjectId -> 404.
        assertEquals(404, send(student.token(), "GET", "/api/ai/subjects/999999/notes", null).statusCode());

        // Seed branch/semester profiles for student (sem 5) and freshman (sem 1).
        Integer branchId = jdbcTemplate.queryForObject(
                "SELECT branch_id FROM branches ORDER BY branch_id LIMIT 1", Integer.class);
        Integer existingSem1Count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM semesters WHERE semester_number = 1", Integer.class);
        boolean insertedSem1 = existingSem1Count == null || existingSem1Count == 0;
        if (insertedSem1) {
            jdbcTemplate.update("INSERT INTO semesters (semester_number) VALUES (1)");
        }
        try {
        Integer sem1Id = jdbcTemplate.queryForObject(
                "SELECT semester_id FROM semesters WHERE semester_number = 1", Integer.class);
        Integer sem5Id = jdbcTemplate.queryForObject(
                "SELECT semester_id FROM semesters WHERE semester_number = 5", Integer.class);
        jdbcTemplate.update(
                "INSERT INTO student_profiles (user_id, branch_id, semester_id, daily_study_hours) VALUES (?, ?, ?, 2.0)",
                student.userId(), branchId, sem5Id
        );
        jdbcTemplate.update(
                "INSERT INTO student_profiles (user_id, branch_id, semester_id, daily_study_hours) VALUES (?, ?, ?, 2.0)",
                freshman.userId(), branchId, sem1Id
        );

        Integer subjectId = jdbcTemplate.queryForObject(
                "SELECT subject_id FROM branch_semester_subjects ORDER BY subject_id LIMIT 1", Integer.class);

        // Disabled AI returns DB-first fallback with academic level populated.
        fakeGeminiClient.ready = false;
        HttpResponse<String> dbOnly = send(
                student.token(), "GET", "/api/ai/subjects/" + subjectId + "/notes?topic=Algorithms", null
        );
        assertEquals(200, dbOnly.statusCode());
        JsonNode dbOnlyJson = readJson(dbOnly.body());
        assertEquals("DATABASE", dbOnlyJson.path("source").asText());
        assertFalse(dbOnlyJson.path("aiAvailable").asBoolean());
        assertTrue(dbOnlyJson.path("academicLevel").asText().contains("Semester 5"));
        assertTrue(dbOnlyJson.path("definitions").isArray());

        // Invalid/incomplete Gemini JSON -> 502 and must NOT be cached.
        fakeGeminiClient.ready = true;
        fakeGeminiClient.nextResponse = "{\"overview\":\"\",\"keyConcepts\":[],\"summary\":\"\"}";
        String badTopic = "BadNotes" + UUID.randomUUID();
        HttpResponse<String> invalidResp = send(
                student.token(), "POST", "/api/ai/notes",
                "{\"subjectId\":" + subjectId + ",\"topic\":\"" + badTopic + "\"}"
        );
        assertEquals(502, invalidResp.statusCode());
        assertFalse(invalidResp.body().contains("super-secret-never-expose"));

        // Upstream Gemini failure -> 502 and must NOT expose secrets.
        fakeGeminiClient.nextException = new AiUpstreamException("Gemini AI service is temporarily unavailable (HTTP 503).");
        HttpResponse<String> upstreamResp = send(
                student.token(), "POST", "/api/ai/notes",
                "{\"subjectId\":" + subjectId + ",\"topic\":\"" + badTopic + "\"}"
        );
        assertEquals(502, upstreamResp.statusCode());
        assertFalse(upstreamResp.body().contains("super-secret-never-expose"));
        fakeGeminiClient.nextException = null;
        fakeGeminiClient.calls.clear();

        // Valid response succeeds, uses academic level in prompt, excludes PII, and isolates cache by level.
        fakeGeminiClient.nextResponse = """
                {
                  "overview": "Structured notes overview.",
                  "keyConcepts": ["Arrays", "Linked Lists"],
                  "definitions": [
                    { "term": "Node", "definition": "Element holding data and reference." }
                  ],
                  "explanations": ["Linked lists allow O(1) insertion at head."],
                  "examples": [
                    { "title": "Stack via Linked List", "explanation": "Push and pop operate at head." }
                  ],
                  "formulasOrCode": ["Node next = head;"],
                  "examPoints": ["Tradeoffs vs contiguous arrays"],
                  "summary": "Core data structures recap."
                }
                """;
        String levelTopic = "LevelTailored" + UUID.randomUUID();
        HttpResponse<String> sem5Resp = send(
                student.token(), "GET",
                "/api/ai/subjects/" + subjectId + "/notes?topic=" + levelTopic, null
        );
        assertEquals(200, sem5Resp.statusCode());
        JsonNode sem5Json = readJson(sem5Resp.body());
        assertTrue(sem5Json.path("academicLevel").asText().contains("Semester 5"));
        assertEquals(1, fakeGeminiClient.calls.size());
        String sem5Prompt = fakeGeminiClient.calls.get(0).turns().get(0).text();
        assertTrue(sem5Prompt.contains("Semester 5"));
        assertFalse(sem5Prompt.contains(student.email()));
        assertFalse(sem5Prompt.contains(TEST_PASSWORD));

        // Semester 1 student gets separate cache entry tailored to Semester 1.
        HttpResponse<String> sem1Resp = send(
                freshman.token(), "GET",
                "/api/ai/subjects/" + subjectId + "/notes?topic=" + levelTopic, null
        );
        assertEquals(200, sem1Resp.statusCode());
        JsonNode sem1Json = readJson(sem1Resp.body());
        assertFalse(sem1Json.path("cached").asBoolean());
        assertTrue(sem1Json.path("academicLevel").asText().contains("Semester 1"));
        assertEquals(2, fakeGeminiClient.calls.size());
        assertTrue(fakeGeminiClient.calls.get(1).turns().get(0).text().contains("Semester 1"));

        // Corrupt a cached row directly and verify service recovers cleanly by regenerating.
        jdbcTemplate.update(
                "UPDATE ai_generated_content SET response_json = '{broken' WHERE feature_type = 'SUBJECT_NOTES'"
        );
        HttpResponse<String> recovered = send(
                student.token(), "GET",
                "/api/ai/subjects/" + subjectId + "/notes?topic=" + levelTopic, null
        );
        assertEquals(200, recovered.statusCode());
        assertFalse(readJson(recovered.body()).path("cached").asBoolean());
        assertEquals(3, fakeGeminiClient.calls.size());
        } finally {
            jdbcTemplate.update("DELETE FROM student_profiles WHERE user_id IN (?, ?)",
                    student.userId(), freshman.userId());
            if (insertedSem1) {
                jdbcTemplate.update("DELETE FROM semesters WHERE semester_number = 1");
            }
        }
    }

    @Test
    void learningResourcesPrioritizesDbValidatesUrlsAndCachesByAcademicLevel() throws Exception {
        Account sem5Student = registerAccount();
        Account sem1Student = registerAccount();

        Integer branchId = jdbcTemplate.queryForObject(
                "SELECT branch_id FROM branches ORDER BY branch_id LIMIT 1", Integer.class);
        Integer existingSem1Count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM semesters WHERE semester_number = 1", Integer.class);
        boolean insertedSem1 = existingSem1Count == null || existingSem1Count == 0;
        if (insertedSem1) {
            jdbcTemplate.update("INSERT INTO semesters (semester_number) VALUES (1)");
        }
        try {
            Integer sem1Id = jdbcTemplate.queryForObject(
                    "SELECT semester_id FROM semesters WHERE semester_number = 1", Integer.class);
            Integer sem5Id = jdbcTemplate.queryForObject(
                    "SELECT semester_id FROM semesters WHERE semester_number = 5", Integer.class);
            jdbcTemplate.update(
                    "INSERT INTO student_profiles (user_id, branch_id, semester_id, daily_study_hours) VALUES (?, ?, ?, 2.0)",
                    sem5Student.userId(), branchId, sem5Id
            );
            jdbcTemplate.update(
                    "INSERT INTO student_profiles (user_id, branch_id, semester_id, daily_study_hours) VALUES (?, ?, ?, 2.0)",
                    sem1Student.userId(), branchId, sem1Id
            );

            Integer subjectId = jdbcTemplate.queryForObject(
                    "SELECT subject_id FROM branch_semester_subjects ORDER BY subject_id LIMIT 1", Integer.class);
            String uniqueTopic = "GraphAlgorithms" + UUID.randomUUID();
            long dbResId = createResource(
                    "Verified " + uniqueTopic + " Guide",
                    "DOCUMENTATION",
                    "https://docs.oracle.com/javase/"
            );
            jdbcTemplate.update(
                    "UPDATE learning_resources SET subject_id = ? WHERE resource_id = ?",
                    subjectId, dbResId
            );
            trackResource(dbResId);

            // Invalid type -> 400; unknown subjectId -> 404.
            assertEquals(400, send(sem5Student.token(), "POST", "/api/ai/resources/recommend",
                    "{\"topic\":\"Trees\",\"type\":\"INVALID_TYPE\"}").statusCode());
            assertEquals(404, send(sem5Student.token(), "POST", "/api/ai/resources/recommend",
                    "{\"subjectId\":999999,\"topic\":\"Trees\"}").statusCode());

            // Disabled AI with empty DB match returns 200 DATABASE fallback.
            fakeGeminiClient.ready = false;
            HttpResponse<String> emptyDbFallback = send(
                    sem5Student.token(), "POST", "/api/ai/resources/recommend",
                    "{\"topic\":\"NoSuchTopic" + UUID.randomUUID() + "\",\"maxItems\":3}"
            );
            assertEquals(200, emptyDbFallback.statusCode());
            JsonNode emptyFallbackJson = readJson(emptyDbFallback.body());
            assertEquals("DATABASE", emptyFallbackJson.path("source").asText());
            assertFalse(emptyFallbackJson.path("aiAvailable").asBoolean());
            assertEquals(0, emptyFallbackJson.path("databaseResources").size());
            assertEquals(0, emptyFallbackJson.path("aiSuggestedResources").size());

            // Empty/unusable Gemini output falls back to matching DB resources and is not cached.
            fakeGeminiClient.ready = true;
            fakeGeminiClient.nextResponse = "{\"resources\":[]}";
            HttpResponse<String> unusableAiFallback = send(
                    sem5Student.token(), "POST", "/api/ai/resources/recommend",
                    "{\"subjectId\":" + subjectId + ",\"topic\":\"" + uniqueTopic + "\",\"maxItems\":3}"
            );
            assertEquals(200, unusableAiFallback.statusCode());
            JsonNode fallbackJson = readJson(unusableAiFallback.body());
            assertEquals("DATABASE_PLUS_AI", fallbackJson.path("source").asText());
            assertTrue(fallbackJson.path("databaseResources").size() >= 1);
            assertFalse(fallbackJson.path("aiSuggestedResources").isEmpty());
            assertTrue(fallbackJson.path("aiSuggestedResources").findValuesAsText("source")
                    .contains("PLATFORM_FALLBACK"));

            // Upstream Gemini error -> 502 and never leaks API key.
            fakeGeminiClient.nextException = new AiUpstreamException("Upstream timeout");
            HttpResponse<String> upstreamErr = send(
                    sem5Student.token(), "POST", "/api/ai/resources/recommend",
                    "{\"subjectId\":" + subjectId + ",\"topic\":\"" + uniqueTopic + "\",\"maxItems\":3}"
            );
            assertEquals(502, upstreamErr.statusCode());
            assertFalse(upstreamErr.body().contains("super-secret-never-expose"));
            fakeGeminiClient.nextException = null;
            fakeGeminiClient.calls.clear();

            // Valid Gemini response: DB resources come first, duplicates and unusable URLs are removed.
            fakeGeminiClient.nextResponse = """
                    {
                      "resources": [
                        {
                          "title": "Verified %s Guide",
                          "type": "DOCUMENTATION",
                          "url": "https://docs.oracle.com/javase/",
                          "description": "Duplicate of DB resource should be filtered.",
                          "difficulty": "BEGINNER",
                          "relevance": "Duplicate check",
                          "isVerified": true
                        },
                        {
                          "title": "MIT OCW Algorithms",
                          "type": "COURSE",
                          "url": "https://ocw.mit.edu/courses/6-006",
                          "description": "Undergraduate algorithms lectures and notes.",
                          "difficulty": "INTERMEDIATE",
                          "relevance": "Directly covers graph traversal and shortest paths.",
                          "isVerified": true
                        },
                        {
                          "title": "Unsafe Link Resource",
                          "type": "WEBSITE",
                          "url": "javascript:alert(1)",
                          "description": "Concept summary with unsafe URL that must be stripped.",
                          "difficulty": "BEGINNER",
                          "relevance": "Tests URL sanitization."
                        },
                        {
                          "title": "Localhost Link Resource",
                          "type": "VIDEO",
                          "url": "http://localhost:9000/internal",
                          "description": "Video overview with internal URL that must be stripped.",
                          "difficulty": "ADVANCED",
                          "relevance": "Tests private host filtering."
                        },
                        {
                          "title": "Placeholder Link Resource",
                          "type": "BOOK",
                          "url": "https://example.com/fake-book",
                          "description": "Textbook reference with placeholder URL that must be stripped.",
                          "difficulty": "INTERMEDIATE",
                          "relevance": "Tests placeholder domain filtering."
                        }
                      ]
                    }
                    """.formatted(uniqueTopic);

            HttpResponse<String> combinedResp = send(
                    sem5Student.token(), "POST", "/api/ai/resources/recommend",
                    "{\"subjectId\":" + subjectId + ",\"topic\":\"" + uniqueTopic + "\",\"maxItems\":6}"
            );
            assertEquals(200, combinedResp.statusCode());
            JsonNode combinedJson = readJson(combinedResp.body());
            assertEquals("DATABASE_PLUS_AI", combinedJson.path("source").asText());
            assertFalse(combinedJson.path("cached").asBoolean());
            assertTrue(combinedJson.path("databaseResources").size() >= 2);
            assertTrue(combinedJson.path("databaseResources").get(0).path("relevance").asText().contains(uniqueTopic));

            JsonNode aiList = combinedJson.path("aiSuggestedResources");
            assertEquals(6, aiList.size());
            for (JsonNode item : aiList) {
                assertFalse(item.path("isVerified").asBoolean());
                assertTrue(item.path("urlValidated").asBoolean());
                assertTrue(item.path("urlVerified").asBoolean());
            }
            assertTrue(aiList.findValuesAsText("source").contains("GEMINI_AI"));
            assertTrue(aiList.findValuesAsText("source").contains("PLATFORM_FALLBACK"));
            assertEquals("MIT OCW Algorithms", aiList.get(0).path("title").asText());
            assertEquals("https://ocw.mit.edu/courses/6-006", aiList.get(0).path("url").asText());

            assertEquals(1, fakeGeminiClient.calls.size());
            assertTrue(fakeGeminiClient.calls.get(0).turns().get(0).text().contains("Semester 5"));

            // Second call hits cache.
            HttpResponse<String> cacheHit = send(
                    sem5Student.token(), "POST", "/api/ai/resources/recommend",
                    "{\"subjectId\":" + subjectId + ",\"topic\":\"" + uniqueTopic + "\",\"maxItems\":6}"
            );
            assertEquals(200, cacheHit.statusCode());
            assertTrue(readJson(cacheHit.body()).path("cached").asBoolean());
            assertEquals("AI_CACHE", readJson(cacheHit.body()).path("source").asText());
            assertEquals(1, fakeGeminiClient.calls.size());

            // Semester 1 student gets separate level-tailored cache entry.
            HttpResponse<String> sem1Resp = send(
                    sem1Student.token(), "POST", "/api/ai/resources/recommend",
                    "{\"subjectId\":" + subjectId + ",\"topic\":\"" + uniqueTopic + "\",\"maxItems\":6}"
            );
            assertEquals(200, sem1Resp.statusCode());
            assertFalse(readJson(sem1Resp.body()).path("cached").asBoolean());
            assertEquals(2, fakeGeminiClient.calls.size());
            assertTrue(fakeGeminiClient.calls.get(1).turns().get(0).text().contains("Semester 1"));

            // Corrupted cache recovers cleanly.
            jdbcTemplate.update(
                    "UPDATE ai_generated_content SET response_json = '{broken' WHERE feature_type = 'AI_RESOURCES'"
            );
            HttpResponse<String> recoveredResp = send(
                    sem5Student.token(), "POST", "/api/ai/resources/recommend",
                    "{\"subjectId\":" + subjectId + ",\"topic\":\"" + uniqueTopic + "\",\"maxItems\":6}"
            );
            assertEquals(200, recoveredResp.statusCode());
            assertFalse(readJson(recoveredResp.body()).path("cached").asBoolean());
            assertEquals(3, fakeGeminiClient.calls.size());
        } finally {
            jdbcTemplate.update("DELETE FROM student_profiles WHERE user_id IN (?, ?)",
                    sem5Student.userId(), sem1Student.userId());
            if (insertedSem1) {
                jdbcTemplate.update("DELETE FROM semesters WHERE semester_number = 1");
            }
        }
    }

    @Test
    void roadmapEnhancementsPersonalizeOrderPrerequisitesAndNeverOverwriteDb() throws Exception {
        Account student = registerAccount();

        Integer branchId = jdbcTemplate.queryForObject(
                "SELECT branch_id FROM branches ORDER BY branch_id LIMIT 1", Integer.class);
        Integer sem5Id = jdbcTemplate.queryForObject(
                "SELECT semester_id FROM semesters WHERE semester_number = 5", Integer.class);
        jdbcTemplate.update(
                """
                INSERT INTO student_profiles
                    (user_id, branch_id, semester_id, interests, existing_skills, career_goal, daily_study_hours)
                VALUES (?, ?, ?, 'Distributed Systems, Cloud', 'Java', 'Software Engineer', 2.5)
                """,
                student.userId(), branchId, sem5Id
        );

        long careerId = createCareer("Backend Architect " + UUID.randomUUID(), "Design scalable backend systems.");
        trackCareer(careerId);
        Integer dsaSkillId = jdbcTemplate.queryForObject(
                "SELECT skill_id FROM skills WHERE skill_name = 'Data Structures and Algorithms'", Integer.class);
        Integer sqlSkillId = jdbcTemplate.queryForObject(
                "SELECT skill_id FROM skills WHERE skill_name = 'SQL'", Integer.class);
        Integer gitSkillId = jdbcTemplate.queryForObject(
                "SELECT skill_id FROM skills WHERE skill_name = 'Git'", Integer.class);
        jdbcTemplate.update(
                "INSERT INTO career_skills (career_id, skill_id, importance, recommended_level) VALUES (?, ?, 'ESSENTIAL', 'INTERMEDIATE')",
                careerId, dsaSkillId
        );
        jdbcTemplate.update(
                "INSERT INTO career_skills (career_id, skill_id, importance, recommended_level) VALUES (?, ?, 'IMPORTANT', 'INTERMEDIATE')",
                careerId, sqlSkillId
        );
        jdbcTemplate.update(
                "INSERT INTO student_skills (user_id, skill_id, proficiency, learning_status) VALUES (?, ?, 'BEGINNER', 'LEARNING')",
                student.userId(), gitSkillId
        );
        jdbcTemplate.update(
                "INSERT INTO career_skills (career_id, skill_id, importance, recommended_level) VALUES (?, ?, 'IMPORTANT', 'INTERMEDIATE')",
                careerId, gitSkillId
        );

        long roadmapId = createRoadmap(student.userId(), "Existing Stored Roadmap");
        jdbcTemplate.update(
                "INSERT INTO roadmap_items (roadmap_id, skill_id, item_title, sequence_order, status) VALUES (?, ?, 'Learn Java Basics', 1, 'COMPLETED')",
                roadmapId, dsaSkillId
        );
        Integer beforeRoadmaps = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM roadmaps WHERE user_id = ?", Integer.class, student.userId());
        Integer beforeItems = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM roadmap_items WHERE roadmap_id = ?", Integer.class, roadmapId);

        try {
            // Unknown careerId -> 404.
            assertEquals(404, send(student.token(), "POST", "/api/ai/roadmaps/suggest",
                    "{\"careerId\":999999}").statusCode());

            // Disabled AI returns deterministic DB-grounded stages & milestones without calling Gemini.
            fakeGeminiClient.ready = false;
            HttpResponse<String> dbOnlyResp = send(
                    student.token(), "POST", "/api/ai/roadmaps/suggest",
                    "{\"careerId\":" + careerId + ",\"targetWeeks\":6}"
            );
            assertEquals(200, dbOnlyResp.statusCode());
            JsonNode dbOnlyJson = readJson(dbOnlyResp.body());
            assertEquals("DATABASE", dbOnlyJson.path("source").asText());
            assertFalse(dbOnlyJson.path("aiAvailable").asBoolean());
            assertEquals(1, dbOnlyJson.path("existingDbRoadmapItems").size());
            assertEquals(1, dbOnlyJson.path("inProgressSkills").size());
            assertEquals(2, dbOnlyJson.path("missingSkills").size());
            assertEquals(3, dbOnlyJson.path("suggestedMilestones").size());
            assertTrue(dbOnlyJson.path("suggestedMilestones").get(0).path("stage").asText().startsWith("Stage "));
            assertFalse(dbOnlyJson.path("suggestedMilestones").get(0).path("whyImportant").asText().isBlank());

            // Invalid/empty Gemini JSON -> 502 and must not be cached.
            fakeGeminiClient.ready = true;
            fakeGeminiClient.nextResponse = "{\"summary\":\"\",\"suggestedMilestones\":[]}";
            assertEquals(502, send(student.token(), "POST", "/api/ai/roadmaps/suggest",
                    "{\"careerId\":" + careerId + ",\"targetWeeks\":6}").statusCode());
            fakeGeminiClient.nextResponse = """
                    {
                      "summary": "A learning plan.",
                      "suggestedMilestones": [
                        {
                          "stage": "Stage 1",
                          "learningOrder": 1,
                          "week": 1,
                          "title": "Learn fundamentals",
                          "focusSkill": "SQL",
                          "difficulty": "BEGINNER",
                          "estimatedHours": 5,
                          "topics": [],
                          "prerequisites": [],
                          "whyImportant": "",
                          "tasks": [],
                          "miniProject": ""
                        }
                      ]
                    }
                    """;
            assertEquals(502, send(student.token(), "POST", "/api/ai/roadmaps/suggest",
                    "{\"careerId\":" + careerId + ",\"targetWeeks\":6}").statusCode());

            // Upstream Gemini failure -> 502 and never leaks API key.
            fakeGeminiClient.nextException = new AiUpstreamException("Gemini timeout");
            HttpResponse<String> upstreamErr = send(
                    student.token(), "POST", "/api/ai/roadmaps/suggest",
                    "{\"careerId\":" + careerId + ",\"targetWeeks\":6}"
            );
            assertEquals(502, upstreamErr.statusCode());
            assertFalse(upstreamErr.body().contains("super-secret-never-expose"));
            fakeGeminiClient.nextException = null;
            fakeGeminiClient.calls.clear();

            // Valid Gemini response: unordered prerequisites get sorted before dependent milestones, all fields preserved, PII excluded.
            fakeGeminiClient.nextResponse = """
                    {
                      "summary": "6-week personalized plan building on your existing roadmap and Semester 5 subjects.",
                      "suggestedMilestones": [
                        {
                          "stage": "Stage 2: Core Engineering",
                          "learningOrder": 2,
                          "week": 4,
                          "title": "Relational Query Optimization",
                          "focusSkill": "SQL",
                          "relatedSubject": "Database Systems",
                          "difficulty": "INTERMEDIATE",
                          "estimatedHours": 10,
                          "topics": ["Joins", "Indexing", "Transactions"],
                          "prerequisites": ["Data Structures and Algorithms"],
                          "whyImportant": "Essential for high-throughput backend data layers.",
                          "tasks": ["Design normalized schema", "Benchmark indexed queries"],
                          "miniProject": "Query profiler for student course catalog"
                        },
                        {
                          "stage": "Stage 1: Foundations",
                          "learningOrder": 1,
                          "week": 1,
                          "title": "Core Algorithms & Complexity",
                          "focusSkill": "Data Structures and Algorithms",
                          "relatedSubject": "Data Structures",
                          "difficulty": "BEGINNER",
                          "estimatedHours": 12,
                          "topics": ["Trees", "Graphs", "Hash Tables"],
                          "prerequisites": [],
                          "whyImportant": "Foundation for problem solving and system performance.",
                          "tasks": ["Implement BFS/DFS", "Solve 10 graph problems"],
                          "miniProject": "Shortest-path prerequisite planner"
                        }
                      ]
                    }
                    """;

            HttpResponse<String> aiResp = send(
                    student.token(), "POST", "/api/ai/roadmaps/suggest",
                    "{\"careerId\":" + careerId + ",\"targetWeeks\":6}"
            );
            assertEquals(200, aiResp.statusCode());
            JsonNode aiJson = readJson(aiResp.body());
            assertEquals("DATABASE_PLUS_AI", aiJson.path("source").asText());
            assertFalse(aiJson.path("cached").asBoolean());
            assertEquals(2, aiJson.path("suggestedMilestones").size());

            // Prerequisite-free milestone is ordered first with learningOrder=1.
            JsonNode firstMilestone = aiJson.path("suggestedMilestones").get(0);
            JsonNode secondMilestone = aiJson.path("suggestedMilestones").get(1);
            assertEquals(1, firstMilestone.path("learningOrder").asInt());
            assertEquals("Data Structures and Algorithms", firstMilestone.path("focusSkill").asText());
            assertEquals("Stage 1: Foundations", firstMilestone.path("stage").asText());
            assertEquals(2, secondMilestone.path("learningOrder").asInt());
            assertEquals("SQL", secondMilestone.path("focusSkill").asText());
            assertEquals("Data Structures and Algorithms", secondMilestone.path("prerequisites").get(0).asText());

            // Prompt includes personalization context and excludes PII.
            assertEquals(1, fakeGeminiClient.calls.size());
            String prompt = fakeGeminiClient.calls.get(0).turns().get(0).text();
            assertTrue(prompt.contains("Distributed Systems"));
            assertTrue(prompt.contains("Semester: 5"));
            assertTrue(prompt.contains("Learn Java Basics"));
            assertFalse(prompt.contains(student.email()));
            assertFalse(prompt.contains(TEST_PASSWORD));

            // Second call hits cache.
            HttpResponse<String> cachedResp = send(
                    student.token(), "POST", "/api/ai/roadmaps/suggest",
                    "{\"careerId\":" + careerId + ",\"targetWeeks\":6}"
            );
            assertEquals(200, cachedResp.statusCode());
            assertTrue(readJson(cachedResp.body()).path("cached").asBoolean());
            assertEquals("AI_CACHE", readJson(cachedResp.body()).path("source").asText());
            assertEquals(1, fakeGeminiClient.calls.size());

            // Corrupted cache recovers cleanly.
            jdbcTemplate.update(
                    "UPDATE ai_generated_content SET response_json = '{broken' WHERE feature_type = 'ROADMAP_SUGGEST'"
            );
            HttpResponse<String> recoveredResp = send(
                    student.token(), "POST", "/api/ai/roadmaps/suggest",
                    "{\"careerId\":" + careerId + ",\"targetWeeks\":6}"
            );
            assertEquals(200, recoveredResp.statusCode());
            assertFalse(readJson(recoveredResp.body()).path("cached").asBoolean());
            assertEquals(2, fakeGeminiClient.calls.size());

            // Stored roadmaps & items must remain untouched.
            Integer afterRoadmaps = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM roadmaps WHERE user_id = ?", Integer.class, student.userId());
            Integer afterItems = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM roadmap_items WHERE roadmap_id = ?", Integer.class, roadmapId);
            assertEquals(beforeRoadmaps, afterRoadmaps);
            assertEquals(beforeItems, afterItems);
        } finally {
            jdbcTemplate.update("DELETE FROM student_skills WHERE user_id = ?", student.userId());
            jdbcTemplate.update("DELETE FROM student_profiles WHERE user_id = ?", student.userId());
        }
    }

    @Test
    void quizzesAndPracticeSupportDifficultyAliasesStrictValidationFeedbackAndDbFallback()
            throws Exception {
        Account owner = registerAccount();
        Account other = registerAccount();

        Integer branchId = jdbcTemplate.queryForObject(
                "SELECT branch_id FROM branches ORDER BY branch_id LIMIT 1", Integer.class);
        Integer sem5Id = jdbcTemplate.queryForObject(
                "SELECT semester_id FROM semesters WHERE semester_number = 5", Integer.class);
        jdbcTemplate.update(
                "INSERT INTO student_profiles (user_id, branch_id, semester_id, daily_study_hours) VALUES (?, ?, ?, 2.0)",
                owner.userId(), branchId, sem5Id
        );
        Integer subjectId = jdbcTemplate.queryForObject(
                "SELECT subject_id FROM branch_semester_subjects ORDER BY subject_id LIMIT 1", Integer.class);

        try {
            // Invalid difficulty -> 400.
            assertEquals(400, send(owner.token(), "POST", "/api/ai/quizzes/generate",
                    "{\"topic\":\"Hashing\",\"difficulty\":\"IMPOSSIBLE\",\"questionCount\":2}").statusCode());

            // Disabled AI with matching DB subject returns DB-based fallback for practice questions.
            fakeGeminiClient.ready = false;
            HttpResponse<String> practiceFallback = send(
                    owner.token(), "POST", "/api/ai/practice-questions",
                    "{\"subjectId\":" + subjectId + ",\"topic\":\"Trees\",\"difficulty\":\"EASY\",\"count\":2}"
            );
            assertEquals(200, practiceFallback.statusCode());
            JsonNode practiceFallbackJson = readJson(practiceFallback.body());
            assertEquals("DATABASE", practiceFallbackJson.path("source").asText());
            assertFalse(practiceFallbackJson.path("aiAvailable").asBoolean());
            assertTrue(practiceFallbackJson.path("academicLevel").asText().contains("Semester 5"));
            assertTrue(practiceFallbackJson.path("questions").size() >= 1);

            // Practice output must be complete and honor the selected count, type, and difficulty.
            fakeGeminiClient.ready = true;
            String practiceTopic = "NumericalPractice" + UUID.randomUUID();
            fakeGeminiClient.nextResponse = """
                    {
                      "questions": [
                        {
                          "question": "Calculate the height bound for this tree.",
                          "questionType": "SHORT",
                          "difficulty": "ADVANCED",
                          "hints": ["Apply the balance invariant."],
                          "modelAnswer": "The height is bounded by O(log n).",
                          "keyPoints": ["Balance invariant", "Logarithmic height"],
                          "estimatedMinutes": 8
                        },
                        {
                          "question": "Estimate the number of levels for n nodes.",
                          "questionType": "NUMERICAL",
                          "difficulty": "ADVANCED",
                          "hints": ["Use the logarithmic height bound."],
                          "modelAnswer": "The number of levels is O(log n).",
                          "keyPoints": ["Correct logarithmic estimate"],
                          "estimatedMinutes": 10
                        }
                      ]
                    }
                    """;
            assertEquals(502, send(owner.token(), "POST", "/api/ai/practice-questions",
                    "{\"subjectId\":" + subjectId + ",\"topic\":\"" + practiceTopic
                            + "\",\"difficulty\":\"HARD\",\"questionType\":\"NUMERICAL\",\"count\":2}").statusCode());

            fakeGeminiClient.nextResponse = """
                    {
                      "questions": [
                        {
                          "question": "Calculate a tree height bound for n nodes.",
                          "questionType": "NUMERICAL",
                          "difficulty": "ADVANCED",
                          "hints": ["Use the AVL balance invariant."],
                          "modelAnswer": "The height is O(log n), by the AVL balance invariant.",
                          "keyPoints": ["AVL balance invariant", "Logarithmic height"],
                          "estimatedMinutes": 8
                        },
                        {
                          "question": "Estimate the levels needed for 64 nodes.",
                          "questionType": "NUMERICAL",
                          "difficulty": "ADVANCED",
                          "hints": ["Use log base 2 as an estimate."],
                          "modelAnswer": "Approximately 6 levels, since log2(64) = 6.",
                          "keyPoints": ["Correct logarithm", "Approximate level count"],
                          "estimatedMinutes": 10
                        }
                      ]
                    }
                    """;
            HttpResponse<String> validPractice = send(owner.token(), "POST", "/api/ai/practice-questions",
                    "{\"subjectId\":" + subjectId + ",\"topic\":\"" + practiceTopic
                            + "\",\"difficulty\":\"HARD\",\"questionType\":\"NUMERICAL\",\"count\":2}");
            assertEquals(200, validPractice.statusCode());
            assertEquals(2, readJson(validPractice.body()).path("questions").size());
            assertEquals("NUMERICAL",
                    readJson(validPractice.body()).path("questions").get(0).path("questionType").asText());

            // Malformed MCQ (only 3 options) -> 502 and must not be cached.
            fakeGeminiClient.ready = true;
            fakeGeminiClient.nextResponse = """
                    {
                      "questions": [
                        {
                          "question": "Bad MCQ?",
                          "options": ["A", "B", "C"],
                          "correctIndex": 0,
                          "explanation": "Too few options.",
                          "difficulty": "BEGINNER",
                          "questionCategory": "CONCEPTUAL"
                        },
                        {
                          "question": "Which option is the placeholder?",
                          "options": ["A", "B", "C", "D"],
                          "correctIndex": 0,
                          "explanation": "A is the placeholder.",
                          "difficulty": "ADVANCED",
                          "questionCategory": "APPLICATION"
                        }
                      ]
                    }
                    """;
            String quizTopic = "TreesQuiz" + UUID.randomUUID();
            assertEquals(502, send(owner.token(), "POST", "/api/ai/quizzes/generate",
                    "{\"subjectId\":" + subjectId + ",\"topic\":\"" + quizTopic + "\",\"difficulty\":\"HARD\",\"questionCount\":2}").statusCode());

            // Out-of-range correctIndex -> 502.
            fakeGeminiClient.nextResponse = """
                    {
                      "questions": [
                        {
                          "question": "Out of range index?",
                          "options": ["A", "B", "C", "D"],
                          "correctIndex": 5,
                          "explanation": "Invalid index.",
                          "difficulty": "ADVANCED",
                          "questionCategory": "APPLICATION"
                        },
                        {
                          "question": "A second valid question?",
                          "options": ["A", "B", "C", "D"],
                          "correctIndex": 0,
                          "explanation": "A is correct.",
                          "difficulty": "ADVANCED",
                          "questionCategory": "CONCEPTUAL"
                        }
                      ]
                    }
                    """;
            assertEquals(502, send(owner.token(), "POST", "/api/ai/quizzes/generate",
                    "{\"subjectId\":" + subjectId + ",\"topic\":\"" + quizTopic + "\",\"difficulty\":\"HARD\",\"questionCount\":2}").statusCode());

            // A partial quiz is rejected rather than shown as a complete set.
            fakeGeminiClient.nextResponse = """
                    {
                      "questions": [
                        {
                          "question": "Only one question?",
                          "options": ["A", "B", "C", "D"],
                          "correctIndex": 0,
                          "explanation": "A follows from the stated condition.",
                          "difficulty": "ADVANCED",
                          "questionCategory": "CONCEPTUAL"
                        }
                      ]
                    }
                    """;
            assertEquals(502, send(owner.token(), "POST", "/api/ai/quizzes/generate",
                    "{\"subjectId\":" + subjectId + ",\"topic\":\"" + quizTopic
                            + "\",\"difficulty\":\"HARD\",\"questionCount\":2}").statusCode());

            // A mixed-difficulty quiz is rejected rather than shown as a complete set.
            fakeGeminiClient.nextResponse = """
                    {
                      "questions": [
                        {
                          "question": "Advanced question one?",
                          "options": ["A", "B", "C", "D"],
                          "correctIndex": 0,
                          "explanation": "A follows from the stated condition.",
                          "difficulty": "ADVANCED",
                          "questionCategory": "CONCEPTUAL"
                        },
                        {
                          "question": "Intermediate question two?",
                          "options": ["A", "B", "C", "D"],
                          "correctIndex": 1,
                          "explanation": "B follows from the stated condition.",
                          "difficulty": "INTERMEDIATE",
                          "questionCategory": "APPLICATION"
                        }
                      ]
                    }
                    """;
            assertEquals(502, send(owner.token(), "POST", "/api/ai/quizzes/generate",
                    "{\"subjectId\":" + subjectId + ",\"topic\":\"" + quizTopic
                            + "\",\"difficulty\":\"HARD\",\"questionCount\":2}").statusCode());

            // Valid HARD quiz with 4 distinct options and varied categories.
            fakeGeminiClient.calls.clear();
            fakeGeminiClient.nextResponse = """
                    {
                      "questions": [
                        {
                          "question": "What is the worst-case height of an AVL tree with n nodes?",
                          "options": ["O(1)", "O(log n)", "O(n)", "O(n log n)"],
                          "correctIndex": 1,
                          "explanation": "AVL balance factor keeps height logarithmic.",
                          "difficulty": "ADVANCED",
                          "questionCategory": "CONCEPTUAL"
                        },
                        {
                          "question": "Which traversal of a BST yields sorted order?",
                          "options": ["Preorder", "Inorder", "Postorder", "Level-order"],
                          "correctIndex": 1,
                          "explanation": "Inorder visits left subtree, root, then right subtree.",
                          "difficulty": "ADVANCED",
                          "questionCategory": "APPLICATION"
                        }
                      ]
                    }
                    """;
            HttpResponse<String> genResp = send(
                    owner.token(), "POST", "/api/ai/quizzes/generate",
                    "{\"subjectId\":" + subjectId + ",\"topic\":\"" + quizTopic + "\",\"difficulty\":\"HARD\",\"questionCount\":2}"
            );
            assertEquals(200, genResp.statusCode());
            JsonNode genJson = readJson(genResp.body());
            long quizId = genJson.path("quizId").asLong();
            assertEquals("ADVANCED", genJson.path("difficulty").asText());
            assertTrue(genJson.path("academicLevel").asText().contains("Semester 5"));
            assertTrue(genJson.path("questions").get(0).path("correctIndex").isMissingNode());
            assertTrue(genJson.path("questions").get(0).path("explanation").isMissingNode());
            assertEquals("CONCEPTUAL", genJson.path("questions").get(0).path("questionCategory").asText());

            // Prompt contains academic level and no PII.
            String quizPrompt = fakeGeminiClient.calls.get(0).turns().get(0).text();
            assertTrue(quizPrompt.contains("Semester 5"));
            assertFalse(quizPrompt.contains(owner.email()));

            // GET before submit still hides answers.
            HttpResponse<String> beforeSubmitGet = send(owner.token(), "GET", "/api/ai/quizzes/" + quizId, null);
            assertEquals(200, beforeSubmitGet.statusCode());
            assertTrue(readJson(beforeSubmitGet.body()).path("questions").get(0).path("correctIndex").isMissingNode());

            // Out-of-range answer index -> 400.
            assertEquals(400, send(owner.token(), "POST", "/api/ai/quizzes/" + quizId + "/submit",
                    "{\"selectedIndices\":[1,9]}").statusCode());

            // Other student cannot view or submit -> 404.
            assertEquals(404, send(other.token(), "GET", "/api/ai/quizzes/" + quizId, null).statusCode());
            assertEquals(404, send(other.token(), "POST", "/api/ai/quizzes/" + quizId + "/submit",
                    "{\"selectedIndices\":[1,1]}").statusCode());

            // Submit 1 correct, 1 incorrect -> 50.0% + detailed feedback.
            HttpResponse<String> submitResp = send(
                    owner.token(), "POST", "/api/ai/quizzes/" + quizId + "/submit",
                    "{\"selectedIndices\":[1,0]}"
            );
            assertEquals(200, submitResp.statusCode());
            JsonNode submitJson = readJson(submitResp.body());
            assertEquals(1, submitJson.path("score").asInt());
            assertEquals(2, submitJson.path("maxScore").asInt());
            assertEquals(50.0, submitJson.path("percentage").asDouble());
            assertFalse(submitJson.path("overallFeedback").asText().isBlank());
            assertTrue(submitJson.path("results").get(0).path("feedback").asText().startsWith("Correct!"));
            assertTrue(submitJson.path("results").get(1).path("feedback").asText().startsWith("Incorrect"));
            assertTrue(submitJson.path("results").get(1).path("feedback").asText().contains("Inorder"));

            // Quiz appears in owner's history, not other's.
            HttpResponse<String> ownerList = send(owner.token(), "GET", "/api/ai/quizzes", null);
            assertEquals(200, ownerList.statusCode());
            assertTrue(readJson(ownerList.body()).size() >= 1);
            assertEquals(0, readJson(send(other.token(), "GET", "/api/ai/quizzes", null).body()).size());

            // Second generation of same quiz hits cache even if Gemini is disabled.
            fakeGeminiClient.ready = false;
            HttpResponse<String> cachedQuizResp = send(
                    owner.token(), "POST", "/api/ai/quizzes/generate",
                    "{\"subjectId\":" + subjectId + ",\"topic\":\"" + quizTopic + "\",\"difficulty\":\"HARD\",\"questionCount\":2}"
            );
            assertEquals(200, cachedQuizResp.statusCode());
            assertTrue(readJson(cachedQuizResp.body()).path("cached").asBoolean());
            assertEquals("AI_CACHE", readJson(cachedQuizResp.body()).path("source").asText());
        } finally {
            jdbcTemplate.update("DELETE FROM student_profiles WHERE user_id = ?", owner.userId());
        }
    }

    @Test
    void careerGuidanceStudyRecommendationsAndAssistantSupportContextFallbackIsolationAndCaching()
            throws Exception {
        Account owner = registerAccount();
        Account other = registerAccount();

        Integer branchId = jdbcTemplate.queryForObject(
                "SELECT branch_id FROM branches ORDER BY branch_id LIMIT 1", Integer.class);
        Integer sem5Id = jdbcTemplate.queryForObject(
                "SELECT semester_id FROM semesters WHERE semester_number = 5", Integer.class);
        jdbcTemplate.update(
                """
                INSERT INTO student_profiles
                    (user_id, branch_id, semester_id, interests, existing_skills, career_goal, daily_study_hours)
                VALUES (?, ?, ?, 'Cloud Architecture, Microservices', 'Java', 'Software Engineer', 3.0)
                """,
                owner.userId(), branchId, sem5Id
        );

        long careerId = createCareer("Cloud Systems Engineer " + UUID.randomUUID(), "Build distributed cloud services.");
        trackCareer(careerId);
        Integer javaSkillId = jdbcTemplate.queryForObject(
                "SELECT skill_id FROM skills WHERE skill_name = 'Java'", Integer.class);
        Integer sqlSkillId = jdbcTemplate.queryForObject(
                "SELECT skill_id FROM skills WHERE skill_name = 'SQL'", Integer.class);
        Integer gitSkillId = jdbcTemplate.queryForObject(
                "SELECT skill_id FROM skills WHERE skill_name = 'Git'", Integer.class);
        jdbcTemplate.update(
                "INSERT INTO career_skills (career_id, skill_id, importance, recommended_level) VALUES (?, ?, 'ESSENTIAL', 'INTERMEDIATE')",
                careerId, javaSkillId
        );
        jdbcTemplate.update(
                "INSERT INTO career_skills (career_id, skill_id, importance, recommended_level) VALUES (?, ?, 'ESSENTIAL', 'INTERMEDIATE')",
                careerId, sqlSkillId
        );
        jdbcTemplate.update(
                "INSERT INTO career_skills (career_id, skill_id, importance, recommended_level) VALUES (?, ?, 'IMPORTANT', 'INTERMEDIATE')",
                careerId, gitSkillId
        );
        jdbcTemplate.update(
                "INSERT INTO student_skills (user_id, skill_id, proficiency, learning_status) VALUES (?, ?, 'BEGINNER', 'LEARNING')",
                owner.userId(), gitSkillId
        );

        long roadmapId = createRoadmap(owner.userId(), "Cloud Readiness Roadmap");
        jdbcTemplate.update(
                """
                INSERT INTO study_tasks
                    (user_id, roadmap_id, task_title, scheduled_date, estimated_minutes, priority, status)
                VALUES (?, ?, 'Practice SQL Joins', CURRENT_DATE, 45, 'HIGH', 'PENDING')
                """,
                owner.userId(), roadmapId
        );
        jdbcTemplate.update(
                """
                INSERT INTO study_schedules
                    (user_id, title, description, study_date, start_time, end_time, status)
                VALUES (?, 'Evening Cloud Revision', 'Review notes', DATEADD('DAY', 1, CURRENT_DATE), '18:00:00', '19:00:00', 'PENDING')
                """,
                owner.userId()
        );
        Integer subjectId = jdbcTemplate.queryForObject(
                "SELECT subject_id FROM branch_semester_subjects ORDER BY subject_id LIMIT 1", Integer.class);

        try {
            // --- 1. Career Guidance & Skill Recommendations ---
            assertEquals(404, send(owner.token(), "POST", "/api/ai/career-guidance",
                    "{\"careerId\":999999}").statusCode());
            assertEquals(404, send(owner.token(), "POST", "/api/ai/recommendations/skills",
                    "{\"careerId\":999999}").statusCode());

            // Disabled AI -> deterministic DB fallbacks.
            fakeGeminiClient.ready = false;
            HttpResponse<String> dbCareerResp = send(
                    owner.token(), "POST", "/api/ai/career-guidance",
                    "{\"careerId\":" + careerId + "}"
            );
            assertEquals(200, dbCareerResp.statusCode());
            JsonNode dbCareerJson = readJson(dbCareerResp.body());
            assertEquals("DATABASE", dbCareerJson.path("source").asText());
            assertTrue(dbCareerJson.path("academicLevel").asText().contains("Semester 5"));
            assertEquals(1, dbCareerJson.path("matchedSkills").size());
            assertEquals(1, dbCareerJson.path("missingSkills").size());
            assertTrue(dbCareerJson.path("recommendedCareerPaths").size() >= 1);
            assertFalse(dbCareerJson.path("nextSteps").isEmpty());

            HttpResponse<String> dbSkillResp = send(
                    owner.token(), "POST", "/api/ai/recommendations/skills",
                    "{\"careerId\":" + careerId + "}"
            );
            assertEquals(200, dbSkillResp.statusCode());
            assertEquals("DATABASE", readJson(dbSkillResp.body()).path("source").asText());
            assertEquals(2, readJson(dbSkillResp.body()).path("recommendations").size());

            // Invalid Gemini JSON -> 502 and not cached.
            fakeGeminiClient.ready = true;
            fakeGeminiClient.nextResponse = "{\"fitSummary\":\"\",\"nextSteps\":[]}";
            assertEquals(502, send(owner.token(), "POST", "/api/ai/career-guidance",
                    "{\"careerId\":" + careerId + "}").statusCode());
            fakeGeminiClient.nextResponse = """
                    {
                      "fitSummary": "A general response.",
                      "recommendedCareerPaths": [],
                      "nextSteps": ["Study more."],
                      "recommendedProjects": [],
                      "interviewFocusAreas": []
                    }
                    """;
            assertEquals(502, send(owner.token(), "POST", "/api/ai/career-guidance",
                    "{\"careerId\":" + careerId + ",\"question\":\"How should I prepare?\"}").statusCode());

            fakeGeminiClient.nextResponse = """
                    {
                      "summary": "Focus on the current skill gaps.",
                      "recommendations": [
                        {"skillName": "SQL", "priority": "HIGH", "estimatedHours": 8,
                         "actionSteps": [], "practiceProject": ""}
                      ]
                    }
                    """;
            assertEquals(502, send(owner.token(), "POST", "/api/ai/recommendations/skills",
                    "{\"careerId\":" + careerId + "}").statusCode());
            fakeGeminiClient.nextResponse = """
                    {
                      "summary": "Build SQL and Java delivery skills for the target role.",
                      "recommendations": [
                        {"skillName": "SQL", "priority": "HIGH", "estimatedHours": 8,
                         "actionSteps": ["Practice joins", "Review indexes"],
                         "practiceProject": "Build a normalized catalog query API"}
                      ]
                    }
                    """;
            HttpResponse<String> aiSkillResp = send(owner.token(), "POST", "/api/ai/recommendations/skills",
                    "{\"careerId\":" + careerId + "}");
            assertEquals(200, aiSkillResp.statusCode());
            assertEquals(1, readJson(aiSkillResp.body()).path("recommendations").size());

            // Valid Gemini career guidance -> cached on repeat, excludes PII.
            fakeGeminiClient.calls.clear();
            fakeGeminiClient.nextResponse = """
                    {
                      "fitSummary": "Strong Java foundation for Semester 5; focus next on SQL and Git.",
                      "recommendedCareerPaths": [
                        {
                          "careerName": "Cloud Systems Engineer",
                          "matchReason": "Matches your Java skill and Cloud Architecture interests."
                        }
                      ],
                      "nextSteps": ["Complete SQL query optimization", "Finish Git branching workflow"],
                      "recommendedProjects": ["Containerized REST API with PostgreSQL"],
                      "interviewFocusAreas": ["SQL indexing", "Concurrency in Java"]
                    }
                    """;
            HttpResponse<String> aiCareerResp = send(
                    owner.token(), "POST", "/api/ai/career-guidance",
                    "{\"careerId\":" + careerId + ",\"question\":\"How do I prepare for internships?\"}"
            );
            assertEquals(200, aiCareerResp.statusCode());
            JsonNode aiCareerJson = readJson(aiCareerResp.body());
            assertEquals("DATABASE_PLUS_AI", aiCareerJson.path("source").asText());
            assertEquals(1, aiCareerJson.path("recommendedCareerPaths").size());
            assertEquals(1, fakeGeminiClient.calls.size());
            String careerPrompt = fakeGeminiClient.calls.get(0).turns().get(0).text();
            assertTrue(careerPrompt.contains("Cloud Architecture"));
            assertTrue(careerPrompt.contains("Semester: 5"));
            assertFalse(careerPrompt.contains(owner.email()));

            // Repeat hits AI_CACHE.
            HttpResponse<String> cachedCareerResp = send(
                    owner.token(), "POST", "/api/ai/career-guidance",
                    "{\"careerId\":" + careerId + ",\"question\":\"How do I prepare for internships?\"}"
            );
            assertEquals(200, cachedCareerResp.statusCode());
            assertTrue(readJson(cachedCareerResp.body()).path("cached").asBoolean());
            assertEquals("AI_CACHE", readJson(cachedCareerResp.body()).path("source").asText());
            assertEquals(1, fakeGeminiClient.calls.size());

            // --- 2. Personalized Study Recommendations ---
            fakeGeminiClient.ready = false;
            HttpResponse<String> dbStudyResp = send(
                    owner.token(), "POST", "/api/ai/recommendations/study", "{}"
            );
            assertEquals(200, dbStudyResp.statusCode());
            JsonNode dbStudyJson = readJson(dbStudyResp.body());
            assertEquals("DATABASE", dbStudyJson.path("source").asText());
            assertEquals(1, dbStudyJson.path("pendingTasksCount").asInt());
            assertEquals(1, dbStudyJson.path("upcomingSchedulesCount").asInt());
            assertTrue(dbStudyJson.path("recommendations").size() >= 1);
            assertFalse(dbStudyJson.path("weeklyPriorities").isEmpty());
            assertFalse(dbStudyJson.path("pacingTips").isEmpty());

            fakeGeminiClient.ready = true;
            fakeGeminiClient.nextResponse = "{\"summary\":\"\",\"recommendations\":[]}";
            assertEquals(502, send(owner.token(), "POST", "/api/ai/recommendations/study", "{}").statusCode());
            fakeGeminiClient.nextResponse = """
                    {
                      "summary": "A study plan.",
                      "weeklyPriorities": ["Review SQL."],
                      "pacingTips": [],
                      "recommendations": [
                        {"title": "Review SQL", "priority": "HIGH",
                         "suggestedMinutes": 45, "reason": "A scheduled task.",
                         "action": "Solve five join queries."}
                      ]
                    }
                    """;
            assertEquals(502, send(owner.token(), "POST", "/api/ai/recommendations/study", "{}").statusCode());

            fakeGeminiClient.calls.clear();
            fakeGeminiClient.nextResponse = """
                    {
                      "summary": "Prioritize your pending SQL task and upcoming evening revision block.",
                      "weeklyPriorities": ["Finish SQL Joins task", "Advance Git to Intermediate"],
                      "pacingTips": ["Use 45-minute deep-work blocks within your 3.0h daily target."],
                      "recommendations": [
                        {
                          "title": "Complete Practice SQL Joins",
                          "priority": "HIGH",
                          "suggestedMinutes": 45,
                          "reason": "Pending high-priority task aligned with your career gap.",
                          "action": "Solve 5 join queries and mark the task completed."
                        }
                      ]
                    }
                    """;
            HttpResponse<String> aiStudyResp = send(
                    owner.token(), "POST", "/api/ai/recommendations/study", "{}"
            );
            assertEquals(200, aiStudyResp.statusCode());
            JsonNode aiStudyJson = readJson(aiStudyResp.body());
            assertEquals("DATABASE_PLUS_AI", aiStudyJson.path("source").asText());
            assertEquals(2, aiStudyJson.path("weeklyPriorities").size());
            String studyPrompt = fakeGeminiClient.calls.get(0).turns().get(0).text();
            assertTrue(studyPrompt.contains("Practice SQL Joins"));
            assertTrue(studyPrompt.contains("Evening Cloud Revision"));
            assertFalse(studyPrompt.contains(owner.email()));

            // Repeat hits AI_CACHE.
            HttpResponse<String> cachedStudyResp = send(
                    owner.token(), "POST", "/api/ai/recommendations/study", "{}"
            );
            assertEquals(200, cachedStudyResp.statusCode());
            assertTrue(readJson(cachedStudyResp.body()).path("cached").asBoolean());
            assertEquals(1, fakeGeminiClient.calls.size());

            // Verify tasks and schedules were never mutated.
            assertEquals(1, jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM study_tasks WHERE user_id = ?", Integer.class, owner.userId()));
            assertEquals(1, jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM study_schedules WHERE user_id = ?", Integer.class, owner.userId()));

            // --- 3. Academic Assistant Context, Validation & Isolation ---
            assertEquals(404, send(owner.token(), "POST", "/api/ai/assistant/chat",
                    "{\"message\":\"Hi\",\"subjectId\":999999}").statusCode());
            assertEquals(404, send(owner.token(), "POST", "/api/ai/assistant/chat",
                    "{\"message\":\"Hi\",\"careerId\":999999}").statusCode());

            fakeGeminiClient.calls.clear();
            fakeGeminiClient.nextResponse = "   ";
            assertEquals(502, send(owner.token(), "POST", "/api/ai/assistant/chat",
                    "{\"message\":\"Help me plan\",\"subjectId\":" + subjectId + ",\"careerId\":" + careerId + "}").statusCode());

            fakeGeminiClient.nextResponse = "Focus on SQL joins first, then complete your Evening Cloud Revision.";
            HttpResponse<String> chatResp = send(
                    owner.token(), "POST", "/api/ai/assistant/chat",
                    "{\"message\":\"What should I study today?\",\"subjectId\":" + subjectId
                            + ",\"careerId\":" + careerId + ",\"includeProgressContext\":true}"
            );
            assertEquals(200, chatResp.statusCode());
            long convId = readJson(chatResp.body()).path("conversationId").asLong();
            String sysInstr = fakeGeminiClient.calls.get(1).systemInstruction();
            assertTrue(sysInstr.contains("Semester 5"));
            assertTrue(sysInstr.contains("Practice SQL Joins"));
            assertTrue(sysInstr.contains("Cloud Readiness Roadmap"));
            assertFalse(sysInstr.contains(owner.email()));
            assertFalse(sysInstr.contains(TEST_PASSWORD));

            fakeGeminiClient.nextResponse = "Here is some general study guidance.";
            HttpResponse<String> chatWithoutConsent = send(
                    owner.token(), "POST", "/api/ai/assistant/chat",
                    "{\"message\":\"Give me general engineering study advice.\"}"
            );
            assertEquals(200, chatWithoutConsent.statusCode());
            String noConsentInstruction =
                    fakeGeminiClient.calls.get(2).systemInstruction();
            assertFalse(noConsentInstruction.contains("Semester 5"));
            assertFalse(noConsentInstruction.contains("Practice SQL Joins"));
            assertFalse(noConsentInstruction.contains("Cloud Readiness Roadmap"));
            assertFalse(noConsentInstruction.contains("Student skills:"));

            // Other student is isolated from owner's conversation.
            assertEquals(404, send(other.token(), "GET", "/api/ai/assistant/conversations/" + convId, null).statusCode());
            assertEquals(404, send(other.token(), "POST", "/api/ai/assistant/chat",
                    "{\"conversationId\":" + convId + ",\"message\":\"Hijack\"}").statusCode());
            assertEquals(404, send(other.token(), "DELETE", "/api/ai/assistant/conversations/" + convId, null).statusCode());
        } finally {
            jdbcTemplate.update("DELETE FROM student_skills WHERE user_id = ?", owner.userId());
            jdbcTemplate.update("DELETE FROM student_profiles WHERE user_id = ?", owner.userId());
        }
    }

    @Test
    void usageDaoResilienceAndTutorPromptAndDataAccessExceptionHandler() {
        JdbcTemplate failingJdbc = new JdbcTemplate() {
            @Override
            public int update(String sql, Object... args) {
                throw new DataAccessResourceFailureException("Simulated missing ai_usage_logs table");
            }
        };
        AiUsageDAO resilientDao = new AiUsageDAO(failingJdbc);
        assertDoesNotThrow(() -> resilientDao.record(
                1L, "ASSISTANT_CHAT", "GEMINI", "gemini-3.5-flash-lite", 5, 0, 12L, "ERROR"));

        AiControllerExceptionHandler handler = new AiControllerExceptionHandler();
        ResponseEntity<ProblemDetail> dbErr = handler.handleDatabase(
                new DataAccessResourceFailureException("Table missing"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, dbErr.getStatusCode());
        assertEquals("AI database storage is unavailable. Verify database connectivity and migration V13.",
                dbErr.getBody().getDetail());

        AiContextService.StudentSnapshot snapshot = aiContextService.buildStudentSnapshot(1L, null, null, null);
        String tutorPrompt = AiPromptBuilder.assistantSystemInstruction(
                snapshot,
                "Semester 4, Computer Engineering",
                true);
        assertTrue(tutorPrompt.toLowerCase().contains("headings"));
        assertTrue(tutorPrompt.toLowerCase().contains("numbered steps"));
        assertTrue(tutorPrompt.toLowerCase().contains("practical engineering examples"));
    }

    @TestConfiguration
    static class FakeGeminiConfiguration {
        @Bean
        @Primary
        FakeGeminiClient fakeGeminiClient() {
            return new FakeGeminiClient();
        }

        @Bean
        @Primary
        ResourceUrlVerifier testResourceUrlVerifier() {
            return new ResourceUrlVerifier() {
                @Override
                public boolean supports(URI uri) {
                    return uri != null
                            && "https".equalsIgnoreCase(uri.getScheme())
                            && !UNREACHABLE_RESOURCE_HOSTS.contains(uri.getHost());
                }

                @Override
                public CompletableFuture<Boolean> verify(URI uri) {
                    return CompletableFuture.completedFuture(
                            supports(uri) && !UNREACHABLE_RESOURCE_URLS.contains(uri.toString()));
                }
            };
        }
    }

    static class FakeGeminiClient implements GeminiClient {
        volatile boolean ready = false;
        volatile String nextResponse = "{}";
        volatile RuntimeException nextException = null;
        final List<GeminiRequest> calls = new ArrayList<>();

        void reset() {
            ready = false;
            nextResponse = "{}";
            nextException = null;
            calls.clear();
        }

        @Override
        public boolean isReady() {
            return ready;
        }

        @Override
        public String modelName() {
            return "gemini-3.5-flash-lite";
        }

        @Override
        public GeminiResponse generate(GeminiRequest request) {
            if (!ready) {
                throw new AiUnavailableException("Gemini AI is disabled in test.");
            }
            calls.add(request);
            if (nextException != null) {
                throw nextException;
            }
            return new GeminiResponse(nextResponse, modelName(), 12, 24);
        }
    }
}
