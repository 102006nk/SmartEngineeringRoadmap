package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.model.Roadmap;
import com.smartengineering.desktop.service.AiApiService;
import com.smartengineering.desktop.service.RoadmapApiService;

import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.StringConverter;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

public class LearningRoadmapView {

    private static final int SUMMARY_STEP_LIMIT = 3;

    private final RoadmapApiService apiService;
    private final AiApiService aiApi;
    private final Runnable onExploreCareers;
    private final BorderPane root;
    private final VBox pageContent;
    private final ScrollPane pageScrollPane;
    private final VBox roadmapPanel = new VBox(16);
    private final VBox timeline = new VBox(0);
    private final HBox selectorRow = new HBox(10);
    private final ComboBox<Roadmap> roadmapSelector = new ComboBox<>();
    private final Button refreshButton = new Button("Refresh");
    private final Button viewFullRoadmapButton =
            new Button("View Full Roadmap →");
    private final Button exploreCareersButton =
            new Button("Explore Careers");
    private final Label statusLabel = new Label("Loading your roadmaps...");
    private final Label roadmapTitleLabel = new Label();
    private final Label careerPathLabel = new Label();
    private final Label roadmapMetadataLabel = new Label();
    private final Label stepsHeading = new Label("Roadmap steps");

    private List<Roadmap> roadmaps = List.of();
    private GridPane mainSection;
    private VBox illustrationCard;
    private boolean loading;
    private boolean loadError;
    private long loadVersion;

    public LearningRoadmapView(
            AuthSession session,
            Runnable onExploreCareers) {
        apiService = new RoadmapApiService(session);
        aiApi = new AiApiService(session);
        this.onExploreCareers = Objects.requireNonNull(
                onExploreCareers,
                "onExploreCareers"
        );
        root = new BorderPane();
        root.getStyleClass().add("screen-root");

        pageContent = new VBox(20);
        pageContent.setPadding(new Insets(25, 28, 32, 28));
        pageContent.getStyleClass().addAll(
                "page-content",
                "learning-roadmap-page"
        );

        configureControls();
        buildPage();

        pageScrollPane = new ScrollPane(pageContent);
        pageScrollPane.setFitToWidth(true);
        pageScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        pageScrollPane.getStyleClass().add("scroll-pane");
        pageScrollPane.viewportBoundsProperty().addListener(
                (observable, previous, bounds) -> layoutMainSection(bounds)
        );
        root.setCenter(pageScrollPane);
        loadRoadmaps();
    }

    public Parent getView() {
        return root;
    }

    private void configureControls() {
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("body-muted");

        refreshButton.getStyleClass().add("secondary-button");
        refreshButton.setOnAction(event -> loadRoadmaps());

        viewFullRoadmapButton.getStyleClass().add("primary-button");
        viewFullRoadmapButton.setOnAction(event -> showFullRoadmap());

        exploreCareersButton.getStyleClass().add("primary-button");
        exploreCareersButton.setOnAction(event -> onExploreCareers.run());

        roadmapSelector.setPromptText("Select a roadmap");
        roadmapSelector.setMaxWidth(Double.MAX_VALUE);
        roadmapSelector.setMinWidth(0);
        roadmapSelector.getStyleClass().add("roadmap-selector");
        StringConverter<Roadmap> roadmapConverter = new StringConverter<>() {
            @Override
            public String toString(Roadmap roadmap) {
                if (roadmap == null) {
                    return "";
                }
                String career = displayOr(roadmap.careerPath(), "");
                String title = displayOr(
                        roadmap.roadmapTitle(),
                        "Learning roadmap"
                );
                return career.isBlank() ? title : career + " — " + title;
            }

            @Override
            public Roadmap fromString(String value) {
                return null;
            }
        };
        roadmapSelector.setConverter(roadmapConverter);
        roadmapSelector.setCellFactory(listView -> new ListCell<>() {
            @Override
            protected void updateItem(Roadmap roadmap, boolean empty) {
                super.updateItem(roadmap, empty);
                setText(empty || roadmap == null
                        ? null
                        : roadmapConverter.toString(roadmap));
            }
        });
        roadmapSelector.valueProperty().addListener(
                (observable, previous, selected) -> renderRoadmapPanel()
        );

        roadmapTitleLabel.setWrapText(true);
        roadmapTitleLabel.getStyleClass().add("page-title");
        careerPathLabel.setWrapText(true);
        careerPathLabel.getStyleClass().add("section-title");
        roadmapMetadataLabel.setWrapText(true);
        roadmapMetadataLabel.getStyleClass().add("body-muted");
        stepsHeading.getStyleClass().add("section-title");
        timeline.getStyleClass().add("learning-roadmap-timeline");
    }

