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
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Tooltip;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.stage.Screen;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.net.URLDecoder;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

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
        Dialog<Void> dialog = createDialog(owner, "AI Subject Study Tools", 980, 740);
        dialog.getDialogPane().getStyleClass().add("ai-subject-tools-dialog");
        dialog.getDialogPane().getButtonTypes().remove(ButtonType.CLOSE);
        dialog.getDialogPane().setMinSize(720, 560);
        dialog.setResizable(true);

        ComboBox<SubjectOption> subjectSelector = new ComboBox<>();
        if (subjects != null && !subjects.isEmpty()) {
            subjectSelector.getItems().setAll(subjects);
        }
        subjectSelector.setPromptText("Choose a profile subject (optional)");
        subjectSelector.setMaxWidth(Double.MAX_VALUE);
        subjectSelector.getStyleClass().add("ai-subject-selector");
        subjectSelector.setConverter(new StringConverter<>() {
            @Override
            public String toString(SubjectOption subject) {
                return subject == null ? "" : subject.toString();
            }

            @Override
            public SubjectOption fromString(String value) {
                return subjectSelector.getItems().stream()
                        .filter(subject -> toString(subject).equals(value))
                        .findFirst()
                        .orElse(null);
            }
        });
        Label subjectInfo = new Label(
                "Subject selection is optional when learning a custom topic."
        );
        subjectInfo.setWrapText(true);
        subjectInfo.getStyleClass().add("ai-subject-profile-info");
        subjectSelector.valueProperty().addListener((observable, oldSubject, subject) -> {
            subjectInfo.setText(subject == null
                    ? "Subject selection is optional when learning a custom topic."
                    : "Branch ID " + subject.branchId()
                            + " · Semester ID " + subject.semesterId());
        });

        TextField customSubjectField = new TextField();
        customSubjectField.setPromptText("Or enter a subject name (optional)");
        customSubjectField.getStyleClass().add("ai-subject-custom-subject");

        TextField topicField = new TextField();
        topicField.setPromptText("e.g., Binary Trees, Recursion, Operating Systems...");
        topicField.getStyleClass().add("ai-subject-custom-topic-input");
        bindCustomTopicSubjectName(
                topicField,
                customSubjectField,
                subjectSelector
        );

        ComboBox<String> difficultyBox = new ComboBox<>();
        difficultyBox.getItems().setAll("EASY", "MEDIUM", "HARD");
        difficultyBox.setValue("MEDIUM");
        difficultyBox.setVisible(false);
        difficultyBox.setManaged(false);

        ComboBox<String> depthBox = new ComboBox<>();
        depthBox.getItems().setAll("CONCISE", "STANDARD", "DETAILED");
        depthBox.setValue("STANDARD");
        depthBox.setVisible(false);
        depthBox.setManaged(false);

        VBox difficultySection = buildSubjectOptionSection(
                "▥",
                "Difficulty",
                createSubjectOptionPills(
                        difficultyBox,
                        List.of("Easy", "Medium", "Hard"),
                        List.of("EASY", "MEDIUM", "HARD")
                )
        );
        VBox depthSection = buildSubjectOptionSection(
                "▤",
                "Notes Depth",
                createSubjectOptionPills(
                        depthBox,
                        List.of("Concise", "Standard", "Detailed"),
                        List.of("CONCISE", "STANDARD", "DETAILED")
                )
        );

        Button notesButton = new Button("Subject Notes");
        notesButton.getStyleClass().add("primary-button");
        styleSubjectToolCard(
                notesButton,
                "▤",
                "Subject Notes",
                "Get clear and concise notes on any topic.",
                "ai-subject-tool-notes"
        );
        Button explainButton = new Button("Explain Topic");
        explainButton.getStyleClass().add("secondary-button");
        styleSubjectToolCard(
                explainButton,
                "?",
                "Explain Topic",
                "Understand complex concepts in simple terms.",
                "ai-subject-tool-explain"
        );
        Button practiceButton = new Button("Practice Q&A");
        practiceButton.getStyleClass().add("secondary-button");
        styleSubjectToolCard(
                practiceButton,
                "✓",
                "Practice Q&A",
                "Solve practice questions with step-by-step solutions.",
                "ai-subject-tool-practice"
        );
        Button quizButton = new Button("Start AI Quiz");
        quizButton.getStyleClass().add("secondary-button");
        styleSubjectToolCard(
                quizButton,
                "★",
                "Start AI Quiz",
                "Test your knowledge with automatically generated quizzes.",
                "ai-subject-tool-quiz"
        );

        ProgressIndicator spinner = createSpinner();
        Label statusLabel = createStatusBanner("Select a subject or enter a topic to begin.");

        VBox outputBox = new VBox(12);
        outputBox.getChildren().add(buildEmptyState(
                "Choose a Study Tool",
                "Select a subject or enter a topic above, then click Subject Notes, Explain Topic, Practice Q&A, or Start AI Quiz."));
        ScrollPane scroll = wrapScroll(outputBox);
        scroll.setMinHeight(220);
        scroll.setPrefHeight(300);
        scroll.getStyleClass().add("ai-subject-results-scroll");
        TitledPane resultsPane = new TitledPane("Study Results", scroll);
        resultsPane.setExpanded(false);
        resultsPane.getStyleClass().add("ai-subject-results-pane");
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
                revealStudyResults(resultsPane);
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
                revealStudyResults(resultsPane);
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
                revealStudyResults(resultsPane);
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
                revealStudyResults(resultsPane);
            }));
        });

        Label subjectIcon = new Label("▣");
        subjectIcon.getStyleClass().add("ai-subject-section-icon");
        Label subjectHeading = new Label("Select Subject");
        subjectHeading.getStyleClass().add("ai-subject-section-title");
        HBox subjectHeadingRow = new HBox(8, subjectIcon, subjectHeading);
        subjectHeadingRow.setAlignment(Pos.CENTER_LEFT);

        VBox subjectSection = new VBox(
                7,
                subjectHeadingRow,
                subjectSelector,
                subjectInfo
        );
        subjectSection.getStyleClass().add("ai-subject-control-section");

        GridPane selectionRow = new GridPane();
        selectionRow.setHgap(12);
        selectionRow.setVgap(10);
        selectionRow.getStyleClass().add("ai-subject-selection-row");
        ColumnConstraints subjectColumn = new ColumnConstraints();
        subjectColumn.setPercentWidth(42);
        subjectColumn.setHgrow(Priority.ALWAYS);
        subjectColumn.setMinWidth(0);
        ColumnConstraints difficultyColumn = new ColumnConstraints();
        difficultyColumn.setPercentWidth(29);
        difficultyColumn.setHgrow(Priority.ALWAYS);
        difficultyColumn.setMinWidth(0);
        ColumnConstraints depthColumn = new ColumnConstraints();
        depthColumn.setPercentWidth(29);
        depthColumn.setHgrow(Priority.ALWAYS);
        depthColumn.setMinWidth(0);
        selectionRow.getColumnConstraints().addAll(
                subjectColumn,
                difficultyColumn,
                depthColumn
        );
        selectionRow.add(subjectSection, 0, 0);
        selectionRow.add(difficultySection, 1, 0);
        selectionRow.add(depthSection, 2, 0);

        GridPane toolCards = new GridPane();
        toolCards.setHgap(12);
        toolCards.setVgap(12);
        toolCards.getStyleClass().add("ai-subject-tool-grid");
        ColumnConstraints toolColumnOne = new ColumnConstraints();
        toolColumnOne.setPercentWidth(50);
        toolColumnOne.setHgrow(Priority.ALWAYS);
        toolColumnOne.setMinWidth(0);
        ColumnConstraints toolColumnTwo = new ColumnConstraints();
        toolColumnTwo.setPercentWidth(50);
        toolColumnTwo.setHgrow(Priority.ALWAYS);
        toolColumnTwo.setMinWidth(0);
        toolCards.getColumnConstraints().addAll(toolColumnOne, toolColumnTwo);
        for (Button card : List.of(notesButton, explainButton, practiceButton, quizButton)) {
            GridPane.setHgrow(card, Priority.ALWAYS);
        }
        toolCards.add(notesButton, 0, 0);
        toolCards.add(explainButton, 1, 0);
        toolCards.add(practiceButton, 0, 1);
        toolCards.add(quizButton, 1, 1);

        Label customTopicIcon = new Label("★");
        customTopicIcon.getStyleClass().add("ai-subject-custom-topic-icon");
        Label customTopicTitle = new Label("Or Use a Custom Topic");
        customTopicTitle.getStyleClass().add("ai-subject-custom-topic-title");
        HBox customTopicHeading = new HBox(8, customTopicIcon, customTopicTitle);
        customTopicHeading.setAlignment(Pos.CENTER_LEFT);
        Label customTopicDescription = new Label(
                "Enter any topic you want to learn about, without selecting a subject."
        );
        customTopicDescription.setWrapText(true);
        customTopicDescription.getStyleClass().add(
                "ai-subject-custom-topic-description"
        );
        Button startLearningButton = new Button("▶  Start Learning");
        startLearningButton.setAccessibleText("Start learning this custom topic");
        startLearningButton.getStyleClass().add("ai-subject-start-learning");
        startLearningButton.setOnAction(event -> explainButton.fire());
        HBox customTopicInputRow = new HBox(10, topicField, startLearningButton);
        customTopicInputRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(topicField, Priority.ALWAYS);
        VBox customTopicPanel = new VBox(
                7,
                customTopicHeading,
                customTopicDescription,
                customTopicInputRow
        );
        customTopicPanel.getStyleClass().add("ai-subject-custom-topic-panel");

        Button closeButton = new Button("Close");
        closeButton.setAccessibleText("Close AI Subject Study Tools");
        closeButton.getStyleClass().add("ai-subject-close-button");
        closeButton.setOnAction(event -> closeAssistantDialog(dialog));
        HBox footer = new HBox(8, statusLabel, spinner, closeButton);
        footer.setAlignment(Pos.CENTER_RIGHT);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);

        VBox body = new VBox(12, selectionRow, toolCards, customTopicPanel, resultsPane);
        body.setPadding(new Insets(12));
        body.getStyleClass().add("ai-subject-tools-body");
        ScrollPane bodyScroll = new ScrollPane(body);
        bodyScroll.setFitToWidth(true);
        bodyScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        bodyScroll.getStyleClass().add("ai-subject-tools-body-scroll");

        VBox content = new VBox(
                0,
                buildSubjectStudyHeader(dialog),
                bodyScroll,
                footer
        );
        content.getStyleClass().add("ai-subject-tools-root");
        VBox.setVgrow(bodyScroll, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    private static HBox buildSubjectStudyHeader(Dialog<Void> dialog) {
        StackPane robot = buildSubjectStudyRobot();
        Label title = new Label("AI Subject Study Tools");
        title.getStyleClass().add("ai-subject-header-title");
        Label subtitle = new Label("Study smarter. Learn better. Achieve more ✨");
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("ai-subject-header-subtitle");
        VBox copy = new VBox(5, title, subtitle);
        HBox.setHgrow(copy, Priority.ALWAYS);

        Label badgeIcon = new Label("◆");
        badgeIcon.getStyleClass().add("ai-subject-header-badge-icon");
        Label badgeText = new Label("Your Personal AI Study Companion");
        badgeText.getStyleClass().add("ai-subject-header-badge-text");
        HBox badge = new HBox(7, badgeIcon, badgeText);
        badge.setAlignment(Pos.CENTER);
        badge.getStyleClass().add("ai-subject-header-badge");

        Button closeButton = new Button("×");
        closeButton.setAccessibleText("Close AI Subject Study Tools");
        closeButton.getStyleClass().add("ai-subject-header-close");
        closeButton.setOnAction(event -> closeAssistantDialog(dialog));

        HBox header = new HBox(16, robot, copy, badge, closeButton);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("ai-subject-tools-header");
        return header;
    }

    private static StackPane buildSubjectStudyRobot() {
        Circle halo = new Circle(45);
        halo.getStyleClass().add("ai-subject-robot-halo");

        Circle antennaBulb = new Circle(4);
        antennaBulb.getStyleClass().add("ai-subject-robot-antenna-bulb");
        Rectangle antennaStem = new Rectangle(2, 9);
        antennaStem.getStyleClass().add("ai-subject-robot-antenna");
        VBox antenna = new VBox(-1, antennaBulb, antennaStem);
        antenna.setAlignment(Pos.CENTER);

        Region shell = new Region();
        shell.setMinSize(66, 48);
        shell.setPrefSize(66, 48);
        shell.setMaxSize(66, 48);
        shell.getStyleClass().add("ai-subject-robot-shell");
        Circle leftEye = new Circle(3);
        leftEye.getStyleClass().add("ai-subject-robot-eye");
        Circle rightEye = new Circle(3);
        rightEye.getStyleClass().add("ai-subject-robot-eye");
        HBox eyes = new HBox(12, leftEye, rightEye);
        eyes.setAlignment(Pos.CENTER);
        Label smile = new Label("⌣");
        smile.getStyleClass().add("ai-subject-robot-smile");
        VBox face = new VBox(0, eyes, smile);
        face.setAlignment(Pos.CENTER);
        StackPane head = new StackPane(shell, face);

        Region torso = new Region();
        torso.setMinSize(42, 27);
        torso.setPrefSize(42, 27);
        torso.setMaxSize(42, 27);
        torso.getStyleClass().add("ai-subject-robot-torso");
        VBox robotBody = new VBox(-4, antenna, head, torso);
        robotBody.setAlignment(Pos.CENTER);

        Circle leftArm = new Circle(7);
        leftArm.getStyleClass().add("ai-subject-robot-arm");
        Circle rightArm = new Circle(7);
        rightArm.getStyleClass().add("ai-subject-robot-arm");
        Region leftPage = new Region();
        leftPage.setMinSize(24, 21);
        leftPage.setPrefSize(24, 21);
        leftPage.setMaxSize(24, 21);
        leftPage.getStyleClass().add("ai-subject-robot-book-left");
        Region rightPage = new Region();
        rightPage.setMinSize(24, 21);
        rightPage.setPrefSize(24, 21);
        rightPage.setMaxSize(24, 21);
        rightPage.getStyleClass().add("ai-subject-robot-book-right");
        HBox book = new HBox(-1, leftPage, rightPage);
        book.setAlignment(Pos.CENTER);

        StackPane illustration = new StackPane(
                halo,
                robotBody,
                leftArm,
                rightArm,
                book
        );
        illustration.setMinSize(106, 92);
        illustration.setPrefSize(106, 92);
        illustration.setMaxSize(106, 92);
        StackPane.setAlignment(leftArm, Pos.CENTER_LEFT);
        StackPane.setAlignment(rightArm, Pos.CENTER_RIGHT);
        StackPane.setAlignment(book, Pos.BOTTOM_CENTER);
        return illustration;
    }

    private static VBox buildSubjectOptionSection(
            String icon,
            String title,
            FlowPane options) {
        Label iconLabel = new Label(icon);
        iconLabel.getStyleClass().add("ai-subject-option-heading-icon");
        Label heading = new Label(title);
        heading.getStyleClass().add("ai-subject-option-heading");
        HBox headingRow = new HBox(7, iconLabel, heading);
        headingRow.setAlignment(Pos.CENTER_LEFT);
        VBox section = new VBox(8, headingRow, options);
        section.getStyleClass().add("ai-subject-control-section");
        return section;
    }

    static FlowPane createSubjectOptionPills(
            ComboBox<String> valueBox,
            List<String> labels,
            List<String> values) {
        ToggleGroup group = new ToggleGroup();
        FlowPane pills = new FlowPane(6, 6);
        pills.getStyleClass().add("ai-subject-pill-group");
        for (int index = 0; index < labels.size(); index++) {
            ToggleButton pill = new ToggleButton(labels.get(index));
            pill.setAccessibleText(labels.get(index));
            pill.setUserData(values.get(index));
            pill.setToggleGroup(group);
            pill.getStyleClass().add("ai-subject-pill");
            if (values.get(index).equals(valueBox.getValue())) {
                pill.setSelected(true);
            }
            pills.getChildren().add(pill);
        }
        group.selectedToggleProperty().addListener((observable, oldToggle, selected) -> {
            if (selected != null) {
                valueBox.setValue((String) selected.getUserData());
            }
        });
        return pills;
    }

    static void bindCustomTopicSubjectName(
            TextField topicField,
            TextField customSubjectField,
            ComboBox<SubjectOption> subjectSelector) {
        customSubjectField.setVisible(false);
        customSubjectField.setManaged(false);
        Runnable syncCustomSubject = () -> {
            String topic = topicField.getText();
            customSubjectField.setText(subjectSelector.getValue() == null && topic != null
                    ? topic
                    : "");
        };
        topicField.textProperty().addListener(
                (observable, oldTopic, newTopic) -> syncCustomSubject.run()
        );
        subjectSelector.valueProperty().addListener(
                (observable, oldSubject, newSubject) -> syncCustomSubject.run()
        );
        syncCustomSubject.run();
    }

    private static void revealStudyResults(TitledPane resultsPane) {
        resultsPane.setExpanded(true);
        Platform.runLater(() -> {
            Node ancestor = resultsPane.getParent();
            ScrollPane containingScroll = null;
            while (ancestor != null) {
                if (ancestor instanceof ScrollPane scrollPane) {
                    containingScroll = scrollPane;
                }
                ancestor = ancestor.getParent();
            }
            if (containingScroll != null) {
                containingScroll.setVvalue(1.0);
            }
        });
    }

    private static void styleSubjectToolCard(
            Button actionButton,
            String icon,
            String title,
            String description,
            String toneClass) {
        actionButton.getStyleClass().removeAll("primary-button", "secondary-button");
        actionButton.getStyleClass().addAll("ai-subject-tool-card", toneClass);
        actionButton.setText("");
        actionButton.setAccessibleText(title + ". " + description);
        actionButton.setMaxWidth(Double.MAX_VALUE);
        actionButton.setMinHeight(94);
        actionButton.setPrefHeight(102);

        Label iconLabel = new Label(icon);
        iconLabel.getStyleClass().add("ai-subject-tool-icon");
        StackPane iconBox = new StackPane(iconLabel);
        iconBox.getStyleClass().add("ai-subject-tool-icon-box");

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("ai-subject-tool-title");
        Label descriptionLabel = new Label(description);
        descriptionLabel.setWrapText(true);
        descriptionLabel.getStyleClass().add("ai-subject-tool-description");
        VBox copy = new VBox(4, titleLabel, descriptionLabel);
        HBox.setHgrow(copy, Priority.ALWAYS);

        Label arrow = new Label("›");
        arrow.getStyleClass().add("ai-subject-tool-arrow");
        HBox card = new HBox(12, iconBox, copy, arrow);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMaxWidth(Double.MAX_VALUE);
        actionButton.setGraphic(card);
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
                "",
                null
        );
    }

    public static void showResourceSuggestionsDialog(
            Node owner,
            AiApiService aiApi,
            String initialTopic,
            List<SubjectOption> subjects,
            String subjectMessage) {
        showResourceSuggestionsDialog(
                owner,
                aiApi,
                initialTopic,
                subjects,
                subjectMessage,
                null
        );
    }

    public static void showResourceSuggestionsDialog(
            Node owner,
            AiApiService aiApi,
            String initialTopic,
            List<SubjectOption> subjects,
            String subjectMessage,
            Function<List<ResourceItem>, CompletableFuture<Void>> saveForLaterAction) {
        Window ownerWindow = owner == null || owner.getScene() == null
                ? null
                : owner.getScene().getWindow();
        List<Screen> ownerScreens = ownerWindow == null
                ? List.of()
                : Screen.getScreensForRectangle(
                        ownerWindow.getX(),
                        ownerWindow.getY(),
                        ownerWindow.getWidth(),
                        ownerWindow.getHeight()
                );
        Rectangle2D visualBounds = ownerScreens.isEmpty()
                ? Screen.getPrimary().getVisualBounds()
                : ownerScreens.get(0).getVisualBounds();
        double dialogWidth = Math.min(1120, Math.max(720, visualBounds.getWidth() - 32));
        double dialogHeight = Math.min(760, Math.max(520, visualBounds.getHeight() - 56));
        Dialog<Void> dialog = createDialog(
                owner,
                "AI Learning Resource Suggestions",
                dialogWidth,
                dialogHeight
        );
        dialog.getDialogPane().getButtonTypes().clear();
        dialog.getDialogPane().getStyleClass().add("ai-resource-dialog-pane");
        dialog.getDialogPane().setPrefSize(dialogWidth, dialogHeight);
        dialog.getDialogPane().setMinSize(
                Math.min(900, dialogWidth),
                Math.min(600, dialogHeight)
        );
        dialog.setResizable(true);

        ComboBox<SubjectOption> subjectSelector = new ComboBox<>();
        if (subjects != null && !subjects.isEmpty()) {
            subjectSelector.getItems().setAll(subjects);
            subjectSelector.getSelectionModel().selectFirst();
        }
        subjectSelector.setPromptText("Choose a subject (optional)");
        subjectSelector.setMaxWidth(Double.MAX_VALUE);
        subjectSelector.setConverter(new StringConverter<>() {
            @Override
            public String toString(SubjectOption subject) {
                if (subject == null) {
                    return "";
                }
                return nonBlankOr(subject.subjectCode(), "Subject") + " · "
                        + nonBlankOr(subject.subjectName(), "Unnamed subject");
            }

            @Override
            public SubjectOption fromString(String value) {
                return subjectSelector.getItems().stream()
                        .filter(subject -> toString(subject).equals(value))
                        .findFirst()
                        .orElse(null);
            }
        });
        TextField topicField = new TextField(initialTopic == null ? "" : initialTopic);
        topicField.setPromptText("Optional: add a topic or skill (e.g., Data Structures, SQL indexing)");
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
        fetchButton.getStyleClass().addAll("primary-button", "ai-resource-fetch-button");
        ProgressIndicator spinner = createSpinner();
        Label statusLabel = createStatusBanner(
                "Select a subject or enter a topic. Database and AI suggestions are labeled separately."
        );
        statusLabel.getStyleClass().add("ai-resource-status");
        Label subjectMessageLabel = new Label(
                subjectMessage == null ? "" : subjectMessage
        );
        subjectMessageLabel.setWrapText(true);
        subjectMessageLabel.getStyleClass().add("ai-status-banner");
        subjectMessageLabel.setVisible(!subjectMessageLabel.getText().isBlank());
        subjectMessageLabel.setManaged(subjectMessageLabel.isVisible());

        Label sourceInfoLabel = new Label("Recommendations have not been loaded yet.");
        sourceInfoLabel.setWrapText(true);
        sourceInfoLabel.getStyleClass().add("ai-resource-source-copy");
        Label verifiedContentLabel = new Label("✓  Verified content is labeled on each resource");
        verifiedContentLabel.getStyleClass().addAll(
                "ai-resource-verified-indicator",
                "ai-resource-source-copy"
        );
        Label subjectSummaryLabel = new Label(subjectSummary(subjectSelector.getValue()));
        subjectSummaryLabel.setWrapText(true);
        subjectSummaryLabel.getStyleClass().add("ai-resource-subject-summary");

        VBox outputBox = new VBox(10);
        outputBox.getStyleClass().add("ai-resource-results-list");
        ScrollPane scroll = new ScrollPane(outputBox);
        scroll.setFitToWidth(true);
        scroll.setPannable(true);
        scroll.getStyleClass().add("ai-resource-results-scroll");
        scroll.setMinHeight(0);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        HBox.setHgrow(scroll, Priority.ALWAYS);

        AtomicBoolean busy = new AtomicBoolean(false);
        AtomicReference<ResourceRecommendResponse> lastResponse = new AtomicReference<>();
        Label resourceCountLabel = new Label("0 resources");
        resourceCountLabel.getStyleClass().add("ai-resource-count-badge");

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
                lastResponse.set(resp);
                setStatusBanner(statusLabel, "Recommendations updated.", false);
                sourceInfoLabel.setText(resourceSourceSummary(resp));
                long verifiedCount = safeResourceList(resp.databaseResources()).stream()
                        .filter(ResourceItem::isVerified)
                        .count();
                verifiedContentLabel.setText(verifiedCount == 0
                        ? "✓  Verified content is identified separately from AI suggestions"
                        : "✓  " + verifiedCount + " database resource"
                                + (verifiedCount == 1 ? "" : "s") + " verified");
                renderResources(outputBox, resp, learnPlatformBox.getValue(),
                        practicePlatformBox.getValue(), typeBox.getValue(), resourceCountLabel);
            }));
        };
        fetchButton.setOnAction(e -> loadAction.run());
        learnPlatformBox.setOnAction(e -> {
            ResourceRecommendResponse response = lastResponse.get();
            if (response != null) {
                renderResources(outputBox, response, learnPlatformBox.getValue(),
                        practicePlatformBox.getValue(), typeBox.getValue(), resourceCountLabel);
            }
        });
        practicePlatformBox.setOnAction(e -> {
            ResourceRecommendResponse response = lastResponse.get();
            if (response != null) {
                renderResources(outputBox, response, learnPlatformBox.getValue(),
                        practicePlatformBox.getValue(), typeBox.getValue(), resourceCountLabel);
            }
        });
        typeBox.setOnAction(e -> {
            ResourceRecommendResponse response = lastResponse.get();
            if (response != null) {
                renderResources(outputBox, response, learnPlatformBox.getValue(),
                        practicePlatformBox.getValue(), typeBox.getValue(), resourceCountLabel);
            }
        });

        subjectSelector.valueProperty().addListener((observable, oldSubject, newSubject) ->
                subjectSummaryLabel.setText(subjectSummary(newSubject)));

        VBox subjectFilter = resourceFilter("Subject", subjectSelector);
        VBox difficultyFilter = resourceFilter("Difficulty", difficultyBox);
        VBox typeFilter = resourceFilter("Learn type", typeBox);
        VBox learnPlatformFilter = resourceFilter("Learn platform", learnPlatformBox);
        VBox practicePlatformFilter = resourceFilter(
                "Practice platform",
                practicePlatformBox
        );
        HBox filterRow = new HBox(
                10,
                subjectFilter,
                difficultyFilter,
                typeFilter,
                learnPlatformFilter,
                practicePlatformFilter
        );
        filterRow.getStyleClass().add("ai-resource-filter-row");
        filterRow.setAlignment(Pos.CENTER_LEFT);
        subjectFilter.setMinWidth(170);
        difficultyFilter.setMinWidth(105);
        typeFilter.setMinWidth(130);
        learnPlatformFilter.setMinWidth(155);
        practicePlatformFilter.setMinWidth(155);
        HBox.setHgrow(subjectFilter, Priority.ALWAYS);
        HBox.setHgrow(typeFilter, Priority.ALWAYS);
        HBox.setHgrow(learnPlatformFilter, Priority.ALWAYS);
        HBox.setHgrow(practicePlatformFilter, Priority.ALWAYS);

        HBox topicRow = new HBox(10, topicField, spinner);
        topicRow.setAlignment(Pos.CENTER_LEFT);
        topicRow.getStyleClass().add("ai-resource-topic-row");
        HBox.setHgrow(topicField, Priority.ALWAYS);
        topicField.setMaxWidth(Double.MAX_VALUE);

        VBox filtersPanel = new VBox(
                10,
                filterRow,
                subjectSummaryLabel,
                topicRow,
                subjectMessageLabel,
                statusLabel
        );
        filtersPanel.getStyleClass().add("ai-resource-filters-panel");

        Button openNewTabButton = new Button("↗  Open in New Tab");
        openNewTabButton.getStyleClass().add("ai-resource-quick-action");
        openNewTabButton.setMaxWidth(Double.MAX_VALUE);
        openNewTabButton.setOnAction(event -> {
            ResourceRecommendResponse response = lastResponse.get();
            List<ResourceItem> visible = filteredResourceItems(
                    response,
                    learnPlatformBox.getValue(),
                    practicePlatformBox.getValue(),
                    typeBox.getValue()
            );
            ResourceItem firstSafe = visible.stream()
                    .filter(item -> item.urlValidated()
                            && AiApiService.isSafeResourceUrl(item.url()))
                    .findFirst()
                    .orElse(null);
            if (firstSafe == null) {
                setStatusBanner(
                        statusLabel,
                        "There are no validated links to open yet.",
                        true
                );
                return;
            }
            openExternalUrl(firstSafe.url());
        });

        Button downloadButton = new Button("⬇  Download List");
        downloadButton.getStyleClass().add("ai-resource-quick-action");
        downloadButton.setMaxWidth(Double.MAX_VALUE);
        downloadButton.setOnAction(event -> downloadResourceList(
                dialog.getDialogPane().getScene() == null
                        ? null
                        : dialog.getDialogPane().getScene().getWindow(),
                filteredResourceItems(
                        lastResponse.get(),
                        learnPlatformBox.getValue(),
                        practicePlatformBox.getValue(),
                        typeBox.getValue()
                ),
                statusLabel
        ));

        Button saveForLaterButton = new Button("♡  Save for Later");
        saveForLaterButton.getStyleClass().add("ai-resource-quick-action");
        saveForLaterButton.setMaxWidth(Double.MAX_VALUE);
        saveForLaterButton.setDisable(saveForLaterAction == null);
        if (saveForLaterAction == null) {
            saveForLaterButton.setTooltip(new Tooltip(
                    "Saving is available when the dialog is opened from Learning Resources."
            ));
        }
        saveForLaterButton.setOnAction(event -> {
            if (saveForLaterAction == null) {
                return;
            }
            List<ResourceItem> saveable = filteredResourceItems(
                    lastResponse.get(),
                    learnPlatformBox.getValue(),
                    practicePlatformBox.getValue(),
                    typeBox.getValue()
            ).stream()
                    .filter(item -> item.resourceId() != null
                            && !item.bookmarked()
                            && !"GEMINI_AI".equals(item.source())
                            && !"PLATFORM_FALLBACK".equals(item.source()))
                    .toList();
            if (saveable.isEmpty()) {
                setStatusBanner(
                        statusLabel,
                        "No unsaved database resources are available in this list.",
                        true
                );
                return;
            }
            saveForLaterButton.setDisable(true);
            setStatusBanner(statusLabel, "Saving resources for later...", false);
            saveForLaterAction.apply(saveable).whenComplete((ignored, error) ->
                    Platform.runLater(() -> {
                        saveForLaterButton.setDisable(false);
                        if (error != null) {
                            setStatusBanner(
                                    statusLabel,
                                    AiApiService.userMessage(error),
                                    true
                            );
                            return;
                        }
                        setStatusBanner(
                                statusLabel,
                                "Saved " + saveable.size()
                                        + " resource" + (saveable.size() == 1 ? "" : "s")
                                        + " for later.",
                                false
                        );
                    }));
        });

        VBox quickActionsCard = resourceDialogCard("Quick Actions");
        Label quickActionsHint = new Label("Open, export, or save resources for later.");
        quickActionsHint.setWrapText(true);
        quickActionsHint.getStyleClass().add("ai-resource-sidebar-copy");
        quickActionsCard.getChildren().addAll(
                quickActionsHint,
                fetchButton,
                openNewTabButton,
                downloadButton,
                saveForLaterButton
        );
        fetchButton.setMaxWidth(Double.MAX_VALUE);

        VBox sourceInfoCard = resourceDialogCard("Source Info");
        sourceInfoCard.getChildren().addAll(sourceInfoLabel, verifiedContentLabel);

        VBox sidebar = new VBox(10, quickActionsCard, sourceInfoCard);
        sidebar.getStyleClass().add("ai-resource-sidebar");
        sidebar.setMinWidth(215);
        sidebar.setPrefWidth(245);
        sidebar.setMaxWidth(270);

        Label resultsHeading = new Label("Recommended for You");
        resultsHeading.getStyleClass().add("ai-resource-results-title");
        HBox resultsHeadingRow = new HBox(10, resultsHeading, resourceCountLabel);
        resultsHeadingRow.setAlignment(Pos.CENTER_LEFT);
        VBox resultsPanel = new VBox(12, resultsHeadingRow, scroll);
        resultsPanel.getStyleClass().add("ai-resource-results-panel");
        HBox.setHgrow(resultsPanel, Priority.ALWAYS);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        HBox mainColumns = new HBox(16, sidebar, resultsPanel);
        mainColumns.getStyleClass().add("ai-resource-main-columns");
        VBox.setVgrow(mainColumns, Priority.ALWAYS);
        VBox.setVgrow(resultsPanel, Priority.ALWAYS);

        VBox main = new VBox(14, filtersPanel, mainColumns);
        main.getStyleClass().add("ai-resource-dialog-main");
        VBox.setVgrow(mainColumns, Priority.ALWAYS);

        HBox footer = buildResourceSuggestionsFooter(dialog);
        VBox content = new VBox(
                0,
                buildResourceSuggestionsHeader(dialog),
                main,
                footer
        );
        content.getStyleClass().add("ai-resource-dialog-root");
        VBox.setVgrow(main, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        loadAction.run();
        dialog.showAndWait();
    }

    static Button createResourceSuggestionsHeaderCloseButton(Dialog<?> dialog) {
        Button closeButton = new Button("X");
        closeButton.setAccessibleText("Close resource suggestions");
        closeButton.setTooltip(new Tooltip("Close"));
        closeButton.getStyleClass().add("ai-resource-header-close");
        closeButton.setOnAction(event -> closeAssistantDialog(dialog));
        return closeButton;
    }

    static Button createResourceSuggestionsFooterCloseButton(Dialog<?> dialog) {
        Button closeButton = new Button("Close");
        closeButton.setAccessibleText("Close resource suggestions");
        closeButton.getStyleClass().add("ai-resource-footer-close");
        closeButton.setOnAction(event -> closeAssistantDialog(dialog));
        return closeButton;
    }

    private static HBox buildResourceSuggestionsHeader(Dialog<?> dialog) {
        StackPane bookIcon = new StackPane();
        bookIcon.getStyleClass().add("ai-resource-header-book-icon");
        Label bookGlyph = new Label("▤");
        bookGlyph.getStyleClass().add("ai-resource-header-book-glyph");
        bookIcon.getChildren().add(bookGlyph);

        VBox titleBlock = new VBox(4);
        Label title = new Label("AI Learning Resource Suggestions");
        title.getStyleClass().add("ai-resource-header-title");
        Label subtitle = new Label(
                "Database resources first! AI suggestions and URL reachability are labeled separately."
        );
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("ai-resource-header-subtitle");
        titleBlock.getChildren().addAll(title, subtitle);
        HBox.setHgrow(titleBlock, Priority.ALWAYS);

        StackPane upperBook = new StackPane(new Label("▤"));
        upperBook.getStyleClass().addAll(
                "ai-resource-illustration-book",
                "ai-resource-illustration-book-upper"
        );
        StackPane lowerBook = new StackPane(new Label("▤"));
        lowerBook.getStyleClass().addAll(
                "ai-resource-illustration-book",
                "ai-resource-illustration-book-lower"
        );
        VBox bookStack = new VBox(4, upperBook, lowerBook);
        bookStack.setAlignment(Pos.CENTER);
        bookStack.getStyleClass().add("ai-resource-illustration-stack");
        Label sparkle = new Label("✦");
        sparkle.getStyleClass().add("ai-resource-illustration-sparkle");
        StackPane illustration = new StackPane(bookStack, sparkle);
        illustration.getStyleClass().add("ai-resource-header-illustration");
        HBox.setMargin(illustration, new Insets(0, 4, 0, 0));

        Button closeButton = createResourceSuggestionsHeaderCloseButton(dialog);
        HBox header = new HBox(14, bookIcon, titleBlock, illustration, closeButton);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("ai-resource-dialog-header");
        return header;
    }

    private static HBox buildResourceSuggestionsFooter(Dialog<?> dialog) {
        Label infoIcon = new Label("i");
        infoIcon.getStyleClass().add("ai-resource-footer-info-icon");
        Label message = new Label(
                "Database and AI results are labeled separately. Open Link is enabled only for validated URLs."
        );
        message.setWrapText(true);
        message.getStyleClass().add("ai-resource-footer-message");
        HBox note = new HBox(10, infoIcon, message);
        note.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(message, Priority.ALWAYS);

        Button closeButton = createResourceSuggestionsFooterCloseButton(dialog);
        HBox footer = new HBox(note, closeButton);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.getStyleClass().add("ai-resource-dialog-footer");
        HBox.setHgrow(note, Priority.ALWAYS);
        return footer;
    }

    private static VBox resourceFilter(String title, Node control) {
        Label label = new Label(title);
        label.getStyleClass().add("ai-resource-filter-label");
        control.getStyleClass().add("ai-resource-filter-control");
        VBox filter = new VBox(5, label, control);
        filter.getStyleClass().add("ai-resource-filter");
        HBox.setHgrow(filter, Priority.ALWAYS);
        return filter;
    }

    private static VBox resourceDialogCard(String title) {
        Label heading = new Label(title);
        heading.getStyleClass().add("ai-resource-sidebar-title");
        VBox card = new VBox(6, heading);
        card.setMaxWidth(Double.MAX_VALUE);
        card.getStyleClass().add("ai-resource-sidebar-card");
        return card;
    }

    private static String subjectSummary(SubjectOption subject) {
        if (subject == null) {
            return "No subject selected · enter a topic to search without a subject.";
        }
        return nonBlankOr(subject.subjectCode(), "Subject") + " · "
                + nonBlankOr(subject.subjectName(), "Unnamed subject")
                + "   |   Branch " + subject.branchId()
                + " · Semester " + subject.semesterId();
    }

    private static String resourceSourceSummary(ResourceRecommendResponse response) {
        StringBuilder summary = new StringBuilder("Source: ")
                .append(nonBlankOr(response.source(), "Unknown"));
        if (response.cached()) {
            summary.append(" · Cached result");
        }
        if (response.aiAvailable()) {
            summary.append(" · AI suggestions available");
        } else {
            summary.append(" · AI unavailable; showing database resources");
        }
        return summary.toString();
    }

    private static void downloadResourceList(
            Window owner,
            List<ResourceItem> resources,
            Label statusLabel) {
        if (resources.isEmpty()) {
            setStatusBanner(statusLabel, "There are no resources to download yet.", true);
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Download Learning Resources");
        chooser.setInitialFileName("learning-resources.csv");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("CSV files (*.csv)", "*.csv")
        );
        File target = chooser.showSaveDialog(owner);
        if (target == null) {
            return;
        }
        try {
            Files.writeString(
                    target.toPath(),
                    resourceListCsv(resources),
                    StandardCharsets.UTF_8
            );
            setStatusBanner(statusLabel, "Downloaded " + resources.size()
                    + " resource" + (resources.size() == 1 ? "" : "s") + ".", false);
        } catch (IOException error) {
            setStatusBanner(
                    statusLabel,
                    "Could not save the resource list: " + error.getMessage(),
                    true
            );
        }
    }

    private static String resourceListCsv(List<ResourceItem> resources) {
        StringBuilder csv = new StringBuilder(
                "Title,Description,Category,Type,Platform,Difficulty,URL,Source,Verified,Reachability\n"
        );
        for (ResourceItem item : resources) {
            csv.append(csvCell(item.title())).append(',')
                    .append(csvCell(item.description())).append(',')
                    .append(csvCell(displayResourceCategory(resourceCategory(item)))).append(',')
                    .append(csvCell(item.type())).append(',')
                    .append(csvCell(item.platform())).append(',')
                    .append(csvCell(item.difficulty())).append(',')
                    .append(csvCell(item.url())).append(',')
                    .append(csvCell(item.source())).append(',')
                    .append(csvCell(item.isVerified() ? "Verified" : "Not verified")).append(',')
                    .append(csvCell(item.urlVerified()
                            ? "Reachable"
                            : item.urlReachabilityChecked()
                                    ? "Unavailable"
                                    : "Not checked"))
                    .append('\n');
        }
        return csv.toString();
    }

    private static String csvCell(String value) {
        String safeValue = value == null ? "" : value;
        if (!safeValue.isEmpty() && "=+-@".indexOf(safeValue.charAt(0)) >= 0) {
            safeValue = "'" + safeValue;
        }
        return "\"" + safeValue.replace("\"", "\"\"") + "\"";
    }

    private static String resourceIcon(ResourceItem item) {
        return switch (resourceCategory(item)) {
            case "VIDEO_TUTORIALS" -> "▶";
            case "PDF_STUDY_NOTES" -> "▤";
            case "BOOKS" -> "▣";
            case "OFFICIAL_DOCUMENTATION" -> "⌘";
            case "ONLINE_COURSES" -> "▱";
            case "CODING_PRACTICE" -> "</>";
            default -> "↗";
        };
    }

    private static String resourceIconStyle(ResourceItem item) {
        return switch (resourceCategory(item)) {
            case "VIDEO_TUTORIALS" -> "ai-resource-icon-video";
            case "PDF_STUDY_NOTES" -> "ai-resource-icon-notes";
            case "BOOKS" -> "ai-resource-icon-book";
            case "OFFICIAL_DOCUMENTATION" -> "ai-resource-icon-docs";
            case "ONLINE_COURSES" -> "ai-resource-icon-course";
            case "CODING_PRACTICE" -> "ai-resource-icon-practice";
            default -> "ai-resource-icon-other";
        };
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
        showRoadmapPreviewDialog(owner, aiApi, activeRoadmap, null, null);
    }

    public static void showRoadmapPreviewDialog(
            Node owner,
            AiApiService aiApi,
            Roadmap activeRoadmap,
            String learnerName,
            String learnerEmail) {
        Dialog<Void> dialog = createDialog(
                owner,
                "AI Roadmap Preview (Read-Only)",
                1000,
                740
        );
        dialog.getDialogPane().getStyleClass().add("ai-roadmap-preview-dialog");
        dialog.getDialogPane().getButtonTypes().remove(ButtonType.CLOSE);
        dialog.getDialogPane().setMinSize(820, 620);
        dialog.setResizable(true);

        TextField careerGoalField = new TextField(
                activeRoadmap != null && activeRoadmap.careerPath() != null
                        ? activeRoadmap.careerPath()
                        : ""
        );
        careerGoalField.setPromptText("Target career (leave blank to use your profile career goal)");
        careerGoalField.getStyleClass().add("ai-roadmap-career-input");
        careerGoalField.setAccessibleText("Target career for the roadmap preview");
        ComboBox<Integer> weeksBox = new ComboBox<>();
        weeksBox.getItems().setAll(4, 6, 8, 12, 16);
        weeksBox.setValue(8);
        weeksBox.getStyleClass().add("ai-roadmap-weeks-selector");
        weeksBox.setAccessibleText("Roadmap duration in weeks");
        Button generateButton = new Button("Refresh Preview");
        generateButton.getStyleClass().add("ai-roadmap-generate-button");
        generateButton.setAccessibleText("Generate or refresh AI roadmap preview");
        ProgressIndicator spinner = createSpinner();
        Label statusLabel = createStatusBanner("Preparing your read-only roadmap preview...");
        statusLabel.getStyleClass().add("ai-roadmap-status");
        VBox outputBox = new VBox(12);
        outputBox.getStyleClass().add("ai-roadmap-stage-list");
        outputBox.getChildren().add(buildEmptyState(
                "Creating your learning path",
                "Your personalized stages will appear here shortly."
        ));
        ScrollPane scroll = new ScrollPane(outputBox);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("ai-roadmap-timeline-scroll");
        AtomicBoolean busy = new AtomicBoolean(false);
        RoadmapSidebar sidebar = buildRoadmapSidebar(
                learnerName,
                learnerEmail,
                activeRoadmap
        );
        Label readOnlyNotice = new Label(
                "This is a read-only preview. Your saved roadmap will not be changed."
        );
        readOnlyNotice.setWrapText(true);
        readOnlyNotice.getStyleClass().add("ai-roadmap-readonly-text");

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
                updateRoadmapSidebar(sidebar, resp, weeksBox.getValue());
                if (resp.disclaimer() != null && !resp.disclaimer().isBlank()) {
                    readOnlyNotice.setText(resp.disclaimer());
                }
                renderRoadmapPreview(outputBox, resp);
            }));
        };
        generateButton.setOnAction(e -> loadAction.run());

        Label durationLabel = new Label("Plan length");
        durationLabel.getStyleClass().add("ai-roadmap-control-label");
        HBox durationControl = new HBox(7, durationLabel, weeksBox);
        durationControl.setAlignment(Pos.CENTER_LEFT);
        HBox controls = new HBox(
                10,
                careerGoalField,
                durationControl,
                generateButton,
                spinner
        );
        controls.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(careerGoalField, Priority.ALWAYS);
        controls.getStyleClass().add("ai-roadmap-controls");

        Label timelineHeading = new Label("Your suggested learning path");
        timelineHeading.getStyleClass().add("ai-roadmap-timeline-title");
        VBox timelineContent = new VBox(10, controls, statusLabel, timelineHeading, scroll);
        timelineContent.getStyleClass().add("ai-roadmap-timeline-content");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        ScrollPane sidebarScroll = new ScrollPane(sidebar.content());
        sidebarScroll.setFitToWidth(true);
        sidebarScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sidebarScroll.getStyleClass().add("ai-roadmap-sidebar-scroll");
        sidebarScroll.setMinWidth(196);
        sidebarScroll.setPrefWidth(218);
        sidebarScroll.setMaxWidth(244);
        HBox mainContent = new HBox(14, sidebarScroll, timelineContent);
        mainContent.setPadding(new Insets(14, 18, 12, 18));
        mainContent.getStyleClass().add("ai-roadmap-main-content");
        HBox.setHgrow(timelineContent, Priority.ALWAYS);
        VBox.setVgrow(mainContent, Priority.ALWAYS);

        Button closeButton = new Button("Close");
        closeButton.getStyleClass().add("ai-roadmap-close-button");
        closeButton.setAccessibleText("Close AI Roadmap Preview");
        closeButton.setOnAction(event -> closeAssistantDialog(dialog));
        HBox footer = new HBox(12, new Label("◉"), readOnlyNotice, closeButton);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.getStyleClass().add("ai-roadmap-readonly-footer");
        HBox.setHgrow(readOnlyNotice, Priority.ALWAYS);

        VBox content = new VBox(
                0,
                buildRoadmapPreviewHeader(dialog),
                mainContent,
                footer
        );
        content.getStyleClass().add("ai-roadmap-preview-content");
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
        Window ownerWindow = owner == null || owner.getScene() == null
                ? null
                : owner.getScene().getWindow();
        List<Screen> ownerScreens = ownerWindow == null
                ? List.of()
                : Screen.getScreensForRectangle(
                        ownerWindow.getX(),
                        ownerWindow.getY(),
                        ownerWindow.getWidth(),
                        ownerWindow.getHeight()
                );
        Rectangle2D visualBounds = ownerScreens.isEmpty()
                ? Screen.getPrimary().getVisualBounds()
                : ownerScreens.get(0).getVisualBounds();
        double dialogWidth = Math.min(1100, Math.max(760, visualBounds.getWidth() - 32));
        double dialogHeight = Math.min(760, Math.max(520, visualBounds.getHeight() - 56));
        Dialog<Void> dialog = createDialog(
                owner,
                "AI Study Plan & Weekly Priorities",
                dialogWidth,
                dialogHeight
        );
        dialog.getDialogPane().getButtonTypes().clear();
        dialog.getDialogPane().getStyleClass().add("ai-study-plan-dialog-pane");
        dialog.getDialogPane().setPrefSize(dialogWidth, dialogHeight);
        dialog.getDialogPane().setMinSize(
                Math.min(800, dialogWidth),
                Math.min(560, dialogHeight)
        );
        dialog.setResizable(true);
        installStudyPlanEscapeHandler(dialog);

        Button refreshButton = new Button("Refresh Plan");
        refreshButton.getStyleClass().add("ai-study-plan-refresh-button");
        refreshButton.setAccessibleText("Refresh the AI study plan");
        ProgressIndicator spinner = createSpinner();
        Label statusLabel = createStatusBanner("Analyzing your tasks, schedules, and progress...");
        statusLabel.getStyleClass().add("ai-study-plan-source-banner");
        VBox outputBox = new VBox(10);
        outputBox.getStyleClass().add("ai-study-plan-content");
        ScrollPane scroll = new ScrollPane(outputBox);
        scroll.setFitToWidth(true);
        scroll.setPannable(true);
        scroll.setMinHeight(0);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("ai-study-plan-scroll");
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
        row.getStyleClass().add("ai-study-plan-actions-row");
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        row.setAlignment(Pos.CENTER_LEFT);
        VBox content = buildStudyPlanDialogLayout(dialog, row, scroll);
        dialog.getDialogPane().setContent(content);
        loadAction.accept(false);
        dialog.showAndWait();
    }

    static Button createStudyPlanHeaderCloseButton(Dialog<?> dialog) {
        Button closeButton = new Button("X");
        closeButton.setAccessibleText("Close AI study plan");
        closeButton.setTooltip(new Tooltip("Close study plan"));
        closeButton.getStyleClass().add("ai-study-plan-header-close");
        closeButton.setOnAction(event -> closeAssistantDialog(dialog));
        return closeButton;
    }

    static Button createStudyPlanFooterCloseButton(Dialog<?> dialog) {
        Button closeButton = new Button("Close");
        closeButton.setAccessibleText("Close AI study plan");
        closeButton.getStyleClass().add("ai-study-plan-footer-close");
        closeButton.setOnAction(event -> closeAssistantDialog(dialog));
        return closeButton;
    }

    static void installStudyPlanEscapeHandler(Dialog<?> dialog) {
        dialog.getDialogPane().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                closeAssistantDialog(dialog);
                event.consume();
            }
        });
    }

    static VBox buildStudyPlanDialogLayout(
            Dialog<?> dialog,
            HBox sourceActionRow,
            ScrollPane scroll) {
        HBox header = buildStudyPlanHeader(dialog);
        HBox footer = buildStudyPlanFooter(dialog);
        VBox content = new VBox(0, header, sourceActionRow, scroll, footer);
        content.getStyleClass().add("ai-study-plan-dialog-content");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return content;
    }

    private static HBox buildStudyPlanHeader(Dialog<?> dialog) {
        StackPane icon = new StackPane(new Label("✦"));
        icon.getStyleClass().add("ai-study-plan-header-icon");
        icon.getChildren().get(0).getStyleClass().add("ai-study-plan-header-icon-glyph");

        Label title = new Label("AI Study Plan & Weekly Priorities");
        title.getStyleClass().add("ai-study-plan-header-title");
        Label subtitle = new Label(
                "Your personalized plan to stay on track with your learning goals."
        );
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("ai-study-plan-header-subtitle");
        VBox copy = new VBox(4, title, subtitle);
        HBox.setHgrow(copy, Priority.ALWAYS);

        HBox header = new HBox(
                14,
                icon,
                copy,
                createStudyPlanHeaderCloseButton(dialog)
        );
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("ai-study-plan-header");
        return header;
    }

    private static HBox buildStudyPlanFooter(Dialog<?> dialog) {
        Label infoIcon = new Label("i");
        infoIcon.getStyleClass().add("ai-study-plan-footer-info-icon");
        Label notice = new Label(
                "Read-only plan — your tasks, schedules, and progress are not changed."
        );
        notice.setWrapText(true);
        notice.getStyleClass().add("ai-study-plan-footer-notice");
        HBox note = new HBox(10, infoIcon, notice);
        note.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(notice, Priority.ALWAYS);

        HBox footer = new HBox(note, createStudyPlanFooterCloseButton(dialog));
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.getStyleClass().add("ai-study-plan-footer");
        HBox.setHgrow(note, Priority.ALWAYS);
        return footer;
    }

    // 8 & 10: AI Academic Assistant (Multi-turn Chat)
    public static void showAssistantDialog(Node owner, AiApiService aiApi) {
        showAssistantDialog(owner, aiApi, null, null);
    }

    public static void showAssistantDialog(
            Node owner,
            AiApiService aiApi,
            String initialMessage) {
        showAssistantDialog(owner, aiApi, initialMessage, null);
    }

    public static void showAssistantDialog(
            Node owner,
            AiApiService aiApi,
            String initialMessage,
            String userName) {
        Dialog<Void> dialog = createDialog(
                owner,
                "AI Academic Assistant",
                980,
                700
        );
        dialog.getDialogPane().getStyleClass().add(
                "ai-assistant-dialog-pane"
        );
        dialog.getDialogPane().getButtonTypes().remove(ButtonType.CLOSE);
        dialog.getDialogPane().setMinSize(740, 540);
        dialog.setResizable(true);

        ComboBox<ConversationSummary> historySelector = new ComboBox<>();
        historySelector.setPromptText("Previous conversations");
        historySelector.setMaxWidth(Double.MAX_VALUE);
        historySelector.getStyleClass().add("ai-assistant-history");
        historySelector.setConverter(new StringConverter<>() {
            @Override
            public String toString(ConversationSummary conversation) {
                return conversation == null
                        ? ""
                        : nonBlankOr(
                                conversation.title(),
                                "Conversation " + conversation.conversationId()
                        );
            }

            @Override
            public ConversationSummary fromString(String value) {
                return historySelector.getItems().stream()
                        .filter(conversation -> toString(conversation)
                                .equals(value))
                        .findFirst()
                        .orElse(null);
            }
        });
        Button newChatButton = new Button("New Chat");
        newChatButton.getStyleClass().add("ai-assistant-secondary-button");
        Button deleteChatButton = new Button("Delete");
        deleteChatButton.getStyleClass().add("ai-assistant-secondary-button");

        CheckBox includeAcademicContext = createAcademicContextConsentControl();
        Label privacyDisclosure = createAcademicContextPrivacyDisclosure();
        VBox consentControl = new VBox(4, includeAcademicContext, privacyDisclosure);
        TitledPane privacySection = new TitledPane(
                "Privacy & academic context",
                consentControl
        );
        privacySection.setExpanded(false);
        privacySection.getStyleClass().add("ai-assistant-privacy");

        VBox transcript = new VBox(10);
        transcript.setPadding(new Insets(6));
        transcript.getChildren().add(buildAssistantEmptyState(
                "Let's learn something amazing today!",
                "Choose a suggestion or type a question to get started."
        ));
        transcript.getStyleClass().add("ai-assistant-transcript");
        ScrollPane scroll = wrapScroll(transcript);
        scroll.getStyleClass().add("ai-assistant-transcript-scroll");
        transcript.heightProperty().addListener((obs, o, n) -> Platform.runLater(() -> scroll.setVvalue(1.0)));

        TextArea inputArea = new TextArea();
        inputArea.setPromptText("Type your question here...");
        inputArea.setPrefRowCount(2);
        inputArea.setPrefHeight(72);
        inputArea.setMaxHeight(100);
        inputArea.setWrapText(true);
        inputArea.getStyleClass().add("ai-assistant-input");

        Button sendButton = new Button("➤");
        sendButton.setAccessibleText("Send message");
        sendButton.getStyleClass().add("ai-assistant-send-button");
        Button closeButton = new Button("Close");
        closeButton.setAccessibleText("Close AI Academic Assistant");
        closeButton.getStyleClass().add("ai-assistant-secondary-button");
        closeButton.setOnAction(event -> closeAssistantDialog(dialog));
        ProgressIndicator spinner = createSpinner();
        Label statusLabel = createStatusBanner("Ready.");
        statusLabel.getStyleClass().add("ai-assistant-status");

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
            transcript.getChildren().setAll(buildAssistantEmptyState(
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
                transcript.getChildren().setAll(buildAssistantEmptyState(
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

        HBox topRow = new HBox(
                8,
                historySelector,
                newChatButton,
                deleteChatButton
        );
        topRow.setAlignment(Pos.CENTER_LEFT);
        topRow.getStyleClass().add("ai-assistant-history-row");
        HBox.setHgrow(historySelector, Priority.ALWAYS);

        Label greetingIcon = new Label("👋");
        greetingIcon.getStyleClass().add("ai-assistant-greeting-icon");
        String greeting = userName == null || userName.isBlank()
                ? "Hello!"
                : "Hello, " + userName.trim() + "!";
        Label greetingLabel = new Label(greeting);
        greetingLabel.getStyleClass().add("ai-assistant-greeting");
        Label greetingSubtitle = new Label(
                "How can I help with your studies today?"
        );
        greetingSubtitle.getStyleClass().add(
                "ai-assistant-greeting-subtitle"
        );
        VBox greetingCopy = new VBox(3, greetingLabel, greetingSubtitle);
        HBox greetingRow = new HBox(10, greetingIcon, greetingCopy);
        greetingRow.setAlignment(Pos.CENTER_LEFT);
        greetingRow.getStyleClass().add("ai-assistant-greeting-row");

        FlowPane suggestions = buildAssistantSuggestions(inputArea);
        Label suggestionHeading = new Label("Try asking");
        suggestionHeading.getStyleClass().add("ai-assistant-section-label");
        VBox suggestionGroup = new VBox(7, suggestionHeading, suggestions);
        transcript.getChildren().addListener(
                (ListChangeListener<Node>) change -> {
                    boolean showWelcome = transcript.getChildren().stream()
                            .noneMatch(node -> node instanceof HBox);
                    greetingRow.setVisible(showWelcome);
                    greetingRow.setManaged(showWelcome);
                    suggestionGroup.setVisible(showWelcome);
                    suggestionGroup.setManaged(showWelcome);
                }
        );

        HBox composer = new HBox(9, inputArea, sendButton, spinner);
        composer.setAlignment(Pos.CENTER_LEFT);
        composer.getStyleClass().add("ai-assistant-composer");
        HBox.setHgrow(inputArea, Priority.ALWAYS);
        Label keyboardHint = new Label(
                "Enter to send · Shift+Enter for a new line"
        );
        keyboardHint.getStyleClass().add("ai-assistant-keyboard-hint");
        HBox statusRow = new HBox(8, statusLabel, closeButton);
        statusRow.setAlignment(Pos.CENTER_RIGHT);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        statusLabel.setMaxWidth(Double.MAX_VALUE);

        VBox chatPanel = new VBox(
                8,
                topRow,
                greetingRow,
                suggestionGroup,
                scroll,
                composer,
                keyboardHint,
                privacySection,
                statusRow
        );
        chatPanel.setPadding(new Insets(14));
        chatPanel.setMinHeight(0);
        chatPanel.getStyleClass().add("ai-assistant-chat-panel");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        VBox quickActions = buildAssistantQuickActions(inputArea);
        GridPane columns = new GridPane();
        columns.setHgap(14);
        columns.setVgap(14);
        columns.getStyleClass().add("ai-assistant-layout");
        GridPane.setHgrow(quickActions, Priority.ALWAYS);
        GridPane.setHgrow(chatPanel, Priority.ALWAYS);
        GridPane.setVgrow(quickActions, Priority.ALWAYS);
        GridPane.setVgrow(chatPanel, Priority.ALWAYS);
        RowConstraints contentRow = new RowConstraints();
        contentRow.setVgrow(Priority.ALWAYS);
        contentRow.setFillHeight(true);
        columns.getRowConstraints().add(contentRow);
        columns.add(quickActions, 0, 0);
        columns.add(chatPanel, 1, 0);
        columns.widthProperty().addListener(
                (observable, oldWidth, newWidth) ->
                        setAssistantResponsiveLayout(
                                columns,
                                quickActions,
                                chatPanel,
                                newWidth.doubleValue()
                        )
        );
        setAssistantResponsiveLayout(columns, quickActions, chatPanel, 980);

        VBox content = new VBox(0, buildAssistantHeader(dialog), columns);
        content.getStyleClass().add("ai-assistant-shell");
        VBox.setVgrow(columns, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        refreshConversations.run();
        if (initialMessage != null && !initialMessage.isBlank()) {
            inputArea.setText(initialMessage.trim());
            sendAction.run();
        }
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

    static void closeAssistantDialog(Dialog<?> dialog) {
        dialog.hide();
        if (dialog.getDialogPane().getScene() != null
                && dialog.getDialogPane().getScene().getWindow() != null) {
            dialog.getDialogPane().getScene().getWindow().hide();
        }
    }

    private static HBox buildAssistantHeader(Dialog<Void> dialog) {
        StackPane robot = buildAssistantRobot();
        Label title = new Label("AI Academic Assistant");
        title.getStyleClass().add("ai-assistant-header-title");
        Label subtitle = new Label("Your engineering study companion");
        subtitle.getStyleClass().add("ai-assistant-header-subtitle");
        VBox identity = new VBox(4, title, subtitle);
        HBox.setHgrow(identity, Priority.ALWAYS);

        Label badgeIcon = new Label("◆");
        badgeIcon.getStyleClass().add("ai-assistant-badge-icon");
        Label badgeText = new Label("Study Smart. Grow Better.");
        badgeText.getStyleClass().add("ai-assistant-badge-text");
        HBox badge = new HBox(7, badgeIcon, badgeText);
        badge.setAlignment(Pos.CENTER);
        badge.getStyleClass().add("ai-assistant-header-badge");

        Button closeButton = new Button("×");
        closeButton.setAccessibleText("Close AI Academic Assistant");
        closeButton.getStyleClass().add("ai-assistant-close-button");
        closeButton.setOnAction(event -> closeAssistantDialog(dialog));
        HBox header = new HBox(14, robot, identity, badge, closeButton);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("ai-assistant-header");
        return header;
    }

    private static StackPane buildAssistantRobot() {
        Circle glow = new Circle(37);
        glow.getStyleClass().add("ai-assistant-robot-glow");
        Circle leftEar = new Circle(8);
        leftEar.getStyleClass().add("ai-assistant-robot-ear");
        Circle rightEar = new Circle(8);
        rightEar.getStyleClass().add("ai-assistant-robot-ear");

        Circle antennaBulb = new Circle(4);
        antennaBulb.getStyleClass().add("ai-assistant-robot-antenna-bulb");
        Rectangle antennaStem = new Rectangle(2, 8);
        antennaStem.getStyleClass().add("ai-assistant-robot-antenna");
        VBox antenna = new VBox(-1, antennaBulb, antennaStem);
        antenna.setAlignment(Pos.CENTER);

        Region shell = new Region();
        shell.getStyleClass().add("ai-assistant-robot-shell");
        shell.setMinSize(62, 48);
        shell.setPrefSize(62, 48);
        shell.setMaxSize(62, 48);
        Circle leftEye = new Circle(3);
        leftEye.getStyleClass().add("ai-assistant-robot-eye");
        Circle rightEye = new Circle(3);
        rightEye.getStyleClass().add("ai-assistant-robot-eye");
        HBox eyes = new HBox(10, leftEye, rightEye);
        eyes.setAlignment(Pos.CENTER);
        Label smile = new Label("⌣");
        smile.getStyleClass().add("ai-assistant-robot-smile");
        VBox face = new VBox(0, eyes, smile);
        face.setAlignment(Pos.CENTER);
        StackPane head = new StackPane(shell, face);

        Region body = new Region();
        body.getStyleClass().add("ai-assistant-robot-body");
        body.setMinSize(38, 20);
        body.setPrefSize(38, 20);
        body.setMaxSize(38, 20);
        VBox robotBody = new VBox(-2, antenna, head, body);
        robotBody.setAlignment(Pos.CENTER);

        StackPane robot = new StackPane(glow, leftEar, rightEar, robotBody);
        robot.setMinSize(88, 82);
        robot.setPrefSize(88, 82);
        robot.setMaxSize(88, 82);
        StackPane.setAlignment(leftEar, Pos.CENTER_LEFT);
        StackPane.setAlignment(rightEar, Pos.CENTER_RIGHT);
        return robot;
    }

    private static VBox buildAssistantQuickActions(TextArea inputArea) {
        Label bolt = new Label("⚡");
        bolt.getStyleClass().add("ai-assistant-quick-title-icon");
        Label title = new Label("Quick Actions");
        title.getStyleClass().add("ai-assistant-quick-title");
        HBox heading = new HBox(8, bolt, title);
        heading.setAlignment(Pos.CENTER_LEFT);

        Button askQuestion = assistantQuickAction(
                "📘",
                "Ask a Question",
                "Get instant help",
                inputArea::requestFocus
        );
        Button studyPlan = assistantQuickAction(
                "💡",
                "Get Study Plan",
                "Plan your learning",
                () -> populateAssistantInput(
                        inputArea,
                        "Create a study plan for me."
                )
        );
        Button summarize = assistantQuickAction(
                "▤",
                "Summarize Topic",
                "In simple words",
                () -> populateAssistantInput(
                        inputArea,
                        "Summarize this topic: "
                )
        );
        Button findResources = assistantQuickAction(
                "▶",
                "Find Resources",
                "Notes, videos & more",
                () -> populateAssistantInput(
                        inputArea,
                        "Find resources for Java."
                )
        );

        Label tipIcon = new Label("✦");
        tipIcon.getStyleClass().add("ai-assistant-tip-icon");
        Label tipTitle = new Label("Study Tip");
        tipTitle.getStyleClass().add("ai-assistant-tip-title");
        Label tipCopy = new Label(
                "Be specific with your question for better results!"
        );
        tipCopy.setWrapText(true);
        tipCopy.getStyleClass().add("ai-assistant-tip-copy");
        VBox tipText = new VBox(4, tipTitle, tipCopy);
        HBox tip = new HBox(8, tipIcon, tipText);
        tip.setAlignment(Pos.TOP_LEFT);
        tip.getStyleClass().add("ai-assistant-tip-card");

        VBox panel = new VBox(
                11,
                heading,
                askQuestion,
                studyPlan,
                summarize,
                findResources,
                tip
        );
        panel.setMaxWidth(Double.MAX_VALUE);
        panel.getStyleClass().add("ai-assistant-quick-panel");
        return panel;
    }

    private static Button assistantQuickAction(
            String iconText,
            String titleText,
            String subtitleText,
            Runnable action) {
        Label icon = new Label(iconText);
        icon.getStyleClass().add("ai-assistant-action-icon");
        Label title = new Label(titleText);
        title.getStyleClass().add("ai-assistant-action-title");
        Label subtitle = new Label(subtitleText);
        subtitle.getStyleClass().add("ai-assistant-action-subtitle");
        VBox copy = new VBox(3, title, subtitle);
        Label arrow = new Label("›");
        arrow.getStyleClass().add("ai-assistant-action-arrow");
        HBox graphic = new HBox(10, icon, copy, arrow);
        graphic.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(copy, Priority.ALWAYS);

        Button button = new Button();
        button.setGraphic(graphic);
        button.setAccessibleText(titleText);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().add("ai-assistant-action-card");
        button.setOnAction(event -> action.run());
        return button;
    }

    private static FlowPane buildAssistantSuggestions(TextArea inputArea) {
        FlowPane suggestions = new FlowPane();
        suggestions.setHgap(7);
        suggestions.setVgap(7);
        suggestions.getStyleClass().add("ai-assistant-suggestions");
        suggestions.getChildren().addAll(
                assistantSuggestion(
                        "</>",
                        "Explain DSA in simple terms",
                        "Explain DSA in simple terms."
                ),
                assistantSuggestion(
                        "▦",
                        "Create a study plan",
                        "Create a study plan."
                ),
                assistantSuggestion(
                        "▤",
                        "Summarize this topic",
                        "Summarize this topic: "
                ),
                assistantSuggestion(
                        "▶",
                        "Find resources for Java",
                        "Find resources for Java."
                ),
                assistantSuggestion(
                        "▮",
                        "My progress",
                        "Summarize my learning progress."
                )
        );
        suggestions.getChildren().forEach(node ->
                ((Button) node).setOnAction(event ->
                        populateAssistantInput(
                                inputArea,
                                ((Button) node).getUserData().toString()
                        )
                )
        );
        return suggestions;
    }

    private static Button assistantSuggestion(
            String iconText,
            String label,
            String prompt) {
        Button button = new Button(label);
        button.setGraphic(new Label(iconText));
        button.setUserData(prompt);
        button.setAccessibleText(label);
        button.getStyleClass().add("ai-assistant-suggestion-chip");
        return button;
    }

    private static void populateAssistantInput(
            TextArea inputArea,
            String prompt) {
        inputArea.setText(prompt);
        inputArea.positionCaret(inputArea.getLength());
        inputArea.requestFocus();
    }

    private static VBox buildAssistantEmptyState(
            String titleText,
            String messageText) {
        Region leftPage = new Region();
        leftPage.getStyleClass().add("ai-assistant-book-page-left");
        Region rightPage = new Region();
        rightPage.getStyleClass().add("ai-assistant-book-page-right");
        HBox pages = new HBox(-2, leftPage, rightPage);
        pages.setAlignment(Pos.CENTER);

        Circle halo = new Circle(58);
        halo.getStyleClass().add("ai-assistant-book-halo");
        Label sparkleLeft = new Label("✦");
        sparkleLeft.getStyleClass().add("ai-assistant-book-sparkle");
        Label sparkleRight = new Label("✦");
        sparkleRight.getStyleClass().add("ai-assistant-book-sparkle");
        StackPane illustration = new StackPane(
                halo,
                pages,
                sparkleLeft,
                sparkleRight
        );
        illustration.setMinSize(170, 132);
        illustration.setPrefSize(190, 145);
        illustration.setMaxSize(220, 150);
        StackPane.setAlignment(sparkleLeft, Pos.TOP_LEFT);
        StackPane.setAlignment(sparkleRight, Pos.TOP_RIGHT);

        Label title = new Label(titleText);
        title.setWrapText(true);
        title.getStyleClass().add("ai-assistant-empty-title");
        Label message = new Label(messageText);
        message.setWrapText(true);
        message.getStyleClass().add("ai-assistant-empty-copy");
        VBox state = new VBox(10, illustration, title, message);
        state.setAlignment(Pos.CENTER);
        state.setMaxWidth(Double.MAX_VALUE);
        state.getStyleClass().addAll(
                "ai-empty-state",
                "ai-assistant-empty-state"
        );
        return state;
    }

    private static void setAssistantResponsiveLayout(
            GridPane layout,
            VBox quickActions,
            VBox chatPanel,
            double width) {
        boolean stack = width < 780;
        layout.getColumnConstraints().clear();
        ColumnConstraints first = new ColumnConstraints();
        first.setPercentWidth(stack ? 100 : 29);
        first.setHgrow(Priority.ALWAYS);
        first.setMinWidth(0);
        layout.getColumnConstraints().add(first);
        if (stack) {
            GridPane.setColumnIndex(chatPanel, 0);
            GridPane.setRowIndex(chatPanel, 0);
            GridPane.setColumnIndex(quickActions, 0);
            GridPane.setRowIndex(quickActions, 1);
        } else {
            ColumnConstraints second = new ColumnConstraints();
            second.setPercentWidth(71);
            second.setHgrow(Priority.ALWAYS);
            second.setMinWidth(0);
            layout.getColumnConstraints().add(second);
            GridPane.setColumnIndex(quickActions, 0);
            GridPane.setRowIndex(quickActions, 0);
            GridPane.setColumnIndex(chatPanel, 1);
            GridPane.setRowIndex(chatPanel, 0);
        }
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
        renderResources(
                container,
                resp,
                selectedLearnPlatform,
                selectedPracticePlatform,
                selectedType,
                null
        );
    }

    private static void renderResources(
            VBox container,
            ResourceRecommendResponse resp,
            String selectedLearnPlatform,
            String selectedPracticePlatform,
            String selectedType,
            Label resourceCountLabel) {
        container.getChildren().clear();
        List<ResourceItem> allResources = allResources(resp);
        if (resp.disclaimer() != null && !resp.disclaimer().isBlank()) {
            Label note = new Label(resp.disclaimer());
            note.setWrapText(true);
            note.getStyleClass().addAll(
                    "ai-status-banner",
                    "ai-resource-disclaimer"
            );
            note.setMaxWidth(Double.MAX_VALUE);
            container.getChildren().add(note);
        }

        List<ResourceItem> visibleResources = filteredResourceItems(
                resp,
                selectedLearnPlatform,
                selectedPracticePlatform,
                selectedType
        );
        if (resourceCountLabel != null) {
            resourceCountLabel.setText(visibleResources.size() + " resource"
                    + (visibleResources.size() == 1 ? "" : "s"));
        }

        if (visibleResources.isEmpty()) {
            if (allResources.isEmpty()) {
                VBox learnSection = resourceDialogCard("LEARN AND UNDERSTAND");
                for (String category : RESOURCE_CATEGORY_ORDER.subList(0, 5)) {
                    addResourceCategoryGroup(learnSection, category, List.of());
                }
                addUncategorizedLearningResources(learnSection, List.of());
                container.getChildren().add(learnSection);

                VBox practiceSection = resourceDialogCard("PRACTICE AND IMPROVE");
                addResourceCategoryGroup(
                        practiceSection,
                        "CODING_PRACTICE",
                        List.of()
                );
                container.getChildren().add(practiceSection);
            } else {
                VBox emptyState = buildEmptyState(
                        "No resources match these filters",
                        "Change the selected resource type or platform to see more recommendations."
                );
                emptyState.getStyleClass().add("ai-resource-filter-empty-state");
                container.getChildren().add(emptyState);
            }
            return;
        }

        visibleResources.forEach(item -> container.getChildren().add(resourceItemRow(item)));
    }

    private static List<ResourceItem> allResources(ResourceRecommendResponse response) {
        if (response == null) {
            return List.of();
        }
        List<ResourceItem> all = new ArrayList<>();
        all.addAll(safeResourceList(response.databaseResources()));
        all.addAll(safeResourceList(response.aiSuggestedResources()));
        return deduplicateResources(all);
    }

    private static List<ResourceItem> safeResourceList(List<ResourceItem> resources) {
        return resources == null
                ? List.of()
                : resources.stream().filter(Objects::nonNull).toList();
    }

    private static List<ResourceItem> filteredResourceItems(
            ResourceRecommendResponse response,
            String selectedLearnPlatform,
            String selectedPracticePlatform,
            String selectedType) {
        List<ResourceItem> allResources = allResources(response);
        List<ResourceItem> visible = new ArrayList<>(filterLearningResources(
                allResources,
                selectedLearnPlatform,
                selectedType
        ));
        visible.addAll(filterPracticeResources(allResources, selectedPracticePlatform));
        return deduplicateResources(visible);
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

    private static HBox resourceItemRow(ResourceItem item) {
        boolean platformFallback = "PLATFORM_FALLBACK".equals(item.source());
        boolean aiSuggested = "GEMINI_AI".equals(item.source()) || platformFallback;
        boolean safeUrl = item.urlValidated() && AiApiService.isSafeResourceUrl(item.url());
        Label sourceBadge = badgeLabel(
                platformFallback
                        ? "Platform Fallback"
                        : aiSuggested
                        ? "AI Suggested"
                        : item.isVerified() ? "Content Verified" : "Database record",
                aiSuggested ? "ai-badge-unverified" : "ai-badge-verified");

        FlowPane badges = new FlowPane(6, 6);
        badges.getStyleClass().add("ai-resource-card-badges");
        badges.getChildren().add(sourceBadge);
        if (platformFallback || "GEMINI_AI".equals(item.source())) {
            badges.getChildren().add(
                    badgeLabel("Content not verified", "ai-badge-unverified")
            );
        }
        if (safeUrl) {
            badges.getChildren().add(badgeLabel(
                    item.urlVerified()
                            ? "URL Reachability Checked · reachable"
                            : item.urlReachabilityChecked()
                                    ? "URL Reachability Checked · unavailable"
                                    : "URL Reachability not checked",
                    item.urlVerified() ? "ai-badge-verified" : "ai-badge-unverified"));
        }
        if (item.platform() != null && !item.platform().isBlank()) {
            badges.getChildren().add(badgeLabel(
                    displayPlatform(item.platform()),
                    "ai-platform-badge",
                    "ai-resource-chip"
            ));
        }
        if (item.type() != null && !item.type().isBlank()) {
            badges.getChildren().add(badgeLabel(
                    item.type(),
                    "ai-badge-pill",
                    "ai-resource-chip"
            ));
        }
        badges.getChildren().add(badgeLabel(
                displayResourceCategory(resourceCategory(item)),
                "ai-badge-pill",
                "ai-resource-chip"
        ));
        if (item.difficulty() != null && !item.difficulty().isBlank()) {
            badges.getChildren().add(badgeLabel(
                    item.difficulty(),
                    "ai-badge-pill",
                    "ai-resource-chip"
            ));
        }
        if (item.estimatedMinutes() != null && item.estimatedMinutes() > 0) {
            badges.getChildren().add(badgeLabel(
                    "~" + item.estimatedMinutes() + " min",
                    "ai-badge-pill",
                    "ai-resource-chip"
            ));
        }

        Label title = new Label(nonBlankOr(item.title(), "Untitled resource"));
        title.setWrapText(true);
        title.getStyleClass().add("ai-resource-card-title");
        Label desc = new Label(nonBlankOr(item.description(), "No description available."));
        desc.setWrapText(true);
        desc.getStyleClass().add("ai-resource-card-description");

        Label relevance = null;
        if (item.relevance() != null && !item.relevance().isBlank()) {
            relevance = new Label("Relevance: " + item.relevance());
            relevance.setWrapText(true);
            relevance.getStyleClass().add("ai-resource-card-relevance");
        }
        VBox details = new VBox(6, title, desc, badges);
        details.setMinWidth(0);
        if (relevance != null) {
            details.getChildren().add(relevance);
        }
        details.getStyleClass().add("ai-resource-card-content");

        StackPane iconBox = new StackPane(new Label(resourceIcon(item)));
        iconBox.getStyleClass().addAll(
                "ai-resource-card-icon",
                resourceIconStyle(item)
        );
        Button open = new Button("Open Link");
        open.getStyleClass().add("ai-resource-open-link");
        open.setDisable(!safeUrl);
        if (!safeUrl) {
            open.setTooltip(new Tooltip(
                    "Opening is disabled because this URL has not passed validation."
            ));
        } else {
            open.setOnAction(e -> openExternalUrl(item.url()));
        }
        HBox row = new HBox(14, iconBox, details, open);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMaxWidth(Double.MAX_VALUE);
        row.getStyleClass().add("ai-resource-card");
        HBox.setHgrow(details, Priority.ALWAYS);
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

    private static HBox buildRoadmapPreviewHeader(Dialog<Void> dialog) {
        StackPane appIcon = new StackPane(new Label("⌖"));
        appIcon.getStyleClass().add("ai-roadmap-header-icon");
        Label iconLabel = (Label) appIcon.getChildren().get(0);
        iconLabel.getStyleClass().add("ai-roadmap-header-icon-glyph");

        Label title = new Label("AI Roadmap Preview (Read-Only)");
        title.getStyleClass().add("ai-roadmap-header-title");
        Label subtitle = new Label(
                "Personalized stage-by-stage suggestions without altering your saved roadmap."
        );
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("ai-roadmap-header-subtitle");
        VBox copy = new VBox(6, title, subtitle);
        HBox.setHgrow(copy, Priority.ALWAYS);

        Button closeButton = new Button("×");
        closeButton.setAccessibleText("Close AI Roadmap Preview");
        closeButton.getStyleClass().add("ai-roadmap-header-close");
        closeButton.setOnAction(event -> closeAssistantDialog(dialog));

        HBox header = new HBox(
                16,
                appIcon,
                copy,
                buildRoadmapPreviewArtwork(),
                closeButton
        );
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("ai-roadmap-preview-header");
        return header;
    }

    private static Pane buildRoadmapPreviewArtwork() {
        Pane artwork = new Pane();
        artwork.setMinSize(174, 84);
        artwork.setPrefSize(174, 84);
        artwork.setMaxSize(174, 84);
        artwork.getStyleClass().add("ai-roadmap-header-artwork");

        javafx.scene.shape.Polygon map = new javafx.scene.shape.Polygon(
                12, 47, 29, 24, 57, 31, 82, 16, 111, 24,
                139, 16, 160, 37, 145, 62, 115, 71, 84, 62,
                55, 72, 30, 63
        );
        map.getStyleClass().add("ai-roadmap-art-map");
        Polyline route = new Polyline(27, 49, 52, 43, 76, 51, 101, 38, 129, 44, 148, 29);
        route.getStyleClass().add("ai-roadmap-art-route");
        artwork.getChildren().addAll(map, route);
        addRoadmapArtPin(artwork, 52, 43);
        addRoadmapArtPin(artwork, 101, 38);
        addRoadmapArtPin(artwork, 148, 29);
        return artwork;
    }

    private static void addRoadmapArtPin(Pane artwork, double x, double y) {
        Circle pin = new Circle(x, y, 7);
        pin.getStyleClass().add("ai-roadmap-art-pin");
        Circle center = new Circle(x, y, 2.5);
        center.getStyleClass().add("ai-roadmap-art-pin-center");
        artwork.getChildren().addAll(pin, center);
    }

    private static RoadmapSidebar buildRoadmapSidebar(
            String learnerName,
            String learnerEmail,
            Roadmap activeRoadmap) {
        VBox sidebar = new VBox(10);
        sidebar.getStyleClass().add("ai-roadmap-sidebar");

        StackPane avatar = new StackPane();
        avatar.getStyleClass().add("ai-roadmap-learner-avatar");
        Label avatarText = new Label(initialsFor(nonBlankOr(learnerName, "Learner")));
        avatarText.getStyleClass().add("ai-roadmap-learner-avatar-text");
        avatar.getChildren().add(avatarText);

        Label name = new Label(nonBlankOr(learnerName, "Learner"));
        name.setWrapText(true);
        name.getStyleClass().add("ai-roadmap-learner-name");
        Label email = new Label(nonBlankOr(learnerEmail, "Personal learning profile"));
        email.setWrapText(true);
        email.getStyleClass().add("ai-roadmap-learner-email");
        String currentRoadmap = activeRoadmap == null
                ? "No saved roadmap selected"
                : nonBlankOr(
                        activeRoadmap.roadmapTitle(),
                        nonBlankOr(activeRoadmap.careerPath(), "Saved roadmap")
                );
        Label currentRoadmapLabel = new Label("Current roadmap: " + currentRoadmap);
        currentRoadmapLabel.setWrapText(true);
        currentRoadmapLabel.getStyleClass().add("ai-roadmap-learner-roadmap");
        VBox learnerInfo = new VBox(5, avatar, name, email, currentRoadmapLabel);
        learnerInfo.setAlignment(Pos.CENTER_LEFT);
        learnerInfo.getStyleClass().addAll(
                "ai-roadmap-sidebar-card",
                "ai-roadmap-learner-card"
        );

        Circle availabilityDot = new Circle(5);
        availabilityDot.getStyleClass().add("ai-roadmap-availability-dot");
        Label availability = new Label("Preparing preview...");
        availability.setWrapText(true);
        availability.getStyleClass().add("ai-roadmap-availability-text");
        HBox availabilityCard = new HBox(9, availabilityDot, availability);
        availabilityCard.setAlignment(Pos.CENTER_LEFT);
        availabilityCard.getStyleClass().addAll(
                "ai-roadmap-sidebar-card",
                "ai-roadmap-availability-card"
        );

        Label totalStages = new Label("—");
        Label duration = new Label("Calculating...");
        Label focusArea = new Label(nonBlankOr(
                activeRoadmap == null ? null : activeRoadmap.careerPath(),
                "Based on your learning goal"
        ));
        VBox overview = new VBox(
                10,
                roadmapSidebarHeading("Quick Overview"),
                roadmapSidebarMetric("▥", "Total stages", totalStages),
                roadmapSidebarMetric("◷", "Estimated duration", duration),
                roadmapSidebarMetric("◎", "Focus area", focusArea)
        );
        overview.getStyleClass().add("ai-roadmap-sidebar-card");

        Label tipIcon = new Label("✦");
        tipIcon.getStyleClass().add("ai-roadmap-tip-icon");
        Label tipTitle = new Label("Learning tip");
        tipTitle.getStyleClass().add("ai-roadmap-tip-title");
        Label tipText = new Label(
                "Work through each stage in order and use its key topics to guide your study sessions."
        );
        tipText.setWrapText(true);
        tipText.getStyleClass().add("ai-roadmap-tip-text");
        VBox tipCopy = new VBox(5, tipTitle, tipText);
        VBox tip = new VBox(8, new HBox(8, tipIcon, tipCopy));
        tip.getStyleClass().addAll("ai-roadmap-sidebar-card", "ai-roadmap-tip-card");

        sidebar.getChildren().addAll(learnerInfo, availabilityCard, overview, tip);
        return new RoadmapSidebar(
                sidebar,
                availability,
                availabilityDot,
                totalStages,
                duration,
                focusArea
        );
    }

    private static Label roadmapSidebarHeading(String text) {
        Label heading = new Label(text);
        heading.getStyleClass().add("ai-roadmap-sidebar-heading");
        return heading;
    }

    private static HBox roadmapSidebarMetric(
            String iconText,
            String labelText,
            Label value) {
        Label icon = new Label(iconText);
        icon.getStyleClass().add("ai-roadmap-metric-icon");
        Label label = new Label(labelText);
        label.getStyleClass().add("ai-roadmap-metric-label");
        value.setWrapText(true);
        value.getStyleClass().add("ai-roadmap-metric-value");
        VBox copy = new VBox(2, label, value);
        HBox row = new HBox(8, icon, copy);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(copy, Priority.ALWAYS);
        return row;
    }

    private static String initialsFor(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1))
                .toUpperCase();
    }

    private static void updateRoadmapSidebar(
            RoadmapSidebar sidebar,
            RoadmapSuggestResponse response,
            Integer requestedWeeks) {
        List<RoadmapMilestone> milestones = response.suggestedMilestones() == null
                ? List.of()
                : response.suggestedMilestones();
        boolean available = !milestones.isEmpty();
        sidebar.availability().setText(
                available ? "Roadmap available" : "No stages returned"
        );
        sidebar.availability().getStyleClass().removeAll(
                "ai-roadmap-availability-ready",
                "ai-roadmap-availability-empty"
        );
        sidebar.availabilityDot().getStyleClass().removeAll(
                "ai-roadmap-availability-dot-ready",
                "ai-roadmap-availability-dot-empty"
        );
        sidebar.availability().getStyleClass().add(available
                ? "ai-roadmap-availability-ready"
                : "ai-roadmap-availability-empty");
        sidebar.availabilityDot().getStyleClass().add(available
                ? "ai-roadmap-availability-dot-ready"
                : "ai-roadmap-availability-dot-empty");
        sidebar.totalStages().setText(Integer.toString(milestones.size()));
        int lastSuggestedWeek = milestones.stream()
                .mapToInt(RoadmapMilestone::week)
                .max()
                .orElse(0);
        int durationWeeks = lastSuggestedWeek > 0
                ? lastSuggestedWeek
                : requestedWeeks == null ? 0 : requestedWeeks;
        sidebar.duration().setText(durationWeeks > 0
                ? "~" + durationWeeks + " weeks"
                : "Not specified");
        sidebar.focusArea().setText(nonBlankOr(
                response.careerName(),
                "Based on your learning goal"
        ));
    }

    static void renderRoadmapPreview(
            VBox container,
            RoadmapSuggestResponse response) {
        container.getChildren().clear();
        if (response.summary() != null && !response.summary().isBlank()) {
            VBox overview = new VBox(6);
            Label overviewTitle = new Label(
                    nonBlankOr(response.careerName(), "Roadmap overview")
            );
            overviewTitle.getStyleClass().add("ai-roadmap-overview-title");
            Label summary = new Label(response.summary());
            summary.setWrapText(true);
            summary.getStyleClass().add("ai-roadmap-overview-summary");
            overview.getChildren().addAll(overviewTitle, summary);
            overview.getStyleClass().add("ai-roadmap-overview-card");
            container.getChildren().add(overview);
        }

        List<String> missingSkills = nonBlankItems(response.missingSkills());
        if (!missingSkills.isEmpty()) {
            VBox gaps = new VBox(8, roadmapSectionHeading("Skills to strengthen"));
            FlowPane gapChips = createRoadmapChips(
                    missingSkills,
                    "ai-roadmap-gap-chip"
            );
            gaps.getChildren().add(gapChips);
            gaps.getStyleClass().add("ai-roadmap-gap-card");
            container.getChildren().add(gaps);
        }

        List<RoadmapMilestone> milestones = response.suggestedMilestones() == null
                ? List.of()
                : response.suggestedMilestones();
        if (milestones.isEmpty()) {
            container.getChildren().add(buildEmptyState(
                    "No roadmap stages were returned",
                    "Try refreshing the preview or adjusting the target career and plan length."
            ));
            return;
        }
        for (int index = 0; index < milestones.size(); index++) {
            container.getChildren().add(buildRoadmapStageItem(
                    milestones.get(index),
                    index,
                    milestones.size()
            ));
        }
    }

    private static HBox buildRoadmapStageItem(
            RoadmapMilestone milestone,
            int index,
            int stageCount) {
        int stageNumber = milestone.learningOrder() > 0
                ? milestone.learningOrder()
                : index + 1;
        StackPane number = new StackPane(new Label(Integer.toString(stageNumber)));
        number.getStyleClass().add("ai-roadmap-stage-number");
        number.getChildren().get(0).getStyleClass().add("ai-roadmap-stage-number-text");
        Region connector = new Region();
        connector.getStyleClass().add("ai-roadmap-timeline-line");
        VBox rail = new VBox(0, number, connector);
        rail.setAlignment(Pos.TOP_CENTER);
        rail.setMinWidth(34);
        VBox.setVgrow(connector, Priority.ALWAYS);
        if (index == stageCount - 1) {
            connector.setVisible(false);
            connector.setManaged(false);
        }

        Label stageLabel = new Label(nonBlankOr(
                milestone.stage(),
                "Stage " + stageNumber
        ));
        stageLabel.getStyleClass().add("ai-roadmap-stage-eyebrow");
        Label title = new Label(nonBlankOr(milestone.title(), "Learning stage"));
        title.setWrapText(true);
        title.getStyleClass().add("ai-roadmap-stage-title");
        VBox titleCopy = new VBox(3, stageLabel, title);
        HBox.setHgrow(titleCopy, Priority.ALWAYS);

        List<String> timing = new ArrayList<>();
        if (milestone.week() > 0) {
            timing.add("Week " + milestone.week());
        }
        if (milestone.estimatedHours() > 0) {
            timing.add("~" + milestone.estimatedHours() + " hours");
        }
        Label duration = new Label(timing.isEmpty()
                ? "Suggested stage"
                : String.join(" · ", timing));
        duration.getStyleClass().add("ai-roadmap-stage-duration");
        HBox titleRow = new HBox(10, titleCopy, duration);
        titleRow.setAlignment(Pos.TOP_LEFT);

        String descriptionText = nonBlankOr(
                milestone.whyImportant(),
                nonBlankOr(
                        milestone.relatedSubject(),
                        "Work through this stage's learning activities at your own pace."
                )
        );
        Label description = new Label(descriptionText);
        description.setWrapText(true);
        description.getStyleClass().add("ai-roadmap-stage-description");

        FlowPane details = new FlowPane(6, 6);
        details.getStyleClass().add("ai-roadmap-stage-meta");
        addRoadmapMetaChip(details, milestone.focusSkill(), "ai-roadmap-meta-chip");
        addRoadmapMetaChip(details, milestone.relatedSubject(), "ai-roadmap-meta-chip");
        addRoadmapMetaChip(details, milestone.difficulty(), "ai-roadmap-meta-chip");

        VBox card = new VBox(10, titleRow, description);
        if (!details.getChildren().isEmpty()) {
            card.getChildren().add(details);
        }
        List<String> topics = nonBlankItems(milestone.topics());
        if (!topics.isEmpty()) {
            VBox topicSection = new VBox(
                    6,
                    roadmapSectionHeading("Key topics"),
                    createRoadmapChips(topics, "ai-roadmap-topic-chip")
            );
            card.getChildren().add(topicSection);
        }
        List<String> prerequisites = nonBlankItems(milestone.prerequisites());
        if (!prerequisites.isEmpty()) {
            VBox prerequisitesSection = new VBox(
                    5,
                    roadmapSectionHeading("Prerequisites"),
                    createRoadmapChips(
                            prerequisites,
                            "ai-roadmap-prerequisite-chip"
                    )
            );
            card.getChildren().add(prerequisitesSection);
        }
        List<String> tasks = nonBlankItems(milestone.tasks());
        if (!tasks.isEmpty()) {
            VBox taskSection = new VBox(4, roadmapSectionHeading("Learning activities"));
            for (String task : tasks) {
                Label taskLabel = new Label("• " + task);
                taskLabel.setWrapText(true);
                taskLabel.getStyleClass().add("ai-roadmap-task");
                taskSection.getChildren().add(taskLabel);
            }
            card.getChildren().add(taskSection);
        }
        if (milestone.miniProject() != null && !milestone.miniProject().isBlank()) {
            VBox project = new VBox(
                    4,
                    roadmapSectionHeading("Mini project"),
                    wrappedRoadmapLabel(
                            milestone.miniProject(),
                            "ai-roadmap-project-copy"
                    )
            );
            project.getStyleClass().add("ai-roadmap-project");
            card.getChildren().add(project);
        }
        card.getStyleClass().add("ai-roadmap-stage-card");

        HBox item = new HBox(10, rail, card);
        item.setAlignment(Pos.TOP_LEFT);
        item.getStyleClass().add("ai-roadmap-stage-item");
        HBox.setHgrow(card, Priority.ALWAYS);
        return item;
    }

    private static Label roadmapSectionHeading(String text) {
        Label heading = new Label(text);
        heading.getStyleClass().add("ai-roadmap-section-heading");
        return heading;
    }

    private static FlowPane createRoadmapChips(
            List<String> values,
            String styleClass) {
        FlowPane chips = new FlowPane(6, 6);
        chips.getStyleClass().add("ai-roadmap-chip-flow");
        for (String value : values) {
            Label chip = new Label(value);
            chip.setWrapText(true);
            chip.getStyleClass().add(styleClass);
            chips.getChildren().add(chip);
        }
        return chips;
    }

    private static void addRoadmapMetaChip(
            FlowPane container,
            String value,
            String styleClass) {
        if (value == null || value.isBlank()) {
            return;
        }
        Label chip = new Label(value);
        chip.setWrapText(true);
        chip.getStyleClass().add(styleClass);
        container.getChildren().add(chip);
    }

    private static Label wrappedRoadmapLabel(String text, String styleClass) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add(styleClass);
        return label;
    }

    private static List<String> nonBlankItems(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        return values.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim)
                .toList();
    }

    private record RoadmapSidebar(
            VBox content,
            Label availability,
            Circle availabilityDot,
            Label totalStages,
            Label duration,
            Label focusArea) {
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

    static void renderStudyPlan(VBox container, StudyRecommendationsResponse resp) {
        container.getChildren().clear();
        if (!container.getStyleClass().contains("ai-study-plan-content")) {
            container.getStyleClass().add("ai-study-plan-content");
        }
        container.getChildren().add(buildStudyPlanOverview(resp));

        if (resp.summary() != null && !resp.summary().isBlank()) {
            VBox snapshot = studyPlanCard("Study Plan Snapshot");
            Label summary = new Label(resp.summary());
            summary.setWrapText(true);
            summary.getStyleClass().add("ai-study-plan-summary");
            snapshot.getChildren().add(summary);
            container.getChildren().add(snapshot);
        }

        VBox priorities = studyPlanCard("Weekly Priorities");
        List<String> weeklyPriorities = resp.weeklyPriorities() == null
                ? List.of()
                : resp.weeklyPriorities();
        if (weeklyPriorities.isEmpty()) {
            priorities.getChildren().add(studyPlanEmptyMessage(
                    "No weekly priorities are available for this plan."
            ));
        } else {
            weeklyPriorities.stream()
                    .filter(Objects::nonNull)
                    .filter(priority -> !priority.isBlank())
                    .forEach(priority -> priorities.getChildren().add(
                            studyPlanPriorityRow(priority)
                    ));
        }
        container.getChildren().add(priorities);

        VBox recommendations = studyPlanCard("Recommended Study Tasks");
        List<StudyRecommendationItem> studyTasks = resp.recommendations() == null
                ? List.of()
                : resp.recommendations();
        if (studyTasks.isEmpty()) {
            recommendations.getChildren().add(studyPlanEmptyMessage(
                    "No recommended study tasks are available right now."
            ));
        } else {
            studyTasks.stream()
                    .filter(Objects::nonNull)
                    .forEach(item -> recommendations.getChildren().add(
                            studyPlanTaskCard(item)
                    ));
        }
        container.getChildren().add(recommendations);

        if (resp.pacingTips() != null && !resp.pacingTips().isEmpty()) {
            VBox tips = studyPlanCard("Time-Management & Pacing Tips");
            resp.pacingTips().stream()
                    .filter(Objects::nonNull)
                    .filter(tip -> !tip.isBlank())
                    .forEach(tip -> tips.getChildren().add(studyPlanPriorityRow(tip)));
            if (tips.getChildren().size() > 1) {
                container.getChildren().add(tips);
            }
        }
    }

    private static VBox buildStudyPlanOverview(StudyRecommendationsResponse response) {
        double progress = response.currentOverallProgress();
        String progressText = Double.isFinite(progress)
                ? String.format(java.util.Locale.ROOT, "%.1f%%", progress)
                : "Not available";
        double visualProgress = Double.isFinite(progress)
                ? Math.max(0, Math.min(1, progress / 100))
                : 0;

        VBox overview = studyPlanCard("Your Progress Overview");
        ProgressBar progressBar = new ProgressBar(visualProgress);
        progressBar.setMaxWidth(Double.MAX_VALUE);
        progressBar.setAccessibleText("Overall progress " + progressText);
        progressBar.getStyleClass().add("ai-study-plan-progress-bar");
        HBox stats = new HBox(
                12,
                studyPlanStatCard("Overall Progress", progressText, "✦", "progress"),
                studyPlanStatCard(
                        "Pending Tasks",
                        Integer.toString(response.pendingTasksCount()),
                        "☷",
                        "tasks"
                ),
                studyPlanStatCard(
                        "Upcoming Schedules",
                        Integer.toString(response.upcomingSchedulesCount()),
                        "◷",
                        "schedules"
                )
        );
        stats.getStyleClass().add("ai-study-plan-stats-row");
        HBox.setHgrow(stats.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(stats.getChildren().get(1), Priority.ALWAYS);
        HBox.setHgrow(stats.getChildren().get(2), Priority.ALWAYS);
        overview.getChildren().addAll(progressBar, stats);
        return overview;
    }

    private static VBox studyPlanStatCard(
            String title,
            String value,
            String iconText,
            String colorStyle) {
        Label icon = new Label(iconText);
        icon.getStyleClass().add("ai-study-plan-stat-icon");
        Label heading = new Label(title);
        heading.getStyleClass().add("ai-study-plan-stat-heading");
        HBox labelRow = new HBox(8, icon, heading);
        labelRow.setAlignment(Pos.CENTER_LEFT);
        Label stat = new Label(value);
        stat.getStyleClass().add("ai-study-plan-stat-value");
        VBox card = new VBox(8, labelRow, stat);
        card.getStyleClass().addAll(
                "ai-study-plan-stat-card",
                "ai-study-plan-stat-" + colorStyle
        );
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private static VBox studyPlanCard(String title) {
        Label heading = new Label(title);
        heading.getStyleClass().add("ai-study-plan-section-title");
        VBox card = new VBox(12, heading);
        card.setMaxWidth(Double.MAX_VALUE);
        card.getStyleClass().add("ai-study-plan-section-card");
        return card;
    }

    private static HBox studyPlanPriorityRow(String text) {
        Label check = new Label("✓");
        check.getStyleClass().add("ai-study-plan-priority-check");
        Label priority = new Label(text);
        priority.setWrapText(true);
        priority.getStyleClass().add("ai-study-plan-priority-text");
        HBox row = new HBox(10, check, priority);
        row.setAlignment(Pos.TOP_LEFT);
        row.getStyleClass().add("ai-study-plan-priority-row");
        HBox.setHgrow(priority, Priority.ALWAYS);
        return row;
    }

    private static VBox studyPlanTaskCard(StudyRecommendationItem item) {
        String priority = nonBlankOr(item.priority(), "RECOMMENDED")
                .toUpperCase(java.util.Locale.ROOT);
        String priorityStyle = switch (priority) {
            case "HIGH" -> "high";
            case "MEDIUM" -> "medium";
            case "LOW" -> "low";
            default -> "other";
        };
        Label title = new Label(nonBlankOr(item.title(), "Study recommendation"));
        title.setWrapText(true);
        title.getStyleClass().add("ai-study-plan-task-title");
        Label priorityBadge = new Label(priority);
        priorityBadge.getStyleClass().addAll(
                "ai-study-plan-task-badge",
                "ai-study-plan-task-badge-" + priorityStyle
        );
        Label durationBadge = new Label(item.suggestedMinutes() > 0
                ? item.suggestedMinutes() + " min"
                : "Flexible duration");
        durationBadge.getStyleClass().addAll(
                "ai-study-plan-task-badge",
                "ai-study-plan-duration-badge"
        );
        HBox badges = new HBox(7, priorityBadge, durationBadge);
        badges.setAlignment(Pos.CENTER_LEFT);
        Label description = new Label(nonBlankOr(
                item.reason(),
                "A focused step to support your learning progress."
        ));
        description.setWrapText(true);
        description.getStyleClass().add("ai-study-plan-task-description");
        VBox card = new VBox(8, title, badges, description);
        card.getStyleClass().addAll(
                "ai-study-plan-task-card",
                "ai-study-plan-task-" + priorityStyle
        );
        if (item.action() != null && !item.action().isBlank()) {
            Label action = new Label("Next step  ·  " + item.action());
            action.setWrapText(true);
            action.getStyleClass().add("ai-study-plan-task-action");
            card.getChildren().add(action);
        }
        return card;
    }

    private static Label studyPlanEmptyMessage(String text) {
        Label message = new Label(text);
        message.setWrapText(true);
        message.getStyleClass().add("ai-study-plan-empty-message");
        return message;
    }

    private static void renderConversation(VBox transcript, ConversationDetailResponse detail) {
        transcript.getChildren().clear();
        if (detail.messages() == null || detail.messages().isEmpty()) {
            transcript.getChildren().add(buildAssistantEmptyState(
                    "Empty Conversation",
                    "Send a message below to continue."));
            return;
        }
        for (ConversationMessage msg : detail.messages()) {
            String speaker = "USER".equalsIgnoreCase(msg.role()) ? "You" : "Pathfinder AI";
            appendChatTurn(transcript, speaker, msg.content());
        }
    }

    static void appendChatTurn(VBox transcript, String speaker, String content) {
        boolean isUser = "You".equalsIgnoreCase(speaker);
        VBox bubble = new VBox(4);
        bubble.setMaxWidth(560);
        bubble.getStyleClass().add(isUser ? "ai-chat-bubble-user" : "ai-chat-bubble-assistant");

        Label sender = new Label(speaker);
        sender.getStyleClass().add("ai-chat-sender");
        Label body = new Label(nonBlankOr(content, ""));
        body.setWrapText(true);
        body.getStyleClass().add("ai-chat-message-body");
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

    private static Label badgeLabel(
            String text,
            String styleClass,
            String additionalStyleClass) {
        Label badge = badgeLabel(text, styleClass);
        badge.getStyleClass().add(additionalStyleClass);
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
