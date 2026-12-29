package com.smartengineering.backend.ai.prompt;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.backend.ai.context.AiContextDAO.CareerContext;
import com.smartengineering.backend.ai.context.AiContextDAO.RoadmapContext;
import com.smartengineering.backend.ai.context.AiContextDAO.StudentProfileContext;
import com.smartengineering.backend.ai.context.AiContextDAO.StudentSkillContext;
import com.smartengineering.backend.ai.context.AiContextDAO.SubjectContext;
import com.smartengineering.backend.ai.context.AiContextDAO.TaskContext;
import com.smartengineering.backend.ai.context.AiContextService.StudentSnapshot;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiPromptBuilderTest {

    @Test
    void resourcePromptsPreserveRequestedTopicAndSpecifyUsefulDirectResources() {
        for (String topic : List.of("Java", "Python", "Data Structures", "SQL", "Web Development")) {
            String prompt = AiPromptBuilder.resourcesPrompt(
                    topic, null, null, "Semester 4", "INTERMEDIATE", null, 8, true, List.of());

            assertTrue(prompt.contains("Topic: " + topic));
            assertTrue(prompt.contains("Match the requested topic, subject, and skill precisely."));
            assertTrue(prompt.contains("video tutorials (VIDEO), PDF/study notes (PDF), books (BOOK)"));
            assertTrue(prompt.contains("Oracle, Python.org, MDN, and W3Schools for documentation"));
            assertTrue(prompt.contains("MIT OpenCourseWare and NPTEL for notes"));
            assertTrue(prompt.contains("Google Books for books"));
            assertTrue(prompt.contains("official platform search page with the topic and language as query terms"));
            assertTrue(prompt.contains("Gemini suggestions are not independently verified."));
            assertTrue(prompt.contains("Coding Practice platforms, shown separately"));
            assertTrue(prompt.contains("Always include relevant Coding Practice resources"));
            assertTrue(prompt.contains("Java, Python, C, C++, SQL, JavaScript, and DSA recommendations"));
            assertTrue(prompt.contains("Data Structures and Algorithms recommendations"));
            assertTrue(prompt.contains("GeeksforGeeks (GEEKSFORGEEKS)"));
            assertTrue(prompt.contains("freeCodeCamp (FREECODECAMP)"));
            assertTrue(prompt.contains("generic platform homepages"));
            assertTrue(prompt.contains("Recommend a platform only when it actually provides the requested resource type"));
            assertTrue(prompt.contains("Do not force every listed platform into the results"));
            assertTrue(prompt.contains("Programming topic: yes"));
            assertTrue(prompt.contains("Never invent course names, problem IDs, repository paths, or URLs."));
            assertTrue(prompt.contains("explain in relevance why the specific resource helps"));
            assertTrue(prompt.contains("every recommendation must match it"));
            assertTrue(prompt.contains("applies to Learn and Understand resources only"));
        }
    }

    @Test
    void nonProgrammingPromptRequestsSubjectAppropriatePracticeInsteadOfCodingSites() {
        String prompt = AiPromptBuilder.resourcesPrompt(
                "Engineering Mathematics", "Engineering Mathematics", null,
                "Semester 2", "BEGINNER", "PDF", 4, false, List.of());

        assertTrue(prompt.contains("Programming topic: no"));
        assertTrue(prompt.contains("Khan Academy (KHAN_ACADEMY)"));
        assertTrue(prompt.contains("PhET (PHET)"));
        assertTrue(prompt.contains("do not recommend coding-practice sites"));
    }

    @Test
    void resourceResponseSchemaAllowsTheBooksFallbackPlatform() {
        JsonNode schema = new AiResponseSchemas(new ObjectMapper()).resourcesSchema();
        JsonNode platforms = schema.path("properties")
                .path("resources")
                .path("items")
                .path("properties")
                .path("platform")
                .path("enum");
        List<String> allowedPlatforms = new ArrayList<>();
        platforms.forEach(platform -> allowedPlatforms.add(platform.asText()));

        assertTrue(allowedPlatforms.contains("GOOGLE_BOOKS"));
    }

    @Test
    void studyAndAssessmentPromptsHonorTheRequestedTopicAndLearningChoices() {
        String notes = AiPromptBuilder.subjectNotesPrompt(
                "Operating Systems", "Process and memory management", "Deadlocks",
                "STANDARD", "Semester 4", List.of());
        assertTrue(notes.contains("Focus directly on the requested topic"));
        assertTrue(notes.contains("Topic focus: Deadlocks"));

        String explanation = AiPromptBuilder.explanationPrompt(
                "Paging", "INTERMEDIATE", null, List.of());
        assertTrue(explanation.contains("Directly answer the requested topic"));
        assertTrue(explanation.contains("Topic: Paging"));

        String quiz = AiPromptBuilder.quizPrompt(
                "AVL trees", "Data Structures", null, "Semester 4",
                "ADVANCED", 3, List.of());
        assertTrue(quiz.contains("match the requested difficulty"));
        assertTrue(quiz.contains("Do not mix difficulty levels"));

        String practice = AiPromptBuilder.practiceQuestionsPrompt(
                "SQL joins", "DBMS", null, "Semester 4",
                "BEGINNER", "NUMERICAL", 2);
        assertTrue(practice.contains("exactly the requested question type and difficulty"));
        assertTrue(practice.contains("Topic: SQL joins"));
    }

    @Test
    void assistantPromptSharesAcademicContextOnlyWithExplicitConsent() {
        StudentProfileContext profile = new StudentProfileContext(
                1,
                "SHARED_BRANCH",
                "SHARED_BRANCH_CODE",
                5,
                5,
                "SHARED_INTERESTS",
                "SHARED_EXISTING_SKILLS",
                "SHARED_CAREER_GOAL",
                BigDecimal.valueOf(3)
        );
        SubjectContext subject = new SubjectContext(
                2,
                "SHARED_SUBJECT_CODE",
                "SHARED_SUBJECT_NAME",
                BigDecimal.valueOf(4),
                "SHARED_SUBJECT_DESCRIPTION",
                "SHARED_BRANCH",
                5
        );
        CareerContext career = new CareerContext(
                3, "SHARED_CAREER", "SHARED_CAREER_DESCRIPTION");
        StudentSkillContext skill = new StudentSkillContext(
                4,
                "SHARED_STUDENT_SKILL",
                "CORE",
                "INTERMEDIATE",
                "IN_PROGRESS"
        );
        RoadmapContext roadmap = new RoadmapContext(
                5, "SHARED_ROADMAP", null, null, null, null, "ACTIVE", List.of());
        TaskContext task = new TaskContext(
                6,
                "SHARED_TASK",
                LocalDate.of(2026, 12, 30),
                null,
                null,
                45,
                "HIGH",
                "PENDING"
        );
        StudentSnapshot snapshot = new StudentSnapshot(
                profile,
                List.of(subject),
                subject,
                career,
                List.of(),
                List.of(skill),
                null,
                roadmap,
                List.of(task),
                List.of(),
                null
        );

        String withoutConsent = AiPromptBuilder.assistantSystemInstruction(
                snapshot,
                "General undergraduate engineering",
                false
        );
        String withConsent = AiPromptBuilder.assistantSystemInstruction(
                snapshot,
                "Upper-division undergraduate (Semester 5 - SHARED_BRANCH)",
                true
        );

        for (String sharedValue : List.of(
                "SHARED_BRANCH",
                "SHARED_INTERESTS",
                "SHARED_EXISTING_SKILLS",
                "SHARED_CAREER_GOAL",
                "SHARED_SUBJECT_NAME",
                "SHARED_SUBJECT_DESCRIPTION",
                "SHARED_CAREER",
                "SHARED_STUDENT_SKILL",
                "SHARED_ROADMAP",
                "SHARED_TASK"
        )) {
            assertTrue(withConsent.contains(sharedValue), sharedValue);
            assertFalse(withoutConsent.contains(sharedValue), sharedValue);
        }
    }
}
