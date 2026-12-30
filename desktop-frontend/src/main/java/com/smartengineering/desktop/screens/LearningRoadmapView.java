package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.model.Roadmap;
import com.smartengineering.desktop.model.SkillNavigationContext;
import com.smartengineering.desktop.service.AiApiService;
import com.smartengineering.desktop.service.AuthenticationApiService;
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
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.util.StringConverter;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class LearningRoadmapView {

    private static final int SUMMARY_STEP_LIMIT = 3;

    private final RoadmapApiService apiService;
    private final AiApiService aiApi;
    private final Runnable onExploreCareers;
    private final Runnable onSessionExpired;
    private final Consumer<SkillNavigationContext> onStartLearning;
    private final AuthSession session;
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
    private final HBox roadmapMetadataBadges = new HBox(8);
    private final Label stepsHeading = new Label("Roadmap steps");
    private final Label roadmapCountPill = new Label("Roadmaps available: 0");
    private final StackPane browseStack = new StackPane();

    private List<Roadmap> roadmaps = List.of();
    private GridPane mainSection;
    private VBox illustrationCard;
    private boolean loading;
    private boolean loadError;
    private long loadVersion;

    public LearningRoadmapView(
            AuthSession session,
            Runnable onExploreCareers) {
        this(session, onExploreCareers, context -> { });
    }

    public LearningRoadmapView(
            AuthSession session,
            Runnable onExploreCareers,
            Consumer<SkillNavigationContext> onStartLearning) {
        this(session, onExploreCareers, onStartLearning, () -> { });
    }

    public LearningRoadmapView(
            AuthSession session,
            Runnable onExploreCareers,
            Consumer<SkillNavigationContext> onStartLearning,
            Runnable onSessionExpired) {
        this.session = Objects.requireNonNull(session, "session");
        apiService = new RoadmapApiService(session);
        aiApi = new AiApiService(session);
        this.onExploreCareers = Objects.requireNonNull(
                onExploreCareers,
                "onExploreCareers"
        );
        this.onStartLearning = Objects.requireNonNull(
                onStartLearning,
                "onStartLearning"
        );
        this.onSessionExpired = Objects.requireNonNull(
                onSessionExpired,
                "onSessionExpired"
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
        pageScrollPane.setVvalue(0);
        pageScrollPane.viewportBoundsProperty().addListener(
                (observable, previous, bounds) -> layoutMainSection(bounds)
        );
        Region waveTop = new Region();
        waveTop.getStyleClass().add("roadmap-wave-top");
        Region waveBottom = new Region();
        waveBottom.getStyleClass().add("roadmap-wave-bottom");
        StackPane.setAlignment(waveTop, Pos.TOP_RIGHT);
        StackPane.setAlignment(waveBottom, Pos.BOTTOM_LEFT);
        browseStack.getChildren().addAll(waveTop, waveBottom, pageScrollPane);
        root.setCenter(browseStack);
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
        roadmapMetadataBadges.setAlignment(Pos.CENTER_LEFT);
        stepsHeading.getStyleClass().add("section-title");
        roadmapCountPill.getStyleClass().add("roadmap-count-pill");
        timeline.getStyleClass().add("learning-roadmap-timeline");
    }

    private void buildPage() {
        Label headingIcon = new Label("⌖");
        headingIcon.getStyleClass().add("roadmap-heading-icon");
        Label heading = new Label("Learning Roadmap");
        heading.getStyleClass().add("roadmap-page-title");
        Label subtitle = new Label(
                "Your personalized roadmap to master skills"
        );
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("page-subtitle");
        VBox headingCopy = new VBox(5, heading, subtitle);
        HBox titleBlock = new HBox(12, headingIcon, headingCopy);
        titleBlock.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(titleBlock, Priority.ALWAYS);
        HBox assistantCard = createAssistantGreetingCard();
        HBox pageHeader = new HBox(18, titleBlock, assistantCard);
        pageHeader.setAlignment(Pos.CENTER_LEFT);
        pageHeader.getStyleClass().add("roadmap-page-header");

        Button aiPreviewButton = new Button("AI Roadmap Preview");
        aiPreviewButton.getStyleClass().add("secondary-button");
        aiPreviewButton.setOnAction(event ->
                AiFeatureDialogs.showRoadmapPreviewDialog(
                        root,
                        aiApi,
                        roadmapSelector.getValue(),
                        session.name(),
                        session.email()
                ));
        roadmapCountPill.setText("Roadmaps available: 0");
        aiPreviewButton.getStyleClass().add("roadmap-ai-preview");
        refreshButton.getStyleClass().add("roadmap-refresh");
        HBox statusRow = new HBox(12, roadmapCountPill,
                statusLabel, aiPreviewButton, refreshButton);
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
        VBox mainContainer = new VBox(16, pageHeader, statusRow, mainSection);
        mainContainer.getStyleClass().add("roadmap-main-container");
        pageContent.getChildren().add(mainContainer);
        layoutMainSection(1200);
        renderRoadmapPanel();
    }

    private HBox createAssistantGreetingCard() {
        Label bot = new Label("AI");
        bot.getStyleClass().add("roadmap-assistant-bot");
        Label greeting = new Label(
                "Hello " + displayOr(session.name(), "Student") + "! "
        );
        greeting.getStyleClass().add("roadmap-assistant-greeting");
        Label prompt = new Label("Need help with your roadmap?");
        prompt.getStyleClass().add("roadmap-assistant-prompt");
        Button ask = new Button("Ask AI →");
        ask.getStyleClass().add("roadmap-assistant-button");
        ask.setOnAction(event ->
                AiFeatureDialogs.showAssistantDialog(
                        root,
                        aiApi,
                        null,
                        session.name()
                ));
        VBox copy = new VBox(2, greeting, prompt, ask);
        HBox card = new HBox(10, bot, copy);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("roadmap-assistant-card");
        card.setOnMouseClicked(event -> {
            if (event.getTarget() != ask) {
                AiFeatureDialogs.showAssistantDialog(
                        root,
                        aiApi,
                        null,
                        session.name()
                );
            }
        });
        return card;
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

        Polygon capTop = new Polygon(
                0, 0, 84, 0, 42, 30
        );
        capTop.getStyleClass().add("learning-artwork-cap");
        Rectangle capBase = new Rectangle(68, 20);
        capBase.getStyleClass().add("learning-artwork-cap-base");
        VBox cap = new VBox(-3, capTop, capBase);
        cap.setAlignment(Pos.CENTER);
        StackPane.setAlignment(cap, Pos.TOP_CENTER);
        StackPane.setMargin(cap, new Insets(32, 0, 0, 0));

        Path windingPath = new Path(
                new MoveTo(15, 240),
                new LineTo(82, 205),
                new LineTo(142, 215),
                new LineTo(205, 170),
                new LineTo(255, 178),
                new LineTo(315, 125)
        );
        windingPath.getStyleClass().add("learning-artwork-path");
        StackPane.setAlignment(windingPath, Pos.BOTTOM_CENTER);

        artwork.getChildren().addAll(
                backdrop,
                accent,
                windingPath,
                learner,
                laptop,
                codeBadge,
                cap
        );

        Label caption = new Label("Build your skills step by step");
        caption.getStyleClass().add("card-title");
        caption.setWrapText(true);
        Label detail = new Label(
                "Follow your ideal roadmap, understand and master each milestone, "
                        + "and keep learning at your own pace."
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
        statusLabel.setVisible(true);
        statusLabel.setManaged(true);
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
                        if (AuthenticationApiService.isInvalidSessionError(error)) {
                            onSessionExpired.run();
                            return;
                        }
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
                    roadmapCountPill.setText(
                            "Roadmaps available: " + roadmaps.size()
                    );
                    statusLabel.setVisible(false);
                    statusLabel.setManaged(false);
                    statusLabel.setText(roadmaps.isEmpty()
                            ? "No roadmaps are currently available for this account."
                        : "Roadmaps loaded.");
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
        roadmapMetadataBadges.getChildren().setAll(
                createMetadataBadge(
                        "●",
                        "Status: " + LearningRoadmapSupport.displayStatus(
                                roadmap.status()
                        ),
                        "roadmap-badge-status"
                ),
                createMetadataBadge(
                        "▦",
                        "Start: " + displayOr(roadmap.startDate(), "Not set"),
                        "roadmap-badge-date"
                ),
                createMetadataBadge(
                        "◎",
                        "Target: " + displayOr(roadmap.targetDate(), "Not set"),
                        "roadmap-badge-date"
                )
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
                roadmapMetadataBadges,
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

    private GridPane createProgressSummary(Roadmap roadmap) {
        LearningRoadmapSupport.Progress progress =
                LearningRoadmapSupport.calculateProgress(roadmap);
        GridPane card = new GridPane();
        card.setHgap(12);
        card.setMaxWidth(Double.MAX_VALUE);
        card.getStyleClass().add("roadmap-progress-summary");
        for (int column = 0; column < 4; column++) {
            ColumnConstraints constraint = new ColumnConstraints();
            constraint.setPercentWidth(25);
            constraint.setHgrow(Priority.ALWAYS);
            constraint.setFillWidth(true);
            card.getColumnConstraints().add(constraint);
        }
        Circle circularTrack = new Circle(37);
        circularTrack.getStyleClass().add("roadmap-progress-track");
        Arc circularProgress = new Arc(
                37,
                37,
                37,
                37,
                90,
                -360 * progress.percentage() / 100.0
        );
        circularProgress.setType(ArcType.OPEN);
        circularProgress.setFill(javafx.scene.paint.Color.TRANSPARENT);
        circularProgress.getStyleClass().add("roadmap-progress-arc");
        Label percentage = new Label(progress.percentage() + "%");
        percentage.getStyleClass().add("roadmap-progress-percent");
        StackPane progressCircle = new StackPane(
                circularTrack,
                circularProgress,
                percentage
        );
        progressCircle.getStyleClass().add("roadmap-progress-circle-wrap");
        VBox progressText = new VBox(2,
                new Label("Progress"),
                new Label("Percentage complete")
        );
        progressText.getStyleClass().add("roadmap-progress-text");
        HBox progressSection = new HBox(10, progressCircle, progressText);
        progressSection.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(progressSection, Priority.ALWAYS);
        card.add(progressSection, 0, 0);
        card.add(createProgressStat("✓", "Completed", progress.completed(),
                "roadmap-stat-completed"), 1, 0);
        card.add(createProgressStat("◷", "Remaining", progress.remaining(),
                "roadmap-stat-remaining"), 2, 0);
        card.add(createProgressStat("♕", "Total", progress.total(),
                "roadmap-stat-total"), 3, 0);
        return card;
    }

    private HBox createMetadataBadge(
            String icon,
            String text,
            String styleClass) {
        Label iconLabel = new Label(icon);
        iconLabel.getStyleClass().add("roadmap-badge-icon");
        Label textLabel = new Label(text);
        textLabel.getStyleClass().add("roadmap-badge-text");
        HBox badge = new HBox(5, iconLabel, textLabel);
        badge.setAlignment(Pos.CENTER_LEFT);
        badge.getStyleClass().addAll("roadmap-info-badge", styleClass);
        return badge;
    }

    private VBox createProgressStat(
            String icon,
            String label,
            int value,
            String styleClass) {
        Label iconLabel = new Label(icon);
        iconLabel.getStyleClass().addAll("roadmap-stat-icon", styleClass);
        Label valueLabel = new Label(String.valueOf(value));
        valueLabel.getStyleClass().add("roadmap-stat-value");
        Label labelLabel = new Label(label);
        labelLabel.getStyleClass().add("roadmap-stat-label");
        VBox text = new VBox(2, valueLabel, labelLabel);
        VBox card = new VBox(6, iconLabel, text);
        card.setAlignment(Pos.CENTER);
        card.getStyleClass().add("roadmap-stat-section");
        HBox.setHgrow(card, Priority.ALWAYS);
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

    private GridPane createTimelineStep(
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
        status.setWrapText(false);
        status.setMinWidth(92);
        status.setPrefWidth(92);
        status.setMaxWidth(92);
        status.getStyleClass().addAll(
                "roadmap-step-status",
                LearningRoadmapSupport.statusStyleClass(item.status())
        );
        Button startLearning = new Button("Start Learning →");
        startLearning.setWrapText(false);
        startLearning.getStyleClass().add("roadmap-start-learning");
        SkillNavigationContext context =
                LearningRoadmapSupport.createSkillContext(item);
        startLearning.setOnAction(event -> onStartLearning.accept(context));

        GridPane row = new GridPane();
        row.setHgap(12);
        row.setVgap(6);
        row.getStyleClass().add("roadmap-timeline-row");
        ColumnConstraints markerColumnConstraint = new ColumnConstraints();
        markerColumnConstraint.setMinWidth(32);
        markerColumnConstraint.setPrefWidth(32);
        markerColumnConstraint.setMaxWidth(32);
        ColumnConstraints detailsColumnConstraint = new ColumnConstraints();
        detailsColumnConstraint.setMinWidth(260);
        detailsColumnConstraint.setHgrow(Priority.ALWAYS);
        ColumnConstraints statusColumnConstraint = new ColumnConstraints();
        statusColumnConstraint.setMinWidth(92);
        statusColumnConstraint.setPrefWidth(92);
        statusColumnConstraint.setMaxWidth(92);
        ColumnConstraints buttonColumnConstraint = new ColumnConstraints();
        buttonColumnConstraint.setMinWidth(126);
        buttonColumnConstraint.setPrefWidth(126);
        buttonColumnConstraint.setMaxWidth(126);
        row.getColumnConstraints().addAll(
                markerColumnConstraint,
                detailsColumnConstraint,
                statusColumnConstraint,
                buttonColumnConstraint
        );
        RowConstraints rowConstraint = new RowConstraints();
        rowConstraint.setVgrow(Priority.ALWAYS);
        row.getRowConstraints().add(rowConstraint);
        row.add(markerColumn, 0, 0);
        row.add(details, 1, 0);
        row.add(status, 2, 0);
        row.add(startLearning, 3, 0);
        GridPane.setValignment(markerColumn, javafx.geometry.VPos.TOP);
        GridPane.setValignment(details, javafx.geometry.VPos.TOP);
        GridPane.setValignment(status, javafx.geometry.VPos.TOP);
        GridPane.setValignment(startLearning, javafx.geometry.VPos.TOP);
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
        backButton.setOnAction(event -> root.setCenter(browseStack));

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
