package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.service.AiApiService.ResourceItem;
import com.smartengineering.desktop.service.AiApiService.ResourceRecommendRequest;
import com.smartengineering.desktop.service.AiApiService.ResourceRecommendResponse;
import com.smartengineering.desktop.service.AiApiService.AssistantChatRequest;
import com.smartengineering.desktop.service.AiApiService.RoadmapMilestone;
import com.smartengineering.desktop.service.AiApiService.RoadmapSuggestResponse;
import com.smartengineering.desktop.service.AiApiService.StudyRecommendationItem;
import com.smartengineering.desktop.service.AiApiService.StudyRecommendationsResponse;
import com.smartengineering.desktop.service.StudentProfileApiService.SubjectOption;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiFeatureDialogsResourceTest {

    @BeforeAll
    static void startJavaFx() throws InterruptedException {
        CountDownLatch initialized = new CountDownLatch(1);
        try {
            Platform.startup(initialized::countDown);
        } catch (IllegalStateException alreadyInitialized) {
            initialized.countDown();
        }
        assertTrue(initialized.await(10, TimeUnit.SECONDS));
        Platform.setImplicitExit(false);
    }

    @Test
    void rendersAllSixCategoriesWithHelpfulEmptyStates() throws Exception {
        List<String> labels = onJavaFxThread(() -> {
            VBox container = new VBox();
            AiFeatureDialogs.renderResources(
                    container,
                    new ResourceRecommendResponse(
                            "DATABASE", false, false, null, List.of(), List.of(), null),
                    null,
                    null,
                    null
            );
            return labelsIn(container);
        });

        assertTrue(labels.containsAll(List.of(
                "Video Tutorials",
                "PDF / Study Notes",
                "Books",
                "Official Documentation",
                "Online Courses",
                "Coding Practice Platforms"
        )));
        assertTrue(labels.stream().anyMatch(label ->
                label.contains("No video tutorials available")));
        assertTrue(labels.stream().anyMatch(label ->
                label.contains("No coding practice platforms available")));
    }

    @Test
    void recommendationRequestKeepsSelectedSubjectAndTopicTogether() {
        SubjectOption subject = new SubjectOption(
                42,
                3,
                5,
                "CS301",
                "Data Structures",
                BigDecimal.valueOf(4),
                "Core data structures."
        );

        ResourceRecommendRequest request =
                AiFeatureDialogs.buildResourceRecommendRequest(
                        subject,
                        "  Binary Trees  ",
                        "BEGINNER",
                        null
                );

        assertEquals(42, request.subjectId());
        assertEquals("Binary Trees", request.topic());
        assertEquals("BEGINNER", request.difficulty());
        assertEquals(8, request.maxItems());
    }

    @Test
    void academicContextConsentStartsUncheckedAndControlsAssistantRequest() throws Exception {
        ConsentUiResult result = onJavaFxThread(() -> {
            CheckBox consent = AiFeatureDialogs.createAcademicContextConsentControl();
            boolean selectedByDefault = consent.isSelected();
            AssistantChatRequest withoutConsent =
                    AiFeatureDialogs.buildAssistantChatRequest(
                            12L, "What should I study?", consent.isSelected());
            consent.setSelected(true);
            AssistantChatRequest withConsent =
                    AiFeatureDialogs.buildAssistantChatRequest(
                            12L, "What should I study?", consent.isSelected());
            return new ConsentUiResult(
                    selectedByDefault,
                    AiFeatureDialogs.createAcademicContextPrivacyDisclosure().getText(),
                    withoutConsent,
                    withConsent
            );
        });

        assertFalse(result.selectedByDefault());
        assertFalse(result.withoutConsent().includeProgressContext());
        assertTrue(result.withConsent().includeProgressContext());
        assertTrue(result.disclosure().contains("Google Gemini"));
        assertTrue(result.disclosure().contains("branch/semester"));
    }

    @Test
    void assistantRepliesUseReadableTextColorsInBothThemes() throws Exception {
        onJavaFxThread(() -> {
            for (boolean darkTheme : List.of(false, true)) {
                VBox root = new VBox();
                if (darkTheme) {
                    root.getStyleClass().add("app-theme-dark");
                }
                VBox transcript = new VBox();
                root.getChildren().add(transcript);
                AiFeatureDialogs.appendChatTurn(
                        transcript,
                        "Pathfinder AI",
                        "The reply must be readable."
                );

                Label body = (Label) ((VBox) ((HBox) transcript.getChildren().get(0))
                        .getChildren().get(0)).getChildren().get(1);
                Scene scene = new Scene(root);
                scene.getStylesheets().add(getClass()
                        .getResource("/styles.css")
                        .toExternalForm());
                root.applyCss();

                assertEquals("The reply must be readable.", body.getText());
                assertTrue(body.getStyleClass().contains("ai-chat-message-body"));
                assertEquals(
                        darkTheme ? Color.web("#e6edf7") : Color.web("#26364f"),
                        body.getTextFill()
                );
            }
            return null;
        });
    }

    @Test
    void assistantCloseActionHidesTheDialog() throws Exception {
        boolean stillShowing = onJavaFxThread(() -> {
            Dialog<Void> dialog = new Dialog<>();
            dialog.show();
            AiFeatureDialogs.closeAssistantDialog(dialog);
            return dialog.isShowing();
        });

        assertFalse(stillShowing);
    }

    @Test
    void studyPlanRendersResponseDataAsOverviewPrioritiesAndTaskCards() throws Exception {
        StudyPlanRenderResult result = onJavaFxThread(() -> {
            VBox container = new VBox();
            AiFeatureDialogs.renderStudyPlan(container, studyPlanResponse());
            return new StudyPlanRenderResult(
                    labelsIn(container),
                    countNodesWithStyleClass(container, "ai-study-plan-stat-card"),
                    countNodesWithStyleClass(container, "ai-study-plan-priority-row"),
                    countNodesWithStyleClass(container, "ai-study-plan-task-card")
            );
        });

        assertTrue(result.labels().containsAll(List.of(
                "3.6%",
                "78",
                "0",
                "Weekly Priorities",
                "Finish the CAD model review.",
                "HIGH",
                "45 min",
                "Prepare the model review checklist."
        )));
        assertEquals(3, result.statCards());
        assertEquals(3, result.priorityRows());
        assertEquals(1, result.taskCards());
    }

    @Test
    void studyPlanTypographySupportsLightAndDarkThemes() throws Exception {
        onJavaFxThread(() -> {
            for (boolean darkTheme : List.of(false, true)) {
                VBox root = new VBox();
                if (darkTheme) {
                    root.getStyleClass().add("app-theme-dark");
                }
                VBox content = new VBox();
                AiFeatureDialogs.renderStudyPlan(content, studyPlanResponse());
                root.getChildren().add(content);
                Scene scene = new Scene(root);
                scene.getStylesheets().add(getClass()
                        .getResource("/styles.css")
                        .toExternalForm());
                root.applyCss();

                Label statValue = labelWithStyleClass(
                        content,
                        "ai-study-plan-stat-value"
                );
                assertEquals(
                        darkTheme ? Color.web("#f1edf8") : Color.web("#302943"),
                        statValue.getTextFill()
                );
            }
            return null;
        });
    }

    @Test
    void studyPlanHeaderAndFooterCloseButtonsHideTheDialog() throws Exception {
        List<Boolean> stillShowing = onJavaFxThread(() -> {
            Dialog<Void> headerDialog = new Dialog<>();
            headerDialog.show();
            AiFeatureDialogs.createStudyPlanHeaderCloseButton(headerDialog).fire();

            Dialog<Void> footerDialog = new Dialog<>();
            footerDialog.show();
            AiFeatureDialogs.createStudyPlanFooterCloseButton(footerDialog).fire();
            return List.of(headerDialog.isShowing(), footerDialog.isShowing());
        });

        assertEquals(List.of(false, false), stillShowing);
    }

    @Test
    void studyPlanEscapeKeyClosesTheDialog() throws Exception {
        boolean stillShowing = onJavaFxThread(() -> {
            Dialog<Void> dialog = new Dialog<>();
            AiFeatureDialogs.installStudyPlanEscapeHandler(dialog);
            dialog.show();
            Event.fireEvent(
                    dialog.getDialogPane(),
                    new KeyEvent(
                            KeyEvent.KEY_PRESSED,
                            "",
                            "",
                            KeyCode.ESCAPE,
                            false,
                            false,
                            false,
                            false
                    )
            );
            return dialog.isShowing();
        });

        assertFalse(stillShowing);
    }

    @Test
    void studyPlanHeaderAndFooterStayOutsideScrollableContent() throws Exception {
        StudyPlanLayoutResult result = onJavaFxThread(() -> {
            Dialog<Void> dialog = new Dialog<>();
            HBox sourceRow = new HBox();
            ScrollPane scroll = new ScrollPane(new VBox(new Label("Scrollable body")));
            VBox content = AiFeatureDialogs.buildStudyPlanDialogLayout(
                    dialog,
                    sourceRow,
                    scroll
            );
            HBox header = (HBox) content.getChildren().get(0);
            HBox footer = (HBox) content.getChildren().get(3);
            return new StudyPlanLayoutResult(
                    content.getChildren().get(2) == scroll,
                    countNodesWithStyleClass(header, "ai-study-plan-header-close"),
                    countNodesWithStyleClass(footer, "ai-study-plan-footer-close")
            );
        });

        assertTrue(result.scrollIsCentralChild());
        assertEquals(1, result.headerCloseButtons());
        assertEquals(1, result.footerCloseButtons());
    }

    @Test
    void resourceSuggestionsHeaderCloseHidesTheDialog() throws Exception {
        boolean stillShowing = onJavaFxThread(() -> {
            Dialog<Void> dialog = new Dialog<>();
            dialog.show();
            AiFeatureDialogs.createResourceSuggestionsHeaderCloseButton(dialog).fire();
            return dialog.isShowing();
        });

        assertFalse(stillShowing);
    }

    @Test
    void resourceSuggestionsFooterCloseHidesTheDialog() throws Exception {
        boolean stillShowing = onJavaFxThread(() -> {
            Dialog<Void> dialog = new Dialog<>();
            dialog.show();
            AiFeatureDialogs.createResourceSuggestionsFooterCloseButton(dialog).fire();
            return dialog.isShowing();
        });

        assertFalse(stillShowing);
    }

    @Test
    void subjectToolPillsPreserveExistingDifficultyAndDepthValues() throws Exception {
        List<String> selectedValues = onJavaFxThread(() -> {
            ComboBox<String> difficulty = new ComboBox<>();
            difficulty.getItems().setAll("EASY", "MEDIUM", "HARD");
            difficulty.setValue("MEDIUM");
            FlowPane difficultyPills = AiFeatureDialogs.createSubjectOptionPills(
                    difficulty,
                    List.of("Easy", "Medium", "Hard"),
                    List.of("EASY", "MEDIUM", "HARD")
            );
            ((ToggleButton) difficultyPills.getChildren().get(2)).fire();

            ComboBox<String> notesDepth = new ComboBox<>();
            notesDepth.getItems().setAll("CONCISE", "STANDARD", "DETAILED");
            notesDepth.setValue("STANDARD");
            FlowPane depthPills = AiFeatureDialogs.createSubjectOptionPills(
                    notesDepth,
                    List.of("Concise", "Standard", "Detailed"),
                    List.of("CONCISE", "STANDARD", "DETAILED")
            );
            ((ToggleButton) depthPills.getChildren().get(0)).fire();
            return List.of(difficulty.getValue(), notesDepth.getValue());
        });

        assertEquals(List.of("HARD", "CONCISE"), selectedValues);
    }

    @Test
    void oneCustomTopicFeedsActionsWhenNoProfileSubjectIsSelected() throws Exception {
        CustomTopicBindingResult result = onJavaFxThread(() -> {
            TextField topic = new TextField();
            TextField hiddenSubjectName = new TextField();
            SubjectOption profileSubject = new SubjectOption(
                    42,
                    3,
                    5,
                    "CS301",
                    "Data Structures",
                    BigDecimal.valueOf(4),
                    "Core data structures."
            );
            ComboBox<SubjectOption> subjectSelector = new ComboBox<>();
            subjectSelector.getItems().add(profileSubject);
            AiFeatureDialogs.bindCustomTopicSubjectName(
                    topic,
                    hiddenSubjectName,
                    subjectSelector
            );

            topic.setText("Java");
            String topicOnlySubjectName = hiddenSubjectName.getText();
            subjectSelector.setValue(profileSubject);
            String profileSubjectName = hiddenSubjectName.getText();
            subjectSelector.getSelectionModel().clearSelection();
            String subjectNameAfterClearingSelection = hiddenSubjectName.getText();
            return new CustomTopicBindingResult(
                    topicOnlySubjectName,
                    profileSubjectName,
                    subjectNameAfterClearingSelection,
                    hiddenSubjectName.isVisible(),
                    hiddenSubjectName.isManaged()
            );
        });

        assertEquals("Java", result.topicOnlySubjectName());
        assertEquals("", result.profileSubjectName());
        assertEquals("Java", result.subjectNameAfterClearingSelection());
        assertFalse(result.visible());
        assertFalse(result.managed());
    }

    @Test
    void subjectToolResultsUseReadableTextColorsInBothThemes() throws Exception {
        onJavaFxThread(() -> {
            for (boolean darkTheme : List.of(false, true)) {
                VBox root = new VBox();
                if (darkTheme) {
                    root.getStyleClass().add("app-theme-dark");
                }
                Label response = new Label("Generated explanation content.");
                TitledPane results = new TitledPane(
                        "Study Results",
                        new VBox(response)
                );
                results.setExpanded(true);
                results.getStyleClass().add("ai-subject-results-pane");
                root.getChildren().add(results);
                Scene scene = new Scene(root);
                scene.getStylesheets().add(getClass()
                        .getResource("/styles.css")
                        .toExternalForm());
                root.applyCss();

                assertEquals(
                        darkTheme ? Color.web("#e6edf7") : Color.web("#26364f"),
                        response.getTextFill()
                );
            }
            return null;
        });
    }

    @Test
    void roadmapPreviewRendersResponseAsIndividualTimelineCardsAndTopicChips()
            throws Exception {
        RoadmapRenderResult result = onJavaFxThread(() -> {
            VBox container = new VBox();
            AiFeatureDialogs.renderRoadmapPreview(container, roadmapResponse());
            return new RoadmapRenderResult(
                    labelsIn(container),
                    countNodesWithStyleClass(container, "ai-roadmap-stage-card"),
                    countNodesWithStyleClass(container, "ai-roadmap-topic-chip"),
                    countNodesWithStyleClass(container, "ai-roadmap-stage-number")
            );
        });

        assertEquals(1, result.stageCards());
        assertEquals(2, result.topicChips());
        assertEquals(1, result.stageNumbers());
        assertTrue(result.labels().contains("Fluid Mechanics"));
        assertTrue(result.labels().contains("Bernoulli Principle"));
        assertTrue(result.labels().contains("Model airflow over a wing."));
        assertTrue(result.labels().contains("Understand how pressure and velocity interact."));
    }

    @Test
    void roadmapStageTypographyUsesReadableColorsInBothThemes() throws Exception {
        onJavaFxThread(() -> {
            for (boolean darkTheme : List.of(false, true)) {
                VBox root = new VBox();
                if (darkTheme) {
                    root.getStyleClass().add("app-theme-dark");
                }
                VBox stages = new VBox();
                AiFeatureDialogs.renderRoadmapPreview(stages, roadmapResponse());
                root.getChildren().add(stages);
                Scene scene = new Scene(root);
                scene.getStylesheets().add(getClass()
                        .getResource("/styles.css")
                        .toExternalForm());
                root.applyCss();

                Label stageTitle = labelWithStyleClass(
                        stages,
                        "ai-roadmap-stage-title"
                );
                assertEquals(
                        darkTheme ? Color.web("#f0ecff") : Color.web("#292047"),
                        stageTitle.getTextFill()
                );
            }
            return null;
        });
    }

    @Test
    void distinguishesReachableAiSuggestionsFromVerifiedResources() throws Exception {
        List<String> labels = onJavaFxThread(() -> {
            ResourceItem verified = new ResourceItem(
                    1,
                    "Official Java reference",
                    "DOCUMENTATION",
                    "OFFICIAL_DOCUMENTATION",
                    "OFFICIAL_DOCUMENTATION",
                    "https://docs.oracle.com/en/java/",
                    "Reference documentation.",
                    "ADVANCED",
                    30,
                    true,
                    true,
                    true,
                    "Official reference.",
                    true,
                    false,
                    "NOT_STARTED",
                    "DATABASE"
            );
            ResourceItem suggested = new ResourceItem(
                    null,
                    "Java video search",
                    "VIDEO",
                    "VIDEO_TUTORIALS",
                    "YOUTUBE",
                    "https://www.youtube.com/results?search_query=java",
                    "Topic-scoped platform search.",
                    "BEGINNER",
                    20,
                    true,
                    true,
                    true,
                    "Searches for Java tutorials.",
                    false,
                    false,
                    "NOT_STARTED",
                    "GEMINI_AI"
            );
            ResourceItem unreachable = new ResourceItem(
                    null,
                    "Unavailable Java reference",
                    "DOCUMENTATION",
                    "OFFICIAL_DOCUMENTATION",
                    "OFFICIAL_DOCUMENTATION",
                    "https://docs.oracle.com/en/java/unavailable",
                    "A reference URL that did not respond.",
                    "BEGINNER",
                    20,
                    true,
                    true,
                    false,
                    "Java reference.",
                    false,
                    false,
                    "NOT_STARTED",
                    "GEMINI_AI"
            );
            VBox container = new VBox();
            AiFeatureDialogs.renderResources(
                    container,
                    new ResourceRecommendResponse(
                            "DATABASE_PLUS_AI",
                            false,
                            true,
                            "test-model",
                            List.of(verified),
                            List.of(suggested, unreachable),
                            null
                    ),
                    null,
                    null,
                    null
            );
            return labelsIn(container);
        });

        assertTrue(labels.contains("Content Verified"));
        assertTrue(labels.contains("AI Suggested"));
        assertTrue(labels.contains("URL Reachability Checked · reachable"));
        assertTrue(labels.contains("URL Reachability Checked · unavailable"));
        assertTrue(labels.contains("Content not verified"));
    }

    @Test
    void resourceRecommendationsRenderAsCardsWithValidatedLinkActionsInBothThemes()
            throws Exception {
        onJavaFxThread(() -> {
            ResourceRecommendResponse response = new ResourceRecommendResponse(
                    "DATABASE_PLUS_AI",
                    false,
                    true,
                    "test-model",
                    List.of(),
                    List.of(
                            resource(
                                    "Java reference",
                                    "DOCUMENTATION",
                                    "OFFICIAL_DOCUMENTATION",
                                    "OFFICIAL_DOCUMENTATION",
                                    "https://docs.oracle.com/en/java/",
                                    "GEMINI_AI"
                            ),
                            resource(
                                    "Untrusted reference",
                                    "DOCUMENTATION",
                                    "OFFICIAL_DOCUMENTATION",
                                    "OTHER",
                                    "https://example.test/reference",
                                    "GEMINI_AI"
                            )
                    ),
                    null
            );

            for (boolean darkTheme : List.of(false, true)) {
                VBox root = new VBox();
                if (darkTheme) {
                    root.getStyleClass().add("app-theme-dark");
                }
                VBox results = new VBox();
                root.getChildren().add(results);
                AiFeatureDialogs.renderResources(
                        results,
                        response,
                        null,
                        null,
                        null
                );
                Scene scene = new Scene(root);
                scene.getStylesheets().add(getClass()
                        .getResource("/styles.css")
                        .toExternalForm());
                root.applyCss();

                assertEquals(2, countNodesWithStyleClass(results, "ai-resource-card"));
                List<Button> openButtons = buttonsWithStyleClass(
                        results,
                        "ai-resource-open-link"
                );
                assertEquals(2, openButtons.size());
                assertFalse(openButtons.get(0).isDisabled());
                assertTrue(openButtons.get(1).isDisabled());
                assertTrue(openButtons.get(0).getMinWidth() >= 100);
                Label title = labelWithStyleClass(results, "ai-resource-card-title");
                assertEquals(
                        darkTheme ? Color.web("#f1edf8") : Color.web("#302943"),
                        title.getTextFill()
                );
            }
            return null;
        });
    }

    @Test
    void deduplicatesTrackingUrlVariantsAndKeepsPracticeIndependentOfLearnType()
            throws Exception {
        List<String> allLabels = onJavaFxThread(() -> {
            ResourceItem firstVideo = resource(
                    "Java video search",
                    "VIDEO",
                    "VIDEO_TUTORIALS",
                    "YOUTUBE",
                    "https://www.youtube.com/results?search_query=java",
                    "GEMINI_AI"
            );
            ResourceItem duplicateVideo = resource(
                    "Different label, same video search",
                    "VIDEO",
                    "VIDEO_TUTORIALS",
                    "YOUTUBE",
                    "https://www.youtube.com/results?search_query=java&utm_source=mail",
                    "PLATFORM_FALLBACK"
            );
            ResourceItem book = resource(
                    "Python book search",
                    "BOOK",
                    "BOOKS",
                    "GOOGLE_BOOKS",
                    "https://books.google.com/books?q=python",
                    "PLATFORM_FALLBACK"
            );
            ResourceItem coding = resource(
                    "Python practice",
                    "CODING_CHALLENGE",
                    "CODING_PRACTICE",
                    "LEETCODE",
                    "https://leetcode.com/tag/array/",
                    "PLATFORM_FALLBACK"
            );
            ResourceRecommendResponse response = new ResourceRecommendResponse(
                    "DATABASE_PLUS_AI",
                    false,
                    true,
                    "test-model",
                    List.of(),
                    List.of(firstVideo, duplicateVideo, book, coding),
                    null
            );
            VBox container = new VBox();
            AiFeatureDialogs.renderResources(container, response, null, null, null);
            return labelsIn(container);
        });

        assertEquals(1, allLabels.stream()
                .filter("Java video search"::equals)
                .count());
        assertFalse(allLabels.contains("Different label, same video search"));

        List<String> bookFilterLabels = onJavaFxThread(() -> {
            ResourceRecommendResponse response = new ResourceRecommendResponse(
                    "DATABASE_PLUS_AI",
                    false,
                    true,
                    "test-model",
                    List.of(),
                    List.of(
                            resource(
                                    "Python book search",
                                    "BOOK",
                                    "BOOKS",
                                    "GOOGLE_BOOKS",
                                    "https://books.google.com/books?q=python",
                                    "PLATFORM_FALLBACK"
                            ),
                            resource(
                                    "Python video search",
                                    "VIDEO",
                                    "VIDEO_TUTORIALS",
                                    "YOUTUBE",
                                    "https://www.youtube.com/results?search_query=python",
                                    "PLATFORM_FALLBACK"
                            ),
                            resource(
                                    "Python practice",
                                    "CODING_CHALLENGE",
                                    "CODING_PRACTICE",
                                    "LEETCODE",
                                    "https://leetcode.com/tag/array/",
                                    "PLATFORM_FALLBACK"
                            )
                    ),
                    null
            );
            VBox container = new VBox();
            AiFeatureDialogs.renderResources(container, response, "Google Books", null, "BOOK");
            return labelsIn(container);
        });

        assertTrue(bookFilterLabels.contains("Python book search"));
        assertFalse(bookFilterLabels.contains("Python video search"));
        assertTrue(bookFilterLabels.contains("Python practice"));
    }

    private static ResourceItem resource(
            String title,
            String type,
            String category,
            String platform,
            String url,
            String source) {
        return new ResourceItem(
                null,
                title,
                type,
                category,
                platform,
                url,
                "Description for " + title,
                "BEGINNER",
                20,
                true,
                false,
                false,
                title,
                false,
                false,
                "NOT_STARTED",
                source
        );
    }

    private static List<String> labelsIn(Node node) {
        List<String> labels = new ArrayList<>();
        if (node instanceof Label label) {
            labels.add(label.getText());
        }
        if (node instanceof javafx.scene.Parent parent) {
            parent.getChildrenUnmodifiable().forEach(child -> labels.addAll(labelsIn(child)));
        }
        return labels;
    }

    private static long countNodesWithStyleClass(Node node, String styleClass) {
        long count = node.getStyleClass().contains(styleClass) ? 1 : 0;
        if (node instanceof javafx.scene.Parent parent) {
            count += parent.getChildrenUnmodifiable().stream()
                    .mapToLong(child -> countNodesWithStyleClass(child, styleClass))
                    .sum();
        }
        return count;
    }

    private static List<Button> buttonsWithStyleClass(Node node, String styleClass) {
        List<Button> buttons = new ArrayList<>();
        if (node instanceof Button button
                && button.getStyleClass().contains(styleClass)) {
            buttons.add(button);
        }
        if (node instanceof javafx.scene.Parent parent) {
            parent.getChildrenUnmodifiable().forEach(child ->
                    buttons.addAll(buttonsWithStyleClass(child, styleClass)));
        }
        return buttons;
    }

    private static Label labelWithStyleClass(Node node, String styleClass) {
        if (node instanceof Label label
                && label.getStyleClass().contains(styleClass)) {
            return label;
        }
        if (node instanceof javafx.scene.Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                Label found = labelWithStyleClass(child, styleClass);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static RoadmapSuggestResponse roadmapResponse() {
        return new RoadmapSuggestResponse(
                "AI",
                false,
                true,
                "test-model",
                "Aerodynamics Engineer",
                "Build a foundation in aerodynamics through guided stages.",
                0,
                List.of(),
                List.of(),
                List.of("Fluid mechanics"),
                List.of(new RoadmapMilestone(
                        "Foundation",
                        1,
                        2,
                        "Fluid Mechanics",
                        "Aerodynamics",
                        "Mechanical Engineering",
                        "BEGINNER",
                        12,
                        List.of("Pressure", "Bernoulli Principle"),
                        List.of("Basic Calculus"),
                        "Understand how pressure and velocity interact.",
                        List.of("Review core fluid properties."),
                        "Model airflow over a wing."
                )),
                "Preview only"
        );
    }

    private static StudyRecommendationsResponse studyPlanResponse() {
        return new StudyRecommendationsResponse(
                "AI_CAD",
                true,
                true,
                "test-model",
                "Engineering",
                3.6,
                78,
                0,
                List.of(new StudyRecommendationItem(
                        "Review CAD model constraints",
                        "HIGH",
                        45,
                        "Prepare the model review checklist.",
                        "Finish the CAD model review."
                )),
                List.of(
                        "Finish the CAD model review.",
                        "Practice engineering drawing standards."
                ),
                List.of("Use focused study blocks for technical reviews."),
                "Focus on one high-priority engineering task this week."
        );
    }

    private record RoadmapRenderResult(
            List<String> labels,
            long stageCards,
            long topicChips,
            long stageNumbers) {
    }

    private record StudyPlanRenderResult(
            List<String> labels,
            long statCards,
            long priorityRows,
            long taskCards) {
    }

    private record StudyPlanLayoutResult(
            boolean scrollIsCentralChild,
            long headerCloseButtons,
            long footerCloseButtons) {
    }

    private record ConsentUiResult(
            boolean selectedByDefault,
            String disclosure,
            AssistantChatRequest withoutConsent,
            AssistantChatRequest withConsent) {
    }

    private record CustomTopicBindingResult(
            String topicOnlySubjectName,
            String profileSubjectName,
            String subjectNameAfterClearingSelection,
            boolean visible,
            boolean managed) {
    }

    private static <T> T onJavaFxThread(java.util.concurrent.Callable<T> callable)
            throws Exception {
        FutureTask<T> task = new FutureTask<>(callable);
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }
}