    private void buildPage() {
        Label heading = new Label("Learning Roadmap");
        heading.getStyleClass().add("page-title");
        Label subtitle = new Label(
                "Your personalized roadmap to master skills"
        );
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("page-subtitle");
        VBox pageHeader = new VBox(5, heading, subtitle);

        Button aiPreviewButton = new Button("AI Roadmap Preview");
        aiPreviewButton.getStyleClass().add("secondary-button");
        aiPreviewButton.setOnAction(event ->
                AiFeatureDialogs.showRoadmapPreviewDialog(root, aiApi, roadmapSelector.getValue()));
        HBox statusRow = new HBox(12, statusLabel, aiPreviewButton, refreshButton);
        statusRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);

        mainSection = new GridPane();
        mainSection.setHgap(20);
        mainSection.setVgap(18);
        mainSection.setMaxWidth(Double.MAX_VALUE);
        illustrationCard = createIllustrationCard();
        illustrationCard.setMinWidth(0);
        roadmapPanel.setMinWidth(0);
        createRoadmapPanel();
        mainSection.add(illustrationCard, 0, 0);
        pageContent.getChildren().addAll(pageHeader, statusRow, mainSection);
        layoutMainSection(1200);
        renderRoadmapPanel();
    }

    private void layoutMainSection(Bounds bounds) {
        layoutMainSection(bounds.getWidth());
    }

    private void layoutMainSection(double width) {
        if (mainSection == null || illustrationCard == null || width <= 0) {
            return;
        }
        boolean compact = width < 960;
        mainSection.getChildren().clear();
        mainSection.getColumnConstraints().clear();
        if (compact) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100);
            column.setHgrow(Priority.ALWAYS);
            column.setFillWidth(true);
            mainSection.getColumnConstraints().add(column);
            mainSection.add(illustrationCard, 0, 0);
            mainSection.add(roadmapPanel, 0, 1);
        } else {
            ColumnConstraints illustrationColumn = new ColumnConstraints();
            illustrationColumn.setPercentWidth(38);
            illustrationColumn.setHgrow(Priority.ALWAYS);
            illustrationColumn.setFillWidth(true);
            ColumnConstraints roadmapColumn = new ColumnConstraints();
            roadmapColumn.setPercentWidth(62);
            roadmapColumn.setHgrow(Priority.ALWAYS);
            roadmapColumn.setFillWidth(true);
            mainSection.getColumnConstraints().addAll(
                    illustrationColumn,
                    roadmapColumn
            );
            mainSection.add(illustrationCard, 0, 0);
            mainSection.add(roadmapPanel, 1, 0);
        }
    }

    private VBox createIllustrationCard() {
        VBox card = new VBox(16);
        card.setPadding(new Insets(20));
        card.setMaxWidth(Double.MAX_VALUE);
        card.getStyleClass().addAll(
                "surface-card",
                "learning-roadmap-illustration-card"
        );

        StackPane artwork = new StackPane();
        artwork.setMinHeight(270);
        artwork.setPrefHeight(310);
        artwork.getStyleClass().add("learning-roadmap-artwork");

        Circle backdrop = new Circle(112);
        backdrop.getStyleClass().add("learning-artwork-backdrop");
        StackPane.setAlignment(backdrop, Pos.CENTER);

        Circle accent = new Circle(17);
        accent.getStyleClass().add("learning-artwork-accent");
        StackPane.setAlignment(accent, Pos.TOP_LEFT);
        StackPane.setMargin(accent, new Insets(35, 0, 0, 38));

        Circle head = new Circle(20);
        head.getStyleClass().add("learning-artwork-head");
        Rectangle body = new Rectangle(54, 82);
        body.getStyleClass().add("learning-artwork-body");
        VBox learner = new VBox(-5, head, body);
        learner.setAlignment(Pos.CENTER);
        StackPane.setAlignment(learner, Pos.BOTTOM_CENTER);
        StackPane.setMargin(learner, new Insets(0, 45, 28, 0));

        Rectangle screen = new Rectangle(148, 92);
        screen.getStyleClass().add("learning-artwork-screen");
        Label code = new Label("</>");
        code.getStyleClass().add("learning-artwork-code");
        StackPane laptopScreen = new StackPane(screen, code);
        Rectangle laptopBase = new Rectangle(176, 9);
        laptopBase.getStyleClass().add("learning-artwork-laptop-base");
        VBox laptop = new VBox(0, laptopScreen, laptopBase);
        laptop.setAlignment(Pos.CENTER);
        StackPane.setAlignment(laptop, Pos.BOTTOM_CENTER);
        StackPane.setMargin(laptop, new Insets(0, 0, 20, 38));

        StackPane codeBadge = new StackPane();
        Rectangle badgeBackground = new Rectangle(76, 62);
        badgeBackground.getStyleClass().add("learning-artwork-badge");
        Label badgeCode = new Label("{ }");
        badgeCode.getStyleClass().add("learning-artwork-badge-code");
        codeBadge.getChildren().addAll(badgeBackground, badgeCode);
        StackPane.setAlignment(codeBadge, Pos.TOP_RIGHT);
        StackPane.setMargin(codeBadge, new Insets(42, 42, 0, 0));

        artwork.getChildren().addAll(
                backdrop,
                accent,
                learner,
                laptop,
                codeBadge
        );

        Label caption = new Label("Build your skills step by step");
        caption.getStyleClass().add("card-title");
        caption.setWrapText(true);
        Label detail = new Label(
                "Follow your saved roadmap milestones and keep learning at your own pace."
        );
        detail.setWrapText(true);
        detail.getStyleClass().add("body-muted");
        card.getChildren().addAll(artwork, caption, detail);
        return card;
    }

    private VBox createRoadmapPanel() {
        roadmapPanel.setPadding(new Insets(22));
        roadmapPanel.setMaxWidth(Double.MAX_VALUE);
        roadmapPanel.getStyleClass().addAll(
                "surface-card",
                "learning-roadmap-panel"
        );

        selectorRow.getChildren().setAll(
                roadmapSelector,
                viewFullRoadmapButton
        );
        selectorRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(roadmapSelector, Priority.ALWAYS);
        return roadmapPanel;
    }

    private void loadRoadmaps() {
        Integer selectedId = roadmapSelector.getValue() == null
                ? null
                : roadmapSelector.getValue().roadmapId();
        long currentLoad = ++loadVersion;
        loading = true;
        loadError = false;
        statusLabel.setText("Loading your roadmaps...");
        statusLabel.setStyle("-fx-text-fill: #64748B;");
        refreshButton.setDisable(true);
        renderRoadmapPanel();

        apiService.getRoadmaps().whenComplete((loadedRoadmaps, error) ->
                Platform.runLater(() -> {
                    if (currentLoad != loadVersion) {
                        return;
                    }
                    loading = false;
                    refreshButton.setDisable(false);
                    if (error != null) {
                        roadmaps = List.of();
                        loadError = true;
                        statusLabel.setText(
                                "Could not load roadmaps. " +
                                        userMessage(error)
                        );
                        statusLabel.setStyle("-fx-text-fill: #B42318;");
                        roadmapSelector.getItems().clear();
                        roadmapSelector.setValue(null);
                        renderRoadmapPanel();
                        return;
                    }

                    roadmaps = loadedRoadmaps == null
                            ? List.of()
                            : loadedRoadmaps.stream()
                                    .filter(roadmap -> roadmap != null)
                                    .toList();
                    roadmapSelector.getItems().setAll(roadmaps);
                    Roadmap selected = LearningRoadmapSupport.selectRoadmap(
                            roadmaps,
                            selectedId
                    );
                    roadmapSelector.setValue(selected);
                    statusLabel.setText(roadmaps.isEmpty()
                            ? "No roadmaps are currently available for this account."
                            : "Roadmaps available: " + roadmaps.size());
                    statusLabel.setStyle("-fx-text-fill: #64748B;");
                    renderRoadmapPanel();
                })
        );
    }

    private void renderRoadmapPanel() {
        roadmapSelector.setDisable(loading || roadmaps.isEmpty());
        viewFullRoadmapButton.setDisable(
                loading || roadmapSelector.getValue() == null
        );
        roadmapPanel.getChildren().setAll(selectorRow);

        if (loading) {
            Label loadingLabel = new Label("Loading roadmap steps...");
            loadingLabel.getStyleClass().add("body-muted");
            roadmapPanel.getChildren().add(loadingLabel);
            return;
        }
        if (loadError) {
            Label errorLabel = new Label(
                    "Your roadmap data could not be displayed. Use Refresh to try again."
            );
            errorLabel.setWrapText(true);
            errorLabel.getStyleClass().add("roadmap-empty-message");
            roadmapPanel.getChildren().add(errorLabel);
            return;
        }
        if (roadmaps.isEmpty()) {
            showEmptyRoadmapState();
            return;
        }

        Roadmap roadmap = roadmapSelector.getValue();
        if (roadmap == null) {
            Label unavailable = new Label("Select a roadmap to view its steps.");
            unavailable.getStyleClass().add("body-muted");
            roadmapPanel.getChildren().add(unavailable);
            return;
        }

        roadmapTitleLabel.setText(displayOr(
                roadmap.roadmapTitle(),
                "Learning roadmap"
        ));
        careerPathLabel.setText(displayOr(
                roadmap.careerPath(),
                "Career path not specified"
        ));
        roadmapMetadataLabel.setText(
                "Status: " + LearningRoadmapSupport.displayStatus(roadmap.status()) +
                        "   ·   Start: " + displayOr(roadmap.startDate(), "Not set") +
                        "   ·   Target: " + displayOr(roadmap.targetDate(), "Not set")
        );
        List<Roadmap.Item> items =
                LearningRoadmapSupport.orderedItems(roadmap);
        timeline.getChildren().setAll(
                createTimelineSteps(items, SUMMARY_STEP_LIMIT)
        );
        Label summaryNote = new Label(
                items.size() > SUMMARY_STEP_LIMIT
                        ? "Showing the first " + SUMMARY_STEP_LIMIT + " of "
                                + items.size() + " steps."
                        : items.isEmpty()
                                ? "No learning steps are available for this roadmap yet."
                                : "All " + items.size() + " steps are shown."
        );
        summaryNote.setWrapText(true);
        summaryNote.getStyleClass().add("body-muted");

        roadmapPanel.getChildren().addAll(
                roadmapTitleLabel,
                careerPathLabel,
                roadmapMetadataLabel,
                createProgressSummary(roadmap),
                stepsHeading
        );
        if (items.isEmpty()) {
            Label emptySteps = new Label(
                    "This roadmap does not contain any steps yet."
            );
            emptySteps.getStyleClass().add("roadmap-empty-message");
            roadmapPanel.getChildren().add(emptySteps);
        } else {
            roadmapPanel.getChildren().addAll(timeline, summaryNote);
        }
    }

    private VBox createProgressSummary(Roadmap roadmap) {
        LearningRoadmapSupport.Progress progress =
                LearningRoadmapSupport.calculateProgress(roadmap);
        Label percentage = new Label(progress.percentage() + "% complete");
        percentage.getStyleClass().add("roadmap-progress-value");
        Label countsLabel = new Label(
                progress.completed() + " completed · "
                        + progress.remaining() + " remaining · "
                        + progress.total() + " total"
        );
        countsLabel.setWrapText(true);
        countsLabel.getStyleClass().add("body-muted");
        ProgressBar bar = new ProgressBar(progress.percentage() / 100.0);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.getStyleClass().addAll(
                "progress-bar",
                "learning-roadmap-progress"
        );
        VBox card = new VBox(9);
        card.getStyleClass().add("roadmap-progress-summary");
        HBox counts = new HBox(12, percentage, countsLabel);
        counts.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(countsLabel, Priority.ALWAYS);
        card.getChildren().addAll(counts, bar);
        return card;
    }

    private List<Parent> createTimelineSteps(
            List<Roadmap.Item> items,
            int limit) {
        int displayedCount = Math.min(items.size(), limit);
        java.util.ArrayList<Parent> rows = new java.util.ArrayList<>();
        for (int index = 0; index < displayedCount; index++) {
            rows.add(createTimelineStep(
                    items.get(index),
                    index,
                    index < displayedCount - 1
            ));
        }
        return rows;
    }

    private HBox createTimelineStep(
            Roadmap.Item item,
            int index,
            boolean hasNext) {
        int number = item.sequenceOrder() > 0
                ? item.sequenceOrder()
                : index + 1;
        Circle circle = new Circle(13);
        circle.getStyleClass().addAll(
                "roadmap-timeline-circle",
                LearningRoadmapSupport.statusStyleClass(item.status())
        );
        Label numberLabel = new Label(Integer.toString(number));
        numberLabel.getStyleClass().addAll(
                "roadmap-timeline-number",
                LearningRoadmapSupport.statusStyleClass(item.status())
        );
        StackPane marker = new StackPane(circle, numberLabel);
        marker.setMinSize(28, 28);
        marker.setPrefSize(28, 28);

        VBox markerColumn = new VBox(0, marker);
        markerColumn.setAlignment(Pos.TOP_CENTER);
        markerColumn.setMaxHeight(Double.MAX_VALUE);
        if (hasNext) {
            Region line = new Region();
            line.setMinWidth(2);
            line.setPrefWidth(2);
            line.setMaxWidth(2);
            line.setMinHeight(28);
            line.getStyleClass().add("roadmap-timeline-line");
            VBox.setVgrow(line, Priority.ALWAYS);
            markerColumn.getChildren().add(line);
        }

        VBox details = new VBox(5);
        details.getStyleClass().add("roadmap-timeline-details");
        Label title = new Label(displayOr(item.itemTitle(), "Learning step"));
        title.setWrapText(true);
        title.getStyleClass().add("roadmap-row-title");
        Label description = new Label(displayOr(
                item.itemDescription(),
                "No description is available."
        ));
        description.setWrapText(true);
        description.getStyleClass().add("body-muted");
        details.getChildren().addAll(title, description);
        if (item.skill() != null) {
            String skill = "Skill: " + displayOr(
                    item.skill().skillName(),
                    "Not specified"
            );
            if (hasText(item.skill().skillCategory())) {
                skill += " · " + item.skill().skillCategory();
            }
            Label skillLabel = new Label(skill);
            skillLabel.setWrapText(true);
            skillLabel.getStyleClass().add("roadmap-step-skill");
            details.getChildren().add(skillLabel);
        }

        Label status = new Label(
                LearningRoadmapSupport.displayStatus(item.status())
        );
        status.setWrapText(true);
        status.setMaxWidth(110);
        status.getStyleClass().addAll(
                "roadmap-step-status",
                LearningRoadmapSupport.statusStyleClass(item.status())
        );
        HBox row = new HBox(12, markerColumn, details, status);
        row.setAlignment(Pos.TOP_LEFT);
        row.getStyleClass().add("roadmap-timeline-row");
        HBox.setHgrow(details, Priority.ALWAYS);
        return row;
    }

    private void showEmptyRoadmapState() {
        Label title = new Label("No learning roadmap yet");
        title.getStyleClass().add("card-title");
        Label message = new Label(
                "Explore a career path to generate a personalized roadmap. "
                        + "Your saved roadmap will appear here."
        );
        message.setWrapText(true);
        message.getStyleClass().add("roadmap-empty-message");
        roadmapPanel.getChildren().addAll(
                title,
                message,
                exploreCareersButton
        );
    }

    private void showFullRoadmap() {
        Roadmap roadmap = roadmapSelector.getValue();
        if (roadmap == null) {
            return;
        }
        List<Roadmap.Item> items =
                LearningRoadmapSupport.orderedItems(roadmap);
        VBox fullContent = new VBox(18);
        fullContent.setPadding(new Insets(25, 28, 32, 28));
        fullContent.getStyleClass().addAll(
                "page-content",
                "learning-roadmap-full"
        );

        Button backButton = new Button("← Back to Learning Roadmap");
        backButton.getStyleClass().add("secondary-button");
        backButton.setOnAction(event -> root.setCenter(pageScrollPane));

        Label title = new Label(displayOr(
                roadmap.roadmapTitle(),
                "Learning roadmap"
        ));
        title.setWrapText(true);
        title.getStyleClass().add("page-title");
        Label career = new Label(displayOr(
                roadmap.careerPath(),
                "Career path not specified"
        ));
        career.setWrapText(true);
        career.getStyleClass().add("page-subtitle");
        Label description = new Label(displayOr(
                roadmap.description(),
                "No roadmap description is available."
        ));
        description.setWrapText(true);
        description.getStyleClass().add("body-muted");

        fullContent.getChildren().addAll(
                backButton,
                title,
                career,
                description,
                createProgressSummary(roadmap),
                new Label("All roadmap steps")
        );
        if (items.isEmpty()) {
            Label empty = new Label(
                    "This roadmap does not contain any steps yet."
            );
            empty.getStyleClass().add("roadmap-empty-message");
            fullContent.getChildren().add(empty);
        } else {
            fullContent.getChildren().addAll(
                    createTimelineSteps(items, Integer.MAX_VALUE)
            );
        }

        ScrollPane fullScrollPane = new ScrollPane(fullContent);
        fullScrollPane.setFitToWidth(true);
        fullScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        fullScrollPane.getStyleClass().add("scroll-pane");
        root.setCenter(fullScrollPane);
    }

    private String userMessage(Throwable error) {
        Throwable cause = error;
        while ((cause instanceof CompletionException
                || cause instanceof ExecutionException)
                && cause.getCause() != null
                && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        if (cause.getMessage() == null || cause.getMessage().isBlank()) {
            return "Check the backend connection and try again.";
        }
        return cause.getMessage();
    }

    private String displayOr(String value, String fallback) {
        return hasText(value) ? value : fallback;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
