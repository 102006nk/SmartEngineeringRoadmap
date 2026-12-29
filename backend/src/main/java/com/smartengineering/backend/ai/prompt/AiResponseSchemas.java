package com.smartengineering.backend.ai.prompt;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

public final class AiResponseSchemas {

    private final ObjectMapper objectMapper;

    public AiResponseSchemas(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public JsonNode subjectNotesSchema() {
        ObjectNode defProps = objectMapper.createObjectNode();
        defProps.set("term", stringSchema());
        defProps.set("definition", stringSchema());
        ObjectNode definitionItem = objectSchema(defProps, "term", "definition");

        ObjectNode exampleProps = objectMapper.createObjectNode();
        exampleProps.set("title", stringSchema());
        exampleProps.set("explanation", stringSchema());
        ObjectNode exampleItem = objectSchema(exampleProps, "title", "explanation");

        ObjectNode props = objectMapper.createObjectNode();
        props.set("overview", stringSchema());
        props.set("keyConcepts", stringArraySchema());
        props.set("definitions", arrayOf(definitionItem));
        props.set("explanations", stringArraySchema());
        props.set("examples", arrayOf(exampleItem));
        props.set("formulasOrCode", stringArraySchema());
        props.set("examPoints", stringArraySchema());
        props.set("summary", stringSchema());
        return objectSchema(
                props,
                "overview", "keyConcepts", "definitions", "explanations",
                "examples", "formulasOrCode", "examPoints", "summary"
        );
    }

    public JsonNode explanationSchema() {
        ObjectNode props = objectMapper.createObjectNode();
        props.set("definition", stringSchema());
        props.set("intuition", stringSchema());
        props.set("stepByStep", stringArraySchema());
        props.set("workedExample", stringSchema());
        props.set("commonMistakes", stringArraySchema());
        props.set("relatedTopics", stringArraySchema());
        return objectSchema(
                props,
                "definition", "intuition", "stepByStep", "workedExample", "commonMistakes", "relatedTopics"
        );
    }

    public JsonNode resourcesSchema() {
        ObjectNode itemProps = objectMapper.createObjectNode();
        itemProps.set("title", stringSchema());
        itemProps.set("type", enumSchema(
                "VIDEO", "PDF", "BOOK", "WEBSITE", "COURSE", "DOCUMENTATION",
                "CODING_CHALLENGE", "TUTORIAL", "REPOSITORY", "EXERCISE",
                "SIMULATION", "QUIZ"
        ));
        itemProps.set("platform", enumSchema(
                "YOUTUBE", "LEETCODE", "HACKERRANK", "GEEKSFORGEEKS",
                "COURSERA", "UDEMY", "FREECODECAMP", "OFFICIAL_DOCUMENTATION",
                "W3SCHOOLS", "MDN_WEB_DOCS", "EDX", "PDF_NOTES", "GITHUB",
                "GOOGLE_BOOKS", "CODEWARS", "EXERCISM", "CODINGBAT", "KHAN_ACADEMY",
                "PHET", "BRILLIANT", "MIT_OCW", "NPTEL", "OTHER"
        ));
        itemProps.set("url", stringSchema());
        itemProps.set("description", stringSchema());
        itemProps.set("difficulty", enumSchema("BEGINNER", "INTERMEDIATE", "ADVANCED"));
        itemProps.set("estimatedMinutes", intSchema());
        itemProps.set("relevance", stringSchema());
        ObjectNode item = objectSchema(
                itemProps, "title", "type", "platform", "url", "description",
                "difficulty", "estimatedMinutes", "relevance"
        );

        ObjectNode rootProps = objectMapper.createObjectNode();
        rootProps.set("resources", arrayOf(item));
        return objectSchema(rootProps, "resources");
    }

    public JsonNode roadmapSchema() {
        ObjectNode milestoneProps = objectMapper.createObjectNode();
        milestoneProps.set("stage", stringSchema());
        milestoneProps.set("learningOrder", intSchema());
        milestoneProps.set("week", intSchema());
        milestoneProps.set("title", stringSchema());
        milestoneProps.set("focusSkill", stringSchema());
        milestoneProps.set("relatedSubject", stringSchema());
        milestoneProps.set("difficulty", enumSchema("BEGINNER", "INTERMEDIATE", "ADVANCED"));
        milestoneProps.set("estimatedHours", intSchema());
        milestoneProps.set("topics", stringArraySchema());
        milestoneProps.set("prerequisites", stringArraySchema());
        milestoneProps.set("whyImportant", stringSchema());
        milestoneProps.set("tasks", stringArraySchema());
        milestoneProps.set("miniProject", stringSchema());
        ObjectNode milestone = objectSchema(
                milestoneProps,
                "stage", "learningOrder", "week", "title", "focusSkill",
                "relatedSubject", "difficulty", "estimatedHours", "topics",
                "prerequisites", "whyImportant", "tasks", "miniProject"
        );

        ObjectNode rootProps = objectMapper.createObjectNode();
        rootProps.set("summary", stringSchema());
        rootProps.set("suggestedMilestones", arrayOf(milestone));
        return objectSchema(rootProps, "summary", "suggestedMilestones");
    }

    public JsonNode quizSchema() {
        ObjectNode questionProps = objectMapper.createObjectNode();
        questionProps.set("question", stringSchema());
        questionProps.set("options", stringArraySchema());
        questionProps.set("correctIndex", intSchema());
        questionProps.set("explanation", stringSchema());
        questionProps.set("difficulty", enumSchema("BEGINNER", "INTERMEDIATE", "ADVANCED"));
        questionProps.set("questionCategory", enumSchema("CONCEPTUAL", "APPLICATION", "PROBLEM_SOLVING"));
        ObjectNode question = objectSchema(
                questionProps,
                "question", "options", "correctIndex", "explanation", "difficulty", "questionCategory"
        );

        ObjectNode rootProps = objectMapper.createObjectNode();
        rootProps.set("questions", arrayOf(question));
        return objectSchema(rootProps, "questions");
    }

    public JsonNode practiceQuestionsSchema() {
        ObjectNode itemProps = objectMapper.createObjectNode();
        itemProps.set("question", stringSchema());
        itemProps.set("questionType", enumSchema("SHORT", "LONG", "NUMERICAL", "CODING", "CONCEPTUAL"));
        itemProps.set("difficulty", enumSchema("BEGINNER", "INTERMEDIATE", "ADVANCED"));
        itemProps.set("hints", stringArraySchema());
        itemProps.set("modelAnswer", stringSchema());
        itemProps.set("keyPoints", stringArraySchema());
        itemProps.set("estimatedMinutes", intSchema());
        ObjectNode item = objectSchema(
                itemProps,
                "question", "questionType", "difficulty", "hints", "modelAnswer", "keyPoints", "estimatedMinutes"
        );

        ObjectNode rootProps = objectMapper.createObjectNode();
        rootProps.set("questions", arrayOf(item));
        return objectSchema(rootProps, "questions");
    }

    public JsonNode careerGuidanceSchema() {
        ObjectNode careerPathProps = objectMapper.createObjectNode();
        careerPathProps.set("careerName", stringSchema());
        careerPathProps.set("matchReason", stringSchema());
        ObjectNode careerPathItem = objectSchema(careerPathProps, "careerName", "matchReason");

        ObjectNode props = objectMapper.createObjectNode();
        props.set("fitSummary", stringSchema());
        props.set("recommendedCareerPaths", arrayOf(careerPathItem));
        props.set("nextSteps", stringArraySchema());
        props.set("recommendedProjects", stringArraySchema());
        props.set("interviewFocusAreas", stringArraySchema());
        return objectSchema(
                props,
                "fitSummary", "recommendedCareerPaths", "nextSteps",
                "recommendedProjects", "interviewFocusAreas"
        );
    }

    public JsonNode skillRecommendationsSchema() {
        ObjectNode itemProps = objectMapper.createObjectNode();
        itemProps.set("skillName", stringSchema());
        itemProps.set("priority", enumSchema("HIGH", "MEDIUM", "LOW"));
        itemProps.set("estimatedHours", intSchema());
        itemProps.set("actionSteps", stringArraySchema());
        itemProps.set("practiceProject", stringSchema());
        ObjectNode item = objectSchema(
                itemProps,
                "skillName", "priority", "estimatedHours", "actionSteps", "practiceProject"
        );

        ObjectNode rootProps = objectMapper.createObjectNode();
        rootProps.set("summary", stringSchema());
        rootProps.set("recommendations", arrayOf(item));
        return objectSchema(rootProps, "summary", "recommendations");
    }

    public JsonNode studyRecommendationsSchema() {
        ObjectNode itemProps = objectMapper.createObjectNode();
        itemProps.set("title", stringSchema());
        itemProps.set("priority", enumSchema("HIGH", "MEDIUM", "LOW"));
        itemProps.set("suggestedMinutes", intSchema());
        itemProps.set("reason", stringSchema());
        itemProps.set("action", stringSchema());
        ObjectNode item = objectSchema(
                itemProps,
                "title", "priority", "suggestedMinutes", "reason", "action"
        );

        ObjectNode rootProps = objectMapper.createObjectNode();
        rootProps.set("summary", stringSchema());
        rootProps.set("weeklyPriorities", stringArraySchema());
        rootProps.set("pacingTips", stringArraySchema());
        rootProps.set("recommendations", arrayOf(item));
        return objectSchema(rootProps, "summary", "weeklyPriorities", "pacingTips", "recommendations");
    }

    private ObjectNode objectSchema(ObjectNode properties, String... required) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("type", "OBJECT");
        node.set("properties", properties);
        ArrayNode req = node.putArray("required");
        for (String field : required) {
            req.add(field);
        }
        return node;
    }

    private ObjectNode arrayOf(JsonNode itemSchema) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("type", "ARRAY");
        node.set("items", itemSchema);
        return node;
    }

    private ObjectNode stringArraySchema() {
        return arrayOf(stringSchema());
    }

    private ObjectNode stringSchema() {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("type", "STRING");
        return node;
    }

    private ObjectNode intSchema() {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("type", "INTEGER");
        return node;
    }

    private ObjectNode enumSchema(String... values) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("type", "STRING");
        ArrayNode enumValues = node.putArray("enum");
        for (String value : values) {
            enumValues.add(value);
        }
        return node;
    }
}
