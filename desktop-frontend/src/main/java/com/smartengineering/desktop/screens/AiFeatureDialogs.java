package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.Roadmap;
import com.smartengineering.desktop.service.AiApiService;
import com.smartengineering.desktop.service.AiApiService.AssistantChatRequest;
import com.smartengineering.desktop.service.AiApiService.CareerGuidanceRequest;
import com.smartengineering.desktop.service.AiApiService.CareerGuidanceResponse;
import com.smartengineering.desktop.service.AiApiService.CareerPathMatch;
import com.smartengineering.desktop.service.AiApiService.ConversationDetailResponse;
import com.smartengineering.desktop.service.AiApiService.ConversationMessage;
import com.smartengineering.desktop.service.AiApiService.ConversationSummary;
import com.smartengineering.desktop.service.AiApiService.ExplanationRequest;
import com.smartengineering.desktop.service.AiApiService.ExplanationResponse;
import com.smartengineering.desktop.service.AiApiService.NoteDefinition;
import com.smartengineering.desktop.service.AiApiService.NoteExample;
import com.smartengineering.desktop.service.AiApiService.PracticeQuestionItem;
import com.smartengineering.desktop.service.AiApiService.PracticeQuestionsRequest;
import com.smartengineering.desktop.service.AiApiService.PracticeQuestionsResponse;
import com.smartengineering.desktop.service.AiApiService.PublicQuizQuestion;
import com.smartengineering.desktop.service.AiApiService.QuizGenerateRequest;
import com.smartengineering.desktop.service.AiApiService.QuizGenerateResponse;
import com.smartengineering.desktop.service.AiApiService.QuizQuestionResult;
import com.smartengineering.desktop.service.AiApiService.QuizSubmitResponse;
import com.smartengineering.desktop.service.AiApiService.ResourceItem;
import com.smartengineering.desktop.service.AiApiService.ResourceRecommendRequest;
import com.smartengineering.desktop.service.AiApiService.ResourceRecommendResponse;
import com.smartengineering.desktop.service.AiApiService.RoadmapMilestone;
import com.smartengineering.desktop.service.AiApiService.RoadmapSuggestRequest;
import com.smartengineering.desktop.service.AiApiService.RoadmapSuggestResponse;
import com.smartengineering.desktop.service.AiApiService.SkillRecommendationItem;
import com.smartengineering.desktop.service.AiApiService.SkillRecommendationsRequest;
import com.smartengineering.desktop.service.AiApiService.SkillRecommendationsResponse;
import com.smartengineering.desktop.service.AiApiService.StudyRecommendationItem;
import com.smartengineering.desktop.service.AiApiService.StudyRecommendationsRequest;
import com.smartengineering.desktop.service.AiApiService.StudyRecommendationsResponse;
import com.smartengineering.desktop.service.AiApiService.SubjectNotesRequest;
import com.smartengineering.desktop.service.AiApiService.SubjectNotesResponse;
import com.smartengineering.desktop.service.StudentProfileApiService.SubjectOption;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URLDecoder;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class AiFeatureDialogs {

    private static final Set<String> PRACTICE_RESOURCE_PLATFORMS = Set.of(
            "LEETCODE", "HACKERRANK", "CODEWARS", "EXERCISM", "CODINGBAT"
    );
    private static final Set<String> SPLIT_ROLE_CODING_PLATFORMS = Set.of(
            "GEEKSFORGEEKS", "FREECODECAMP"
    );
    private static final Set<String> SPLIT_ROLE_CODING_TYPES = Set.of(
            "CODING_CHALLENGE", "EXERCISE"
    );
    private static final Map<String, Set<String>> NON_CODING_PRACTICE_TYPES = Map.of(
            "KHAN_ACADEMY", Set.of("EXERCISE", "QUIZ"),
            "PHET", Set.of("SIMULATION", "QUIZ"),
            "BRILLIANT", Set.of("EXERCISE", "QUIZ")
    );
    private static final Set<String> ONLINE_COURSE_PLATFORMS = Set.of(
            "COURSERA", "UDEMY", "EDX", "MIT_OCW", "NPTEL"
    );
    private static final List<String> RESOURCE_CATEGORY_ORDER = List.of(
            "VIDEO_TUTORIALS", "PDF_STUDY_NOTES", "BOOKS",
            "OFFICIAL_DOCUMENTATION", "ONLINE_COURSES", "CODING_PRACTICE"
    );

    private AiFeatureDialogs() {
    }

    private static String displayResourceCategory(String category) {
        return switch (category) {
            case "VIDEO_TUTORIALS" -> "Video Tutorials";
            case "PDF_STUDY_NOTES" -> "PDF / Study Notes";
            case "BOOKS" -> "Books";
            case "OFFICIAL_DOCUMENTATION" -> "Official Documentation";
            case "ONLINE_COURSES" -> "Online Courses";
            case "TUTORIALS" -> "Tutorials";
            case "CODING_PRACTICE" -> "Coding Practice Platforms";
            case "INTERACTIVE_PRACTICE" -> "Interactive Practice";
            default -> "Other Learning Resources";
        };
    }

    // 1, 2, 4: AI Subject Notes, Topic Explanations, Practice Questions & AI Quizzes
    public static void showSubjectStudyToolsDialog(
            Node owner,
            AiApiService aiApi,
            List<SubjectOption> subjects) {
        Dialog<Void> dialog = createDialog(owner, "AI Subject Study Tools", 780, 620);

        ComboBox<SubjectOption> subjectSelector = new ComboBox<>();
        if (subjects != null && !subjects.isEmpty()) {
            subjectSelector.getItems().setAll(subjects);
        }
        subjectSelector.setPromptText("Select branch-semester subject (optional)");
        subjectSelector.setMaxWidth(Double.MAX_VALUE);

        TextField customSubjectField = new TextField();
        customSubjectField.setPromptText("Or enter custom subject name (e.g., Operating Systems)");

        TextField topicField = new TextField();
        topicField.setPromptText("Topic (e.g., B-Trees, Deadlocks, Normalization)");

        ComboBox<String> difficultyBox = new ComboBox<>();
        difficultyBox.getItems().setAll("EASY", "MEDIUM", "HARD");
        difficultyBox.setValue("MEDIUM");

        ComboBox<String> depthBox = new ComboBox<>();
        depthBox.getItems().setAll("CONCISE", "STANDARD", "DETAILED");
        depthBox.setValue("STANDARD");

        Button notesButton = new Button("Subject Notes");
        notesButton.getStyleClass().add("primary-button");
        Button explainButton = new Button("Explain Topic");
        explainButton.getStyleClass().add("secondary-button");
        Button practiceButton = new Button("Practice Q&A");
        practiceButton.getStyleClass().add("secondary-button");
        Button quizButton = new Button("Start AI Quiz");
        quizButton.getStyleClass().add("secondary-button");

        ProgressIndicator spinner = createSpinner();
        Label statusLabel = createStatusBanner("Select a subject or enter a topic to begin.");

        VBox outputBox = new VBox(12);
        outputBox.getChildren().add(buildEmptyState(
                "Choose a Study Tool",
                "Select a subject or enter a topic above, then click Subject Notes, Explain Topic, Practice Q&A, or Start AI Quiz."));
        ScrollPane scroll = wrapScroll(outputBox);
        AtomicBoolean busy = new AtomicBoolean(false);

        notesButton.setOnAction(e -> {
            if (busy.get()) {
                return;
            }
            SubjectOption selected = subjectSelector.getValue();
            String customSubject = customSubjectField.getText() == null ? "" : customSubjectField.getText().trim();
            if (selected == null && customSubject.isBlank()) {
                setStatusBanner(statusLabel, "Please select a subject or enter a subject name.", true);
                return;
            }
            setBusy(busy, spinner, true, notesButton, explainButton, practiceButton, quizButton);
            setStatusBanner(statusLabel, "Generating AI subject notes...", false);
            aiApi.generateSubjectNotes(new SubjectNotesRequest(
                    customSubject.isBlank() && selected != null ? selected.subjectId() : null,
                    customSubject.isBlank() ? null : customSubject,
                    blankToNull(topicField.getText()),
                    difficultyBox.getValue(),
                    depthBox.getValue(),
                    false
            )).whenComplete((resp, err) -> Platform.runLater(() -> {
                setBusy(busy, spinner, false, notesButton, explainButton, practiceButton, quizButton);
                if (err != null) {
                    setStatusBanner(statusLabel, AiApiService.userMessage(err), true);
                    return;
                }
                setStatusBanner(statusLabel, "Loaded (" + resp.source()
                        + (resp.cached() ? ", cached" : "")
                        + (resp.model() == null ? "" : ", " + resp.model()) + ").", false);
                renderNotes(outputBox, resp);
            }));
        });

        explainButton.setOnAction(e -> {
            if (busy.get()) {
                return;
            }
            String topic = topicField.getText() == null ? "" : topicField.getText().trim();
            if (topic.isBlank()) {
                setStatusBanner(statusLabel, "Please enter a topic to explain.", true);
                return;
            }
            SubjectOption selected = subjectSelector.getValue();
            String customSubject = customSubjectField.getText() == null ? "" : customSubjectField.getText().trim();
            setBusy(busy, spinner, true, notesButton, explainButton, practiceButton, quizButton);
            setStatusBanner(statusLabel, "Generating detailed topic explanation...", false);
            aiApi.explainTopic(new ExplanationRequest(
                    customSubject.isBlank() && selected != null ? selected.subjectId() : null,
                    customSubject.isBlank() ? null : customSubject,
                    topic,
                    mapDifficultyToLevel(difficultyBox.getValue()),
                    false
            )).whenComplete((resp, err) -> Platform.runLater(() -> {
                setBusy(busy, spinner, false, notesButton, explainButton, practiceButton, quizButton);
                if (err != null) {
                    setStatusBanner(statusLabel, AiApiService.userMessage(err), true);
                    return;
                }
                setStatusBanner(statusLabel, "Explanation ready (" + resp.source() + ").", false);
                renderExplanation(outputBox, resp);
            }));
        });

        practiceButton.setOnAction(e -> {
            if (busy.get()) {
                return;
            }
            SubjectOption selected = subjectSelector.getValue();
            String customSubject = customSubjectField.getText() == null ? "" : customSubjectField.getText().trim();
            String topic = topicField.getText() == null ? "" : topicField.getText().trim();
            if (selected == null && customSubject.isBlank() && topic.isBlank()) {
                setStatusBanner(statusLabel, "Please select a subject or enter a topic.", true);
                return;
            }
            setBusy(busy, spinner, true, notesButton, explainButton, practiceButton, quizButton);
            setStatusBanner(statusLabel, "Generating practice questions...", false);
            aiApi.generatePracticeQuestions(new PracticeQuestionsRequest(
                    customSubject.isBlank() && selected != null ? selected.subjectId() : null,
                    customSubject.isBlank() ? null : customSubject,
                    null,
                    blankToNull(topic),
                    difficultyBox.getValue(),
                    "CONCEPTUAL",
                    4,
                    false
            )).whenComplete((resp, err) -> Platform.runLater(() -> {
                setBusy(busy, spinner, false, notesButton, explainButton, practiceButton, quizButton);
                if (err != null) {
                    setStatusBanner(statusLabel, AiApiService.userMessage(err), true);
                    return;
                }
                setStatusBanner(statusLabel, "Practice questions ready (" + resp.source() + ").", false);
                renderPracticeQuestions(outputBox, resp);
            }));
        });

        quizButton.setOnAction(e -> {
            if (busy.get()) {
                return;
            }
            SubjectOption selected = subjectSelector.getValue();
            String customSubject = customSubjectField.getText() == null ? "" : customSubjectField.getText().trim();
            String topic = topicField.getText() == null ? "" : topicField.getText().trim();
            if (selected == null && customSubject.isBlank() && topic.isBlank()) {
                setStatusBanner(statusLabel, "Please select a subject or enter a topic.", true);
                return;
            }
            setBusy(busy, spinner, true, notesButton, explainButton, practiceButton, quizButton);
            setStatusBanner(statusLabel, "Generating AI MCQ quiz...", false);
            aiApi.generateQuiz(new QuizGenerateRequest(
                    customSubject.isBlank() && selected != null ? selected.subjectId() : null,
                    customSubject.isBlank() ? null : customSubject,
                    null,
                    blankToNull(topic),
                    difficultyBox.getValue(),
                    5,
                    false
            )).whenComplete((resp, err) -> Platform.runLater(() -> {
                setBusy(busy, spinner, false, notesButton, explainButton, practiceButton, quizButton);
                if (err != null) {
                    setStatusBanner(statusLabel, AiApiService.userMessage(err), true);
                    return;
                }
                setStatusBanner(statusLabel, "Quiz #" + resp.quizId() + " ready (" + resp.questionCount() + " questions).", false);
                renderQuiz(outputBox, aiApi, resp, statusLabel);
            }));
        });

        HBox controls = new HBox(8, notesButton, explainButton, practiceButton, quizButton, spinner);
        controls.setAlignment(Pos.CENTER_LEFT);
        HBox optionsRow = new HBox(10,
                new Label("Difficulty:"), difficultyBox,
                new Label("Notes depth:"), depthBox);
        optionsRow.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(12,
                buildDialogHeader("AI Subject Study Tools",
                        "Structured notes, intuitive explanations, practice Q&A, and interactive quizzes"),
                subjectSelector, customSubjectField, topicField, optionsRow, controls, statusLabel, scroll);
        content.setPadding(new Insets(12));
        VBox.setVgrow(scroll, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    // 3: AI Learning Resource Recommendations
    public static void showResourceSuggestionsDialog(
            Node owner,
            AiApiService aiApi,
            String initialTopic) {
        showResourceSuggestionsDialog(
                owner,
                aiApi,
                initialTopic,
                List.of(),
                ""
        );
    }

    public static void showResourceSuggestionsDialog(
            Node owner,
            AiApiService aiApi,
            String initialTopic,
            List<SubjectOption> subjects,
            String subjectMessage) {
        Dialog<Void> dialog = createDialog(owner, "AI Learning Resource Suggestions", 740, 560);

        ComboBox<SubjectOption> subjectSelector = new ComboBox<>();
        if (subjects != null && !subjects.isEmpty()) {
            subjectSelector.getItems().setAll(subjects);
            subjectSelector.getSelectionModel().selectFirst();
        }
        subjectSelector.setPromptText("Select a subject from your profile (optional)");
        subjectSelector.setMaxWidth(Double.MAX_VALUE);
        TextField topicField = new TextField(initialTopic == null ? "" : initialTopic);
        topicField.setPromptText("Topic or skill (e.g., Data Structures, SQL Indexing)");
        ComboBox<String> difficultyBox = new ComboBox<>();
        difficultyBox.getItems().setAll("ANY", "BEGINNER", "INTERMEDIATE", "ADVANCED");
        difficultyBox.setValue("ANY");
        ComboBox<String> typeBox = new ComboBox<>();
        typeBox.getItems().setAll(
                "ANY", "VIDEO", "COURSE", "DOCUMENTATION", "BOOK", "WEBSITE", "PDF",
                "CODING_CHALLENGE", "TUTORIAL", "REPOSITORY", "EXERCISE", "SIMULATION", "QUIZ"
        );
        typeBox.setValue("ANY");
        ComboBox<String> learnPlatformBox = new ComboBox<>();
        learnPlatformBox.getItems().setAll(
                "All learn platforms", "YouTube", "GeeksforGeeks", "freeCodeCamp", "W3Schools",
                "MDN Web Docs", "Coursera", "edX",
                "Official documentation", "PDF / study notes", "Google Books", "GitHub",
                "MIT OpenCourseWare", "NPTEL", "Other", "Unlinked"
        );
        learnPlatformBox.setValue("All learn platforms");
        ComboBox<String> practicePlatformBox = new ComboBox<>();
        practicePlatformBox.getItems().setAll(
                "All practice platforms", "LeetCode", "HackerRank", "Codewars",
                "Exercism", "GeeksforGeeks", "freeCodeCamp", "CodingBat",
                "Khan Academy", "PhET", "Brilliant", "Other"
        );
        practicePlatformBox.setValue("All practice platforms");
        Button fetchButton = new Button("Get Recommendations");
        fetchButton.getStyleClass().add("primary-button");
        ProgressIndicator spinner = createSpinner();
        Label statusLabel = createStatusBanner(
                "Select a subject or enter a topic. Database and AI suggestions are labeled separately.");
        Label subjectMessageLabel = new Label(
                subjectMessage == null ? "" : subjectMessage
        );
        subjectMessageLabel.setWrapText(true);
        subjectMessageLabel.getStyleClass().add("ai-status-banner");
        subjectMessageLabel.setVisible(!subjectMessageLabel.getText().isBlank());
        subjectMessageLabel.setManaged(subjectMessageLabel.isVisible());
        VBox outputBox = new VBox(10);
        ScrollPane scroll = wrapScroll(outputBox);
        AtomicBoolean busy = new AtomicBoolean(false);
        AtomicReference<ResourceRecommendResponse> lastResponse = new AtomicReference<>();

        Runnable loadAction = () -> {
            if (busy.get()) {
                return;
            }
            String topic = topicField.getText() == null ? "" : topicField.getText().trim();
            SubjectOption selectedSubject = subjectSelector.getValue();
            if (selectedSubject == null && topic.isBlank()) {
                setStatusBanner(
                        statusLabel,
                        "Please select a subject or enter a topic.",
                        true
                );
                return;
            }
            String diff = "ANY".equals(difficultyBox.getValue()) ? null : difficultyBox.getValue();
            String type = "ANY".equals(typeBox.getValue()) ? null : typeBox.getValue();
            setBusy(busy, spinner, true, fetchButton);
            setStatusBanner(statusLabel, "Loading learning resource recommendations...", false);
            aiApi.recommendResources(buildResourceRecommendRequest(
                    selectedSubject,
                    topic,
                    diff,
                    type
            )).whenComplete((resp, err) -> Platform.runLater(() -> {
                setBusy(busy, spinner, false, fetchButton);
                if (err != null) {
                    String msg = AiApiService.userMessage(err);
                    setStatusBanner(statusLabel, msg, true);
                    outputBox.getChildren().setAll(buildEmptyState("Could Not Load Resources", msg));
                    return;
                }
                setStatusBanner(statusLabel, "Source: " + resp.source()
                        + (resp.cached() ? " (cached)" : "")
                        + (resp.aiAvailable() ? "" : " — Gemini disabled, showing DB resources"), false);
                lastResponse.set(resp);
                renderResources(outputBox, resp, learnPlatformBox.getValue(),
                        practicePlatformBox.getValue(), typeBox.getValue());
            }));
        };
        fetchButton.setOnAction(e -> loadAction.run());
        learnPlatformBox.setOnAction(e -> {
            ResourceRecommendResponse response = lastResponse.get();
            if (response != null) {
                renderResources(outputBox, response, learnPlatformBox.getValue(),
                        practicePlatformBox.getValue(), typeBox.getValue());
            }
        });
        practicePlatformBox.setOnAction(e -> {
            ResourceRecommendResponse response = lastResponse.get();
            if (response != null) {
                renderResources(outputBox, response, learnPlatformBox.getValue(),
                        practicePlatformBox.getValue(), typeBox.getValue());
            }
        });
        typeBox.setOnAction(e -> {
            ResourceRecommendResponse response = lastResponse.get();
            if (response != null) {
                renderResources(outputBox, response, learnPlatformBox.getValue(),
                        practicePlatformBox.getValue(), typeBox.getValue());
            }
        });

        HBox filtersRow = new HBox(
                8, new Label("Difficulty"), difficultyBox, new Label("Learn type"), typeBox);
        filtersRow.setAlignment(Pos.CENTER_LEFT);
        VBox learnPlatformFilter = new VBox(4, new Label("Learn platform"), learnPlatformBox);
        VBox practicePlatformFilter = new VBox(4, new Label("Practice platform"), practicePlatformBox);
        HBox platformFiltersRow = new HBox(12, learnPlatformFilter, practicePlatformFilter);
        platformFiltersRow.setAlignment(Pos.CENTER_LEFT);
        HBox actionRow = new HBox(8, fetchButton, spinner);
        actionRow.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(10,
                buildDialogHeader("AI Learning Resource Suggestions",
                        "Database resources first; AI suggestions and URL reachability are labeled separately"),
                subjectSelector,
                subjectMessageLabel,
                topicField,
                filtersRow,
                platformFiltersRow,
                actionRow,
                statusLabel,
                scroll);
        content.setPadding(new Insets(12));
        VBox.setVgrow(scroll, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        loadAction.run();
        dialog.showAndWait();
    }

    static ResourceRecommendRequest buildResourceRecommendRequest(
            SubjectOption subject,
            String topic,
            String difficulty,
            String type) {
        return new ResourceRecommendRequest(
                subject == null ? null : subject.subjectId(),
                null,
                blankToNull(topic),
                difficulty,
                type,
                8,
                false
        );
    }

    // 4: AI Roadmap Preview (Read-Only)
    public static void showRoadmapPreviewDialog(
            Node owner,
            AiApiService aiApi,
            Roadmap activeRoadmap) {
        Dialog<Void> dialog = createDialog(owner, "AI Roadmap Preview (Read-Only)", 760, 600);

        TextField careerGoalField = new TextField(
                activeRoadmap != null && activeRoadmap.careerPath() != null
                        ? activeRoadmap.careerPath()
                        : ""
        );
        careerGoalField.setPromptText("Target career (leave blank to use your profile career goal)");
        ComboBox<Integer> weeksBox = new ComboBox<>();
        weeksBox.getItems().setAll(4, 6, 8, 12, 16);
        weeksBox.setValue(8);
        Button generateButton = new Button("Preview AI Roadmap");
        generateButton.getStyleClass().add("primary-button");
        ProgressIndicator spinner = createSpinner();
        Label statusLabel = createStatusBanner("Advisory preview only — existing stored roadmaps are never modified.");
        VBox outputBox = new VBox(10);
        ScrollPane scroll = wrapScroll(outputBox);
        AtomicBoolean busy = new AtomicBoolean(false);

        Runnable loadAction = () -> {
            if (busy.get()) {
                return;
            }
            setBusy(busy, spinner, true, generateButton);
            setStatusBanner(statusLabel, "Generating personalized roadmap preview...", false);
            aiApi.suggestRoadmap(new RoadmapSuggestRequest(
                    null,
                    blankToNull(careerGoalField.getText()),
                    weeksBox.getValue(),
                    false
            )).whenComplete((resp, err) -> Platform.runLater(() -> {
                setBusy(busy, spinner, false, generateButton);
                if (err != null) {
                    setStatusBanner(statusLabel, AiApiService.userMessage(err), true);
                    return;
                }
                setStatusBanner(statusLabel, "Source: " + resp.source()
                        + (resp.cached() ? " (cached)" : "")
                        + " — " + resp.careerName(), false);
                renderRoadmapPreview(outputBox, resp);
            }));
        };
        generateButton.setOnAction(e -> loadAction.run());

        HBox row = new HBox(8, new Label("Weeks:"), weeksBox, generateButton, spinner);
        row.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(10,
                buildDialogHeader("AI Roadmap Preview (Read-Only)",
                        "Personalized stage-by-stage suggestions without altering your saved roadmap"),
                careerGoalField, row, statusLabel, scroll);
        content.setPadding(new Insets(12));
        VBox.setVgrow(scroll, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        loadAction.run();
        dialog.showAndWait();
    }

    // 5: AI Career Guidance
    public static void showCareerGuidanceDialog(
            Node owner,
            AiApiService aiApi,
            int careerId,
            String careerName) {
        Dialog<Void> dialog = createDialog(owner, "AI Career Guidance — " + careerName, 740, 580);

        TextField questionField = new TextField("How can I become job-ready for " + careerName + "?");
        Button askButton = new Button("Get Career Guidance");
        askButton.getStyleClass().add("primary-button");
        ProgressIndicator spinner = createSpinner();
        Label statusLabel = createStatusBanner("Loading career guidance...");
        VBox outputBox = new VBox(10);
        ScrollPane scroll = wrapScroll(outputBox);
        AtomicBoolean busy = new AtomicBoolean(false);

        Runnable loadAction = () -> {
            if (busy.get()) {
                return;
            }
            setBusy(busy, spinner, true, askButton);
            setStatusBanner(statusLabel, "Analyzing your profile & skill alignment...", false);
            aiApi.getCareerGuidance(new CareerGuidanceRequest(
                    careerId > 0 ? careerId : null,
                    blankToNull(questionField.getText()),
                    false
            )).whenComplete((resp, err) -> Platform.runLater(() -> {
                setBusy(busy, spinner, false, askButton);
                if (err != null) {
                    setStatusBanner(statusLabel, AiApiService.userMessage(err), true);
                    return;
                }
                setStatusBanner(statusLabel, "Source: " + resp.source()
                        + (resp.cached() ? " (cached)" : "")
                        + " | " + nonBlankOr(resp.academicLevel(), ""), false);
                renderCareerGuidance(outputBox, resp);
            }));
        };
        askButton.setOnAction(e -> loadAction.run());

        HBox row = new HBox(8, questionField, askButton, spinner);
        HBox.setHgrow(questionField, Priority.ALWAYS);
        row.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(10,
                buildDialogHeader("AI Career Guidance",
                        "Role alignment, skill gaps, and employability steps for " + careerName),
                row, statusLabel, scroll);
        content.setPadding(new Insets(12));
        VBox.setVgrow(scroll, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        loadAction.run();
        dialog.showAndWait();
    }

    // 6: AI Skill Improvement Recommendations
    public static void showSkillRecommendationsDialog(
            Node owner,
            AiApiService aiApi,
            int careerId,
            String careerName) {
        Dialog<Void> dialog = createDialog(owner, "AI Skill Recommendations — " + careerName, 740, 560);

        Button refreshButton = new Button("Refresh Recommendations");
        refreshButton.getStyleClass().add("secondary-button");
        ProgressIndicator spinner = createSpinner();
        Label statusLabel = createStatusBanner("Analyzing your skill gaps...");
        VBox outputBox = new VBox(10);
        ScrollPane scroll = wrapScroll(outputBox);
        AtomicBoolean busy = new AtomicBoolean(false);

        java.util.function.Consumer<Boolean> loadAction = refresh -> {
            if (busy.get()) {
                return;
            }
            setBusy(busy, spinner, true, refreshButton);
            setStatusBanner(statusLabel, "Computing skill gap recommendations...", false);
            aiApi.recommendSkills(new SkillRecommendationsRequest(
                    careerId > 0 ? careerId : null, refresh
            )).whenComplete((resp, err) -> Platform.runLater(() -> {
                setBusy(busy, spinner, false, refreshButton);
                if (err != null) {
                    setStatusBanner(statusLabel, AiApiService.userMessage(err), true);
                    return;
                }
                setStatusBanner(statusLabel, "Source: " + resp.source()
                        + (resp.cached() ? " (cached)" : ""), false);
                renderSkillRecommendations(outputBox, resp);
            }));
        };
        refreshButton.setOnAction(e -> loadAction.accept(true));

        HBox row = new HBox(10, statusLabel, refreshButton, spinner);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        row.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(10,
                buildDialogHeader("AI Skill Recommendations",
                        "Missing skills and practical next steps for " + careerName),
                row, scroll);
        content.setPadding(new Insets(12));
        VBox.setVgrow(scroll, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        loadAction.accept(false);
        dialog.showAndWait();
    }

    // 7 & 9: AI Personalized Study Recommendations & Weekly Priorities (Read-Only)
    public static void showStudyPlanDialog(Node owner, AiApiService aiApi) {
        Dialog<Void> dialog = createDialog(owner, "AI Study Plan & Weekly Priorities (Read-Only)", 740, 580);

        Button refreshButton = new Button("Refresh Plan");
        refreshButton.getStyleClass().add("secondary-button");
        ProgressIndicator spinner = createSpinner();
        Label statusLabel = createStatusBanner("Analyzing your tasks, schedules, and progress...");
        VBox outputBox = new VBox(10);
        ScrollPane scroll = wrapScroll(outputBox);
        AtomicBoolean busy = new AtomicBoolean(false);

        java.util.function.Consumer<Boolean> loadAction = refresh -> {
            if (busy.get()) {
                return;
            }
            setBusy(busy, spinner, true, refreshButton);
            setStatusBanner(statusLabel, "Building personalized study recommendations...", false);
            aiApi.recommendStudyPlan(new StudyRecommendationsRequest(LocalDate.now(), refresh))
                    .whenComplete((resp, err) -> Platform.runLater(() -> {
                        setBusy(busy, spinner, false, refreshButton);
                        if (err != null) {
                            setStatusBanner(statusLabel, AiApiService.userMessage(err), true);
                            return;
                        }
                        setStatusBanner(statusLabel, "Source: " + resp.source()
                                + (resp.cached() ? " (cached)" : "")
                                + " | Read-only advice (tasks/schedules untouched).", false);
                        renderStudyPlan(outputBox, resp);
                    }));
        };
        refreshButton.setOnAction(e -> loadAction.accept(true));

        HBox row = new HBox(10, statusLabel, refreshButton, spinner);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        row.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(10,
                buildDialogHeader("AI Study Plan & Weekly Priorities",
                        "Daily and weekly study recommendations based on your pending tasks and progress"),
                row, scroll);
        content.setPadding(new Insets(12));
        VBox.setVgrow(scroll, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        loadAction.accept(false);
        dialog.showAndWait();
    }

    // 8 & 10: AI Academic Assistant (Multi-turn Chat)
    public static void showAssistantDialog(Node owner, AiApiService aiApi) {
        Dialog<Void> dialog = createDialog(owner, "AI Academic Assistant", 780, 620);

        ComboBox<ConversationSummary> historySelector = new ComboBox<>();
        historySelector.setPromptText("Previous conversations");
        historySelector.setMaxWidth(Double.MAX_VALUE);
        Button newChatButton = new Button("New Chat");
        newChatButton.getStyleClass().add("secondary-button");
        Button deleteChatButton = new Button("Delete");
        deleteChatButton.getStyleClass().add("secondary-button");

        CheckBox includeAcademicContext = createAcademicContextConsentControl();
        Label privacyDisclosure = createAcademicContextPrivacyDisclosure();
        VBox consentControl = new VBox(4, includeAcademicContext, privacyDisclosure);

        VBox transcript = new VBox(10);
        transcript.setPadding(new Insets(6));
        transcript.getChildren().add(buildEmptyState(
                "Ask Pathfinder AI Anything",
                "Try: \"Explain Dijkstra's algorithm with an example\" or \"What should I study this week?\""));
        ScrollPane scroll = wrapScroll(transcript);
        transcript.heightProperty().addListener((obs, o, n) -> Platform.runLater(() -> scroll.setVvalue(1.0)));

        TextArea inputArea = new TextArea();
        inputArea.setPromptText("Ask about subjects, skills, roadmaps, study tasks, or career prep... (Enter to send, Shift+Enter for new line)");
        inputArea.setPrefRowCount(3);
        inputArea.setWrapText(true);

        Button sendButton = new Button("Send");
        sendButton.getStyleClass().add("primary-button");
        ProgressIndicator spinner = createSpinner();
        Label statusLabel = createStatusBanner("Ready.");

        AtomicBoolean busy = new AtomicBoolean(false);
        AtomicLong activeConversationId = new AtomicLong(0);

        Runnable refreshConversations = () -> aiApi.listConversations()
                .whenComplete((list, err) -> Platform.runLater(() -> {
                    if (err == null && list != null) {
                        historySelector.getItems().setAll(list);
                    }
                }));

        historySelector.valueProperty().addListener((obs, oldVal, selected) -> {
            if (selected == null || busy.get()) {
                return;
            }
            activeConversationId.set(selected.conversationId());
            setBusy(busy, spinner, true, sendButton, newChatButton, deleteChatButton);
            setStatusBanner(statusLabel, "Loading conversation...", false);
            aiApi.getConversation(selected.conversationId())
                    .whenComplete((detail, err) -> Platform.runLater(() -> {
                        setBusy(busy, spinner, false, sendButton, newChatButton, deleteChatButton);
                        if (err != null) {
                            setStatusBanner(statusLabel, AiApiService.userMessage(err), true);
                            return;
                        }
                        setStatusBanner(statusLabel, "Conversation loaded.", false);
                        renderConversation(transcript, detail);
                    }));
        });

        newChatButton.setOnAction(e -> {
            activeConversationId.set(0);
            historySelector.getSelectionModel().clearSelection();
            transcript.getChildren().setAll(buildEmptyState(
                    "New Conversation",
                    "Ask a question below to start a new study session."));
            setStatusBanner(statusLabel, "Started a new conversation.", false);
        });

        deleteChatButton.setOnAction(e -> {
            long convId = activeConversationId.get();
            if (convId <= 0 || busy.get()) {
                return;
            }
            setBusy(busy, spinner, true, sendButton, newChatButton, deleteChatButton);
            aiApi.deleteConversation(convId).whenComplete((ignored, err) -> Platform.runLater(() -> {
                setBusy(busy, spinner, false, sendButton, newChatButton, deleteChatButton);
                if (err != null) {
                    setStatusBanner(statusLabel, AiApiService.userMessage(err), true);
                    return;
                }
                activeConversationId.set(0);
                transcript.getChildren().setAll(buildEmptyState(
                        "Conversation Deleted",
                        "Ask a new question below whenever you are ready."));
                setStatusBanner(statusLabel, "Conversation deleted.", false);
                refreshConversations.run();
            }));
        });

        Runnable sendAction = () -> {
            if (busy.get()) {
                return;
            }
            String message = inputArea.getText() == null ? "" : inputArea.getText().trim();
            if (message.isBlank()) {
                setStatusBanner(statusLabel, "Please enter a question.", true);
                return;
            }
            if (transcript.getChildren().size() == 1
                    && transcript.getChildren().get(0).getStyleClass().contains("ai-empty-state")) {
                transcript.getChildren().clear();
            }
            long convId = activeConversationId.get();
            inputArea.clear();
            appendChatTurn(transcript, "You", message);
            HBox typingBubble = appendTypingTurn(transcript);
            setBusy(busy, spinner, true, sendButton, newChatButton, deleteChatButton);
            setStatusBanner(statusLabel, "Pathfinder AI is thinking...", false);
            aiApi.assistantChat(buildAssistantChatRequest(
                    convId > 0 ? convId : null,
                    message,
                    includeAcademicContext.isSelected()
            )).whenComplete((resp, err) -> Platform.runLater(() -> {
                transcript.getChildren().remove(typingBubble);
                setBusy(busy, spinner, false, sendButton, newChatButton, deleteChatButton);
                if (err != null) {
                    String errMsg = AiApiService.userMessage(err);
                    setStatusBanner(statusLabel, errMsg, true);
                    appendErrorTurn(transcript, errMsg);
                    return;
                }
                activeConversationId.set(resp.conversationId());
                appendChatTurn(transcript, "Pathfinder AI", resp.reply());
                setStatusBanner(statusLabel, "Reply from " + nonBlankOr(resp.model(), "Gemini AI") + ".", false);
                refreshConversations.run();
            }));
        };
        sendButton.setOnAction(e -> sendAction.run());
        inputArea.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER && !event.isShiftDown()) {
                event.consume();
                sendAction.run();
            }
        });

        HBox topRow = new HBox(8, historySelector, newChatButton, deleteChatButton);
        HBox.setHgrow(historySelector, Priority.ALWAYS);
        HBox sendRow = new HBox(8, consentControl, sendButton, spinner);
        HBox.setHgrow(consentControl, Priority.ALWAYS);
        sendRow.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(10,
                buildDialogHeader("AI Academic Assistant",
                        "Your engineering study tutor with optional academic context sharing"),
                topRow, scroll, inputArea, sendRow, statusLabel);
        content.setPadding(new Insets(12));
        VBox.setVgrow(scroll, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        refreshConversations.run();
        dialog.showAndWait();
    }

    static CheckBox createAcademicContextConsentControl() {
        CheckBox consent = new CheckBox("Share my academic context with Pathfinder AI");
        consent.setSelected(false);
        return consent;
    }

    static Label createAcademicContextPrivacyDisclosure() {
        Label disclosure = new Label(
                "Your message and conversation history go to Google Gemini. If checked, "
                        + "your branch/semester, study hours, career goal/interests/skills, "
                        + "subjects/career details, skill proficiency/status, and roadmap, "
                        + "progress and pending-task details are also sent to generate replies. "
                        + "Unchecked keeps this account context out."
        );
        disclosure.setWrapText(true);
        disclosure.getStyleClass().add("body-muted");
        return disclosure;
    }

    static AssistantChatRequest buildAssistantChatRequest(
            Long conversationId,
            String message,
            boolean includeAcademicContext) {
        return new AssistantChatRequest(
                conversationId,
                message,
                null,
                null,
                includeAcademicContext
        );
    }

    // --- Renderers ---

    private static void renderNotes(VBox container, SubjectNotesResponse resp) {
        container.getChildren().clear();
        container.getChildren().add(sectionCard(resp.subjectTitle()
                        + (resp.academicLevel() == null ? "" : " (" + resp.academicLevel() + ")"),
                resp.overview()));
        if (resp.keyConcepts() != null && !resp.keyConcepts().isEmpty()) {
            container.getChildren().add(bulletCard("Key Concepts", resp.keyConcepts()));
        }
        if (resp.definitions() != null && !resp.definitions().isEmpty()) {
            VBox defs = cardBox("Definitions");
            for (NoteDefinition def : resp.definitions()) {
                Label l = new Label(def.term() + ": " + def.definition());
                l.setWrapText(true);
                defs.getChildren().add(l);
            }
            container.getChildren().add(defs);
        }
        if (resp.explanations() != null && !resp.explanations().isEmpty()) {
            container.getChildren().add(bulletCard("Detailed Explanations", resp.explanations()));
        }
        if (resp.examples() != null && !resp.examples().isEmpty()) {
            VBox exBox = cardBox("Examples");
            for (NoteExample ex : resp.examples()) {
                Label title = new Label(ex.title());
                title.getStyleClass().add("body-strong");
                Label body = new Label(ex.explanation());
                body.setWrapText(true);
                exBox.getChildren().addAll(title, body);
            }
            container.getChildren().add(exBox);
        }
        if (resp.formulasOrCode() != null && !resp.formulasOrCode().isEmpty()) {
            container.getChildren().add(bulletCard("Formulas / Code", resp.formulasOrCode()));
        }
        if (resp.examPoints() != null && !resp.examPoints().isEmpty()) {
            container.getChildren().add(bulletCard("Exam Takeaways", resp.examPoints()));
        }
        if (resp.summary() != null && !resp.summary().isBlank()) {
            container.getChildren().add(sectionCard("Summary", resp.summary()));
        }
    }

    private static void renderExplanation(VBox container, ExplanationResponse resp) {
        container.getChildren().clear();
        container.getChildren().add(sectionCard("Definition — " + resp.topic(), resp.definition()));
        if (resp.intuition() != null && !resp.intuition().isBlank()) {
            container.getChildren().add(sectionCard("Intuition", resp.intuition()));
        }
        if (resp.stepByStep() != null && !resp.stepByStep().isEmpty()) {
            container.getChildren().add(bulletCard("Step-by-Step", resp.stepByStep()));
        }
        if (resp.workedExample() != null && !resp.workedExample().isBlank()) {
            container.getChildren().add(sectionCard("Worked Example", resp.workedExample()));
        }
        if (resp.commonMistakes() != null && !resp.commonMistakes().isEmpty()) {
            container.getChildren().add(bulletCard("Common Mistakes", resp.commonMistakes()));
        }
        if (resp.relatedTopics() != null && !resp.relatedTopics().isEmpty()) {
            container.getChildren().add(bulletCard("Related Topics", resp.relatedTopics()));
        }
    }

    private static void renderPracticeQuestions(VBox container, PracticeQuestionsResponse resp) {
        container.getChildren().clear();
        int idx = 1;
        for (PracticeQuestionItem q : resp.questions()) {
            VBox card = cardBox("Q" + (idx++) + " (" + q.questionType() + ", "
                    + q.difficulty() + ", ~" + q.estimatedMinutes() + " min)");
            Label question = new Label(q.question());
            question.setWrapText(true);
            question.getStyleClass().add("body-strong");
            Label answer = new Label("Model Answer: " + q.modelAnswer());
            answer.setWrapText(true);
            card.getChildren().addAll(question, answer);
            if (q.hints() != null && !q.hints().isEmpty()) {
                Label hints = new Label("Hints: " + String.join(" | ", q.hints()));
                hints.setWrapText(true);
                hints.getStyleClass().add("body-muted");
                card.getChildren().add(hints);
            }
            if (q.keyPoints() != null && !q.keyPoints().isEmpty()) {
                card.getChildren().add(bulletCard("Key Points", q.keyPoints()));
            }
            container.getChildren().add(card);
        }
    }

    private static void renderQuiz(
            VBox container,
            AiApiService aiApi,
            QuizGenerateResponse quiz,
            Label statusLabel) {
        container.getChildren().clear();
        List<ToggleGroup> groups = new ArrayList<>();
        for (PublicQuizQuestion q : quiz.questions()) {
            VBox card = cardBox("Question " + (q.index() + 1)
                    + " [" + nonBlankOr(q.questionCategory(), "MCQ") + " | " + q.difficulty() + "]");
            Label prompt = new Label(q.question());
            prompt.setWrapText(true);
            prompt.getStyleClass().add("body-strong");
            card.getChildren().add(prompt);
            ToggleGroup group = new ToggleGroup();
            groups.add(group);
            for (int i = 0; i < q.options().size(); i++) {
                RadioButton rb = new RadioButton(q.options().get(i));
                rb.setUserData(i);
                rb.setToggleGroup(group);
                rb.setWrapText(true);
                card.getChildren().add(rb);
            }
            container.getChildren().add(card);
        }

        Button submitButton = new Button("Submit Quiz Answers");
        submitButton.getStyleClass().add("primary-button");
        submitButton.setOnAction(e -> {
            List<Integer> selected = new ArrayList<>();
            for (ToggleGroup group : groups) {
                if (group.getSelectedToggle() == null) {
                    statusLabel.setText("Please answer every question before submitting.");
                    return;
                }
                selected.add((Integer) group.getSelectedToggle().getUserData());
            }
            submitButton.setDisable(true);
            statusLabel.setText("Evaluating your answers on the backend...");
            aiApi.submitQuiz(quiz.quizId(), selected).whenComplete((result, err) -> Platform.runLater(() -> {
                if (err != null) {
                    submitButton.setDisable(false);
                    statusLabel.setText(AiApiService.userMessage(err));
                    return;
                }
                statusLabel.setText("Score: " + result.score() + "/" + result.maxScore()
                        + " (" + result.percentage() + "%)");
                renderQuizResults(container, result);
            }));
        });
        container.getChildren().add(submitButton);
    }

    private static void renderQuizResults(VBox container, QuizSubmitResponse result) {
        container.getChildren().clear();
        container.getChildren().add(sectionCard(
                "Quiz Result: " + result.score() + "/" + result.maxScore() + " (" + result.percentage() + "%)",
                result.overallFeedback()
        ));
        for (QuizQuestionResult r : result.results()) {
            VBox card = cardBox("Q" + (r.index() + 1) + (r.correct() ? " — Correct" : " — Incorrect"));
            Label q = new Label(r.question());
            q.setWrapText(true);
            q.getStyleClass().add("body-strong");
            Label fb = new Label(r.feedback());
            fb.setWrapText(true);
            card.getChildren().addAll(q, fb);
            container.getChildren().add(card);
        }
    }

    static void renderResources(
            VBox container,
            ResourceRecommendResponse resp,
            String selectedLearnPlatform,
            String selectedPracticePlatform,
            String selectedType) {
        container.getChildren().clear();
        List<ResourceItem> allResources = new ArrayList<>();
        if (resp.databaseResources() != null) {
            allResources.addAll(resp.databaseResources());
        }
        if (resp.aiSuggestedResources() != null) {
            allResources.addAll(resp.aiSuggestedResources());
        }
        allResources = deduplicateResources(allResources);
        if (resp.disclaimer() != null && !resp.disclaimer().isBlank()) {
            Label note = new Label(resp.disclaimer());
            note.setWrapText(true);
            note.getStyleClass().add("ai-status-banner");
            note.setMaxWidth(Double.MAX_VALUE);
            container.getChildren().add(note);
        }

        List<ResourceItem> learning = filterLearningResources(
                allResources, selectedLearnPlatform, selectedType);
        List<ResourceItem> practice = filterPracticeResources(
                allResources, selectedPracticePlatform);

        VBox learnSection = cardBox("LEARN AND UNDERSTAND");
        for (String category : RESOURCE_CATEGORY_ORDER.subList(0, 5)) {
            addResourceCategoryGroup(
                    learnSection,
                    category,
                    learning.stream()
                            .filter(item -> category.equals(resourceCategory(item)))
                            .toList()
            );
        }
        addUncategorizedLearningResources(learnSection, learning);
        container.getChildren().add(learnSection);

        VBox practiceSection = cardBox("PRACTICE AND IMPROVE");
        List<ResourceItem> codingPractice = practice.stream()
                .filter(item -> "CODING_PRACTICE".equals(resourceCategory(item)))
                .toList();
        addResourceCategoryGroup(practiceSection, "CODING_PRACTICE", codingPractice);
        List<ResourceItem> otherPractice = practice.stream()
                .filter(item -> !"CODING_PRACTICE".equals(resourceCategory(item)))
                .toList();
        if (!otherPractice.isEmpty()) {
            addGroupedResources(practiceSection, otherPractice);
        }
        container.getChildren().add(practiceSection);
    }

    private static List<ResourceItem> deduplicateResources(List<ResourceItem> resources) {
        Set<String> seenTitles = new HashSet<>();
        Set<String> seenUrls = new HashSet<>();
        List<ResourceItem> unique = new ArrayList<>();
        for (ResourceItem item : resources) {
            String title = item.title() == null
                    ? ""
                    : item.title().trim().toLowerCase(java.util.Locale.ROOT)
                            .replaceAll("\\s+", " ");
            String url = item.url() == null
                    ? ""
                    : canonicalResourceUrl(item.url());
            if ((!title.isBlank() && seenTitles.contains(title))
                    || (!url.isBlank() && seenUrls.contains(url))) {
                continue;
            }
            if (!title.isBlank()) {
                seenTitles.add(title);
            }
            if (!url.isBlank()) {
                seenUrls.add(url);
            }
            unique.add(item);
        }
        return unique;
    }

    private static String canonicalResourceUrl(String value) {
        try {
            URI uri = URI.create(value.trim()).normalize();
            String path = uri.getRawPath();
            if (path == null || path.isBlank()) {
                path = "/";
            }
            while (path.length() > 1 && path.endsWith("/")) {
                path = path.substring(0, path.length() - 1);
            }
            List<String> query = new ArrayList<>();
            if (uri.getRawQuery() != null) {
                for (String parameter : uri.getRawQuery().split("&")) {
                    int separator = parameter.indexOf('=');
                    String key = separator < 0 ? parameter : parameter.substring(0, separator);
                    String decodedKey = URLDecoder.decode(key, StandardCharsets.UTF_8)
                            .toLowerCase(java.util.Locale.ROOT);
                    if (!decodedKey.startsWith("utm_")
                            && !Set.of("fbclid", "gclid", "mc_cid", "mc_eid", "ref",
                                    "source", "campaign").contains(decodedKey)) {
                        query.add(parameter);
                    }
                }
            }
            query.sort(Comparator.naturalOrder());
            String port = uri.getPort() == -1 || uri.getPort() == 443
                    ? ""
                    : ":" + uri.getPort();
            String suffix = query.isEmpty() ? "" : "?" + String.join("&", query);
            return "https://" + uri.getHost().toLowerCase(java.util.Locale.ROOT)
                    + port + path + suffix;
        } catch (IllegalArgumentException exception) {
            return value.trim().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static void addResourceCategoryGroup(
            VBox container,
            String category,
            List<ResourceItem> resources) {
        Label groupLabel = new Label(displayResourceCategory(category));
        groupLabel.getStyleClass().add("body-strong");
        container.getChildren().add(groupLabel);
        if (resources.isEmpty()) {
            container.getChildren().add(buildEmptyState(
                    "No " + displayResourceCategory(category).toLowerCase(java.util.Locale.ROOT)
                            + " available for this request.",
                    emptyCategoryHint(category)));
            return;
        }
        resources.forEach(item -> container.getChildren().add(resourceItemRow(item)));
    }

    private static void addUncategorizedLearningResources(
            VBox container,
            List<ResourceItem> learning) {
        List<ResourceItem> other = learning.stream()
                .filter(item -> !RESOURCE_CATEGORY_ORDER.subList(0, 5)
                        .contains(resourceCategory(item)))
                .toList();
        if (!other.isEmpty()) {
            addGroupedResources(container, other);
        }
    }

    private static String emptyCategoryHint(String category) {
        return switch (category) {
            case "VIDEO_TUTORIALS" -> "Try a broader topic or include the programming language.";
            case "PDF_STUDY_NOTES" -> "No reliable topic-matched notes were found; try a broader search.";
            case "BOOKS" -> "Try a broader topic or search for introductory and reference books.";
            case "OFFICIAL_DOCUMENTATION" -> "Specify a language or technology with an official documentation site.";
            case "ONLINE_COURSES" -> "Try another level or a broader topic to find relevant courses.";
            case "CODING_PRACTICE" -> "Specify a programming language or algorithm topic for practice options.";
            default -> "Try a broader topic or a different resource filter.";
        };
    }

    private static List<ResourceItem> filterLearningResources(
            List<ResourceItem> resources,
            String selectedLearnPlatform,
            String selectedType) {
        String targetPlatform = platformCode(selectedLearnPlatform);
        return resources.stream()
                .filter(item -> !isPracticeResource(item))
                .filter(item -> selectedLearnPlatform == null
                        || "All learn platforms".equals(selectedLearnPlatform)
                        || targetPlatform.equals(item.platform()))
                .filter(item -> selectedType == null || "ANY".equals(selectedType)
                        || selectedType.equals(item.type()))
                .sorted(Comparator.comparingInt(AiFeatureDialogs::resourcePriority))
                .toList();
    }

    private static List<ResourceItem> filterPracticeResources(
            List<ResourceItem> resources,
            String selectedPracticePlatform) {
        String targetPlatform = platformCode(selectedPracticePlatform);
        return resources.stream()
                .filter(AiFeatureDialogs::isPracticeResource)
                .filter(item -> selectedPracticePlatform == null
                        || "All practice platforms".equals(selectedPracticePlatform)
                        || targetPlatform.equals(item.platform()))
                .sorted(Comparator.comparingInt(AiFeatureDialogs::resourcePriority))
                .toList();
    }

    private static boolean isPracticeResource(ResourceItem item) {
        if (item.category() != null && !item.category().isBlank()) {
            return "CODING_PRACTICE".equals(item.category())
                    || "INTERACTIVE_PRACTICE".equals(item.category());
        }
        String platform = item.platform();
        if (platform == null) {
            return false;
        }
        String type = item.type() == null
                ? ""
                : item.type().toUpperCase(java.util.Locale.ROOT);
        return PRACTICE_RESOURCE_PLATFORMS.contains(platform)
                || (SPLIT_ROLE_CODING_PLATFORMS.contains(platform)
                && SPLIT_ROLE_CODING_TYPES.contains(type))
                || NON_CODING_PRACTICE_TYPES.getOrDefault(platform, Set.of())
                        .contains(type);
    }

    private static String resourceCategory(ResourceItem item) {
        if (item.category() != null && !item.category().isBlank()) {
            return item.category();
        }
        if (isPracticeResource(item)) {
            return SPLIT_ROLE_CODING_PLATFORMS.contains(item.platform())
                    || !PRACTICE_RESOURCE_PLATFORMS.contains(item.platform())
                    ? "CODING_PRACTICE"
                    : "INTERACTIVE_PRACTICE";
        }
        String platform = item.platform() == null ? "" : item.platform();
        String type = item.type() == null ? "" : item.type().toUpperCase(java.util.Locale.ROOT);
        if ("YOUTUBE".equals(platform) || "VIDEO".equals(type)) {
            return "VIDEO_TUTORIALS";
        }
        if ("OFFICIAL_DOCUMENTATION".equals(platform) || "DOCUMENTATION".equals(type)) {
            return "OFFICIAL_DOCUMENTATION";
        }
        if ("COURSE".equals(type)) {
            return "ONLINE_COURSES";
        }
        String typedCategory = switch (type) {
            case "VIDEO" -> "VIDEO_TUTORIALS";
            case "PDF" -> "PDF_STUDY_NOTES";
            case "BOOK" -> "BOOKS";
            case "DOCUMENTATION" -> "OFFICIAL_DOCUMENTATION";
            case "TUTORIAL" -> "TUTORIALS";
            default -> null;
        };
        if (typedCategory != null) {
            return typedCategory;
        }
        return ONLINE_COURSE_PLATFORMS.contains(platform)
                ? "ONLINE_COURSES"
                : "OTHER_LEARNING";
    }

    private static int resourcePriority(ResourceItem item) {
        if (item.isVerified() && item.urlVerified()) {
            return 0;
        }
        if (item.urlVerified()) {
            return 1;
        }
        return item.isVerified() ? 2 : 3;
    }

    private static void addGroupedResources(VBox container, List<ResourceItem> resources) {
        Map<String, List<ResourceItem>> byType = new LinkedHashMap<>();
        for (ResourceItem item : resources) {
            String category = resourceCategory(item);
            byType.computeIfAbsent(category, ignored -> new ArrayList<>()).add(item);
        }
        byType.forEach((category, items) -> {
            Label groupLabel = new Label(displayResourceCategory(category));
            groupLabel.getStyleClass().add("body-strong");
            container.getChildren().add(groupLabel);
            items.forEach(item -> container.getChildren().add(resourceItemRow(item)));
        });
    }

    private static VBox resourceItemRow(ResourceItem item) {
        VBox row = new VBox(6);
        row.setPadding(new Insets(10));
        row.getStyleClass().addAll("resource-row", "surface-card");

        HBox badgeRow = new HBox(6);
        badgeRow.setAlignment(Pos.CENTER_LEFT);
        boolean platformFallback = "PLATFORM_FALLBACK".equals(item.source());
        boolean aiSuggested = "GEMINI_AI".equals(item.source()) || platformFallback;
        boolean safeUrl = item.urlValidated() && AiApiService.isSafeResourceUrl(item.url());
        Label verifiedBadge = badgeLabel(
                platformFallback
                        ? "Platform Fallback"
                        : aiSuggested
                        ? "AI Suggested"
                        : item.isVerified() ? "Content Verified" : "Database record",
                aiSuggested ? "ai-badge-unverified" : "ai-badge-verified");
        badgeRow.getChildren().add(verifiedBadge);
        if (platformFallback || "GEMINI_AI".equals(item.source())) {
            badgeRow.getChildren().add(badgeLabel("Content not verified", "ai-badge-unverified"));
        }
        if (safeUrl) {
            badgeRow.getChildren().add(badgeLabel(
                    item.urlVerified()
                            ? "URL Reachability Checked · reachable"
                            : item.urlReachabilityChecked()
                                    ? "URL Reachability Checked · unavailable"
                                    : "URL Reachability not checked",
                    item.urlVerified() ? "ai-badge-verified" : "ai-badge-unverified"));
        }
        if (item.platform() != null && !item.platform().isBlank()) {
            badgeRow.getChildren().add(badgeLabel(
                    displayPlatform(item.platform()),
                    "ai-platform-badge"
            ));
        }
        if (item.type() != null && !item.type().isBlank()) {
            badgeRow.getChildren().add(badgeLabel(item.type(), "ai-badge-pill"));
        }
        badgeRow.getChildren().add(badgeLabel(
                displayResourceCategory(resourceCategory(item)),
                "ai-badge-pill"));
        if (item.difficulty() != null && !item.difficulty().isBlank()) {
            badgeRow.getChildren().add(badgeLabel(item.difficulty(), "ai-badge-pill"));
        }
        if (item.estimatedMinutes() != null && item.estimatedMinutes() > 0) {
            badgeRow.getChildren().add(badgeLabel(
                    "~" + item.estimatedMinutes() + " min",
                    "ai-badge-pill"
            ));
        }

        Label title = new Label(item.title());
        title.setWrapText(true);
        title.getStyleClass().add("body-strong");
        Label desc = new Label(nonBlankOr(item.description(), "No description available."));
        desc.setWrapText(true);
        row.getChildren().addAll(badgeRow, title, desc);

        if (item.relevance() != null && !item.relevance().isBlank()) {
            Label rel = new Label("Relevance: " + item.relevance());
            rel.setWrapText(true);
            rel.getStyleClass().add("body-muted");
            row.getChildren().add(rel);
        }
        if (safeUrl) {
            Button open = new Button(isPracticeResource(item) ? "Open Platform" : "Open Resource");
            open.getStyleClass().add("resource-row-open-button");
            open.setOnAction(e -> openExternalUrl(item.url()));
            row.getChildren().add(open);
        }
        return row;
    }

    private static String platformCode(String label) {
        if (label == null) {
            return "";
        }
        return switch (label) {
            case "YouTube" -> "YOUTUBE";
            case "LeetCode" -> "LEETCODE";
            case "HackerRank" -> "HACKERRANK";
            case "GeeksforGeeks" -> "GEEKSFORGEEKS";
            case "Coursera" -> "COURSERA";
            case "edX" -> "EDX";
            case "Udemy" -> "UDEMY";
            case "freeCodeCamp" -> "FREECODECAMP";
            case "W3Schools" -> "W3SCHOOLS";
            case "MDN Web Docs" -> "MDN_WEB_DOCS";
            case "Official documentation" -> "OFFICIAL_DOCUMENTATION";
            case "PDF / study notes" -> "PDF_NOTES";
            case "Google Books" -> "GOOGLE_BOOKS";
            case "GitHub" -> "GITHUB";
            case "MIT OpenCourseWare" -> "MIT_OCW";
            case "NPTEL" -> "NPTEL";
            case "Codewars" -> "CODEWARS";
            case "Exercism" -> "EXERCISM";
            case "CodingBat" -> "CODINGBAT";
            case "Khan Academy" -> "KHAN_ACADEMY";
            case "PhET" -> "PHET";
            case "Brilliant" -> "BRILLIANT";
            case "All learn platforms", "All practice platforms" -> "";
            case "Other" -> "OTHER";
            case "Unlinked" -> "UNLINKED";
            default -> "";
        };
    }

    private static String displayPlatform(String platform) {
        return switch (platform) {
            case "YOUTUBE" -> "▶ YouTube";
            case "LEETCODE" -> "LC · LeetCode";
            case "HACKERRANK" -> "HR · HackerRank";
            case "GEEKSFORGEEKS" -> "GfG · GeeksforGeeks";
            case "COURSERA" -> "C · Coursera";
            case "EDX" -> "edX";
            case "UDEMY" -> "Udemy";
            case "FREECODECAMP" -> "fCC · freeCodeCamp";
            case "W3SCHOOLS" -> "W3 · W3Schools";
            case "MDN_WEB_DOCS" -> "MDN · MDN Web Docs";
            case "GOOGLE_BOOKS" -> "Google Books";
            case "CODEWARS" -> "CW · Codewars";
            case "EXERCISM" -> "Exercism";
            case "CODINGBAT" -> "CB · CodingBat";
            case "KHAN_ACADEMY" -> "Khan Academy";
            case "PHET" -> "PhET";
            case "BRILLIANT" -> "Brilliant";
            case "OFFICIAL_DOCUMENTATION" -> "Official docs";
            case "PDF_NOTES" -> "PDF / notes";
            case "GITHUB" -> "GitHub";
            case "MIT_OCW" -> "MIT OpenCourseWare";
            case "NPTEL" -> "NPTEL";
            case "UNLINKED" -> "URL not supplied";
            default -> "Other";
        };
    }

    private static void renderRoadmapPreview(VBox container, RoadmapSuggestResponse resp) {
        container.getChildren().clear();
        container.getChildren().add(sectionCard("Summary (" + resp.careerName() + ")", resp.summary()));
        if (resp.missingSkills() != null && !resp.missingSkills().isEmpty()) {
            container.getChildren().add(bulletCard("Identified Skill Gaps", resp.missingSkills()));
        }
        for (RoadmapMilestone m : resp.suggestedMilestones()) {
            VBox card = cardBox(m.stage() + " — Week " + m.week() + ": " + m.title());
            Label meta = new Label("Skill: " + m.focusSkill()
                    + " | Difficulty: " + m.difficulty()
                    + " | ~" + m.estimatedHours() + "h");
            meta.setWrapText(true);
            meta.getStyleClass().add("body-muted");
            Label why = new Label("Why important: " + m.whyImportant());
            why.setWrapText(true);
            card.getChildren().addAll(meta, why);
            if (m.prerequisites() != null && !m.prerequisites().isEmpty()) {
                Label prereq = new Label("Prerequisites: " + String.join(", ", m.prerequisites()));
                prereq.setWrapText(true);
                card.getChildren().add(prereq);
            }
            if (m.miniProject() != null && !m.miniProject().isBlank()) {
                Label project = new Label("Mini Project: " + m.miniProject());
                project.setWrapText(true);
                card.getChildren().add(project);
            }
            container.getChildren().add(card);
        }
    }

    private static void renderCareerGuidance(VBox container, CareerGuidanceResponse resp) {
        container.getChildren().clear();
        container.getChildren().add(sectionCard("Fit Summary", resp.fitSummary()));
        if (resp.recommendedCareerPaths() != null && !resp.recommendedCareerPaths().isEmpty()) {
            VBox paths = cardBox("Recommended Career Paths");
            for (CareerPathMatch p : resp.recommendedCareerPaths()) {
                Label l = new Label("• " + p.careerName() + ": " + p.matchReason());
                l.setWrapText(true);
                paths.getChildren().add(l);
            }
            container.getChildren().add(paths);
        }
        if (resp.matchedSkills() != null && !resp.matchedSkills().isEmpty()) {
            container.getChildren().add(bulletCard("Matched Skills", resp.matchedSkills()));
        }
        if (resp.missingSkills() != null && !resp.missingSkills().isEmpty()) {
            container.getChildren().add(bulletCard("Missing Skills", resp.missingSkills()));
        }
        if (resp.nextSteps() != null && !resp.nextSteps().isEmpty()) {
            container.getChildren().add(bulletCard("Next Steps", resp.nextSteps()));
        }
        if (resp.recommendedProjects() != null && !resp.recommendedProjects().isEmpty()) {
            container.getChildren().add(bulletCard("Recommended Projects", resp.recommendedProjects()));
        }
        if (resp.interviewFocusAreas() != null && !resp.interviewFocusAreas().isEmpty()) {
            container.getChildren().add(bulletCard("Interview Focus Areas", resp.interviewFocusAreas()));
        }
    }

    private static void renderSkillRecommendations(
            VBox container,
            SkillRecommendationsResponse resp) {
        container.getChildren().clear();
        container.getChildren().add(sectionCard("Summary — " + resp.careerName(), resp.summary()));
        for (SkillRecommendationItem item : resp.recommendations()) {
            VBox card = cardBox(item.skillName() + " [" + item.priority() + " | ~" + item.estimatedHours() + "h]");
            Label levels = new Label("Current: " + item.currentProficiency()
                    + " → Target: " + item.targetLevel() + " (" + item.importance() + ")");
            levels.setWrapText(true);
            levels.getStyleClass().add("body-muted");
            card.getChildren().add(levels);
            if (item.actionSteps() != null) {
                for (String step : item.actionSteps()) {
                    Label s = new Label("• " + step);
                    s.setWrapText(true);
                    card.getChildren().add(s);
                }
            }
            if (item.practiceProject() != null && !item.practiceProject().isBlank()) {
                Label proj = new Label("Practice Project: " + item.practiceProject());
                proj.setWrapText(true);
                card.getChildren().add(proj);
            }
            container.getChildren().add(card);
        }
    }

    private static void renderStudyPlan(VBox container, StudyRecommendationsResponse resp) {
        container.getChildren().clear();
        container.getChildren().add(sectionCard(
                String.format("Progress: %.1f%% | Pending Tasks: %d | Upcoming Schedules: %d",
                        resp.currentOverallProgress(), resp.pendingTasksCount(), resp.upcomingSchedulesCount()),
                resp.summary()
        ));
        if (resp.weeklyPriorities() != null && !resp.weeklyPriorities().isEmpty()) {
            container.getChildren().add(bulletCard("Weekly Priorities", resp.weeklyPriorities()));
        }
        for (StudyRecommendationItem item : resp.recommendations()) {
            VBox card = cardBox(item.title() + " [" + item.priority() + " | " + item.suggestedMinutes() + " min]");
            Label reason = new Label(item.reason());
            reason.setWrapText(true);
            reason.getStyleClass().add("body-muted");
            Label action = new Label("Action: " + item.action());
            action.setWrapText(true);
            card.getChildren().addAll(reason, action);
            container.getChildren().add(card);
        }
        if (resp.pacingTips() != null && !resp.pacingTips().isEmpty()) {
            container.getChildren().add(bulletCard("Time-Management & Pacing Tips", resp.pacingTips()));
        }
    }

    private static void renderConversation(VBox transcript, ConversationDetailResponse detail) {
        transcript.getChildren().clear();
        if (detail.messages() == null || detail.messages().isEmpty()) {
            transcript.getChildren().add(buildEmptyState(
                    "Empty Conversation",
                    "Send a message below to continue."));
            return;
        }
        for (ConversationMessage msg : detail.messages()) {
            String speaker = "USER".equalsIgnoreCase(msg.role()) ? "You" : "Pathfinder AI";
            appendChatTurn(transcript, speaker, msg.content());
        }
    }

    private static void appendChatTurn(VBox transcript, String speaker, String content) {
        boolean isUser = "You".equalsIgnoreCase(speaker);
        VBox bubble = new VBox(4);
        bubble.setMaxWidth(560);
        bubble.getStyleClass().add(isUser ? "ai-chat-bubble-user" : "ai-chat-bubble-assistant");

        Label sender = new Label(speaker);
        sender.getStyleClass().add("ai-chat-sender");
        Label body = new Label(nonBlankOr(content, ""));
        body.setWrapText(true);
        bubble.getChildren().addAll(sender, body);

        HBox row = new HBox();
        if (isUser) {
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            row.getChildren().addAll(spacer, bubble);
        } else {
            row.getChildren().add(bubble);
        }
        transcript.getChildren().add(row);
    }

    private static HBox appendTypingTurn(VBox transcript) {
        VBox bubble = new VBox(4);
        bubble.setMaxWidth(420);
        bubble.getStyleClass().add("ai-chat-bubble-assistant");
        Label sender = new Label("Pathfinder AI");
        sender.getStyleClass().add("ai-chat-sender");
        Label body = new Label("Thinking and preparing a clear explanation...");
        body.setWrapText(true);
        body.getStyleClass().add("body-muted");
        bubble.getChildren().addAll(sender, body);
        HBox row = new HBox(bubble);
        transcript.getChildren().add(row);
        return row;
    }

    private static void appendErrorTurn(VBox transcript, String errorMessage) {
        VBox bubble = new VBox(4);
        bubble.setMaxWidth(560);
        bubble.getStyleClass().add("ai-chat-bubble-error");
        Label sender = new Label("Assistant Notice");
        sender.getStyleClass().add("ai-chat-sender");
        Label body = new Label(nonBlankOr(errorMessage, "AI request could not be completed."));
        body.setWrapText(true);
        bubble.getChildren().addAll(sender, body);
        transcript.getChildren().add(new HBox(bubble));
    }

    // --- UI Primitives (reusing existing CSS classes) ---

    private static Dialog<Void> createDialog(Node owner, String title, double width, double height) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.getDialogPane().getStyleClass().add("ai-dialog-pane");
        Window window = owner == null || owner.getScene() == null ? null : owner.getScene().getWindow();
        if (window != null) {
            dialog.initOwner(window);
        }
        if (owner != null && owner.getScene() != null) {
            dialog.getDialogPane().getStylesheets().setAll(owner.getScene().getStylesheets());
            if (owner.getScene().getRoot() != null
                    && owner.getScene().getRoot().getStyleClass().contains("app-theme-dark")) {
                dialog.getDialogPane().getStyleClass().add("app-theme-dark");
            }
        }
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setPrefSize(width, height);
        return dialog;
    }

    private static VBox buildDialogHeader(String titleText, String subtitleText) {
        VBox header = new VBox(3);
        header.getStyleClass().add("ai-dialog-header");
        Label title = new Label(titleText);
        title.getStyleClass().add("ai-dialog-title");
        Label subtitle = new Label(subtitleText);
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("ai-dialog-subtitle");
        header.getChildren().addAll(title, subtitle);
        return header;
    }

    private static Label createStatusBanner(String initialText) {
        Label status = new Label(initialText);
        status.setWrapText(true);
        status.setMaxWidth(Double.MAX_VALUE);
        status.getStyleClass().add("ai-status-banner");
        return status;
    }

    private static void setStatusBanner(Label statusLabel, String message, boolean error) {
        statusLabel.setText(nonBlankOr(message, ""));
        statusLabel.getStyleClass().removeAll("ai-status-banner", "ai-status-banner-error");
        statusLabel.getStyleClass().add(error ? "ai-status-banner-error" : "ai-status-banner");
    }

    private static VBox buildEmptyState(String titleText, String messageText) {
        VBox box = new VBox(6);
        box.setAlignment(Pos.CENTER_LEFT);
        box.getStyleClass().add("ai-empty-state");
        Label title = new Label(titleText);
        title.getStyleClass().add("section-title");
        Label message = new Label(messageText);
        message.setWrapText(true);
        message.getStyleClass().add("body-muted");
        box.getChildren().addAll(title, message);
        return box;
    }

    private static Label badgeLabel(String text, String styleClass) {
        Label badge = new Label(text);
        badge.getStyleClass().add(styleClass);
        return badge;
    }

    private static ScrollPane wrapScroll(Node content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("scroll-pane");
        return scroll;
    }

    private static VBox cardBox(String heading) {
        VBox box = new VBox(6);
        box.setPadding(new Insets(12));
        box.getStyleClass().add("surface-card");
        Label title = new Label(heading);
        title.setWrapText(true);
        title.getStyleClass().add("section-title");
        box.getChildren().addAll(title, new Separator());
        return box;
    }

    private static VBox sectionCard(String heading, String bodyText) {
        VBox box = cardBox(heading);
        Label body = new Label(nonBlankOr(bodyText, "—"));
        body.setWrapText(true);
        box.getChildren().add(body);
        return box;
    }

    private static VBox bulletCard(String heading, List<String> items) {
        VBox box = cardBox(heading);
        for (String item : items) {
            Label l = new Label("• " + item);
            l.setWrapText(true);
            box.getChildren().add(l);
        }
        return box;
    }

    private static ProgressIndicator createSpinner() {
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(20, 20);
        spinner.setVisible(false);
        return spinner;
    }

    private static void setBusy(
            AtomicBoolean busyFlag,
            ProgressIndicator spinner,
            boolean busy,
            Button... buttons) {
        busyFlag.set(busy);
        spinner.setVisible(busy);
        for (Button button : buttons) {
            if (button != null) {
                button.setDisable(busy);
            }
        }
    }

    private static void openExternalUrl(String url) {
        if (!AiApiService.isSafeResourceUrl(url)) {
            return;
        }
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create(url));
            } else {
                showResourceOpenError("This device does not support opening browser links.");
            }
        } catch (IOException | IllegalArgumentException exception) {
            showResourceOpenError(exception.getMessage());
        }
    }

    private static void showResourceOpenError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Could Not Open Resource");
        alert.setHeaderText("The resource could not be opened.");
        alert.setContentText(nonBlankOr(message, "Check your default browser settings and try again."));
        alert.showAndWait();
    }

    private static String mapDifficultyToLevel(String difficulty) {
        if ("EASY".equalsIgnoreCase(difficulty)) {
            return "BEGINNER";
        }
        if ("HARD".equalsIgnoreCase(difficulty)) {
            return "ADVANCED";
        }
        return "INTERMEDIATE";
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String nonBlankOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
