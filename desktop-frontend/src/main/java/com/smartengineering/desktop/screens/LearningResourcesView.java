package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.model.LearningResource;
import com.smartengineering.desktop.model.SkillNavigationContext;
import com.smartengineering.desktop.screens.LearningResourcesSupport.Category;
import com.smartengineering.desktop.screens.LearningResourcesSupport.SortOrder;
import com.smartengineering.desktop.service.AiApiService;
import com.smartengineering.desktop.service.AuthenticationApiService;
import com.smartengineering.desktop.service.LearningResourceApiService;
import com.smartengineering.desktop.service.StudentProfileApiService;
import com.smartengineering.desktop.service.StudentProfileApiService.SubjectOption;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.Rectangle;

public class LearningResourcesView {

    private static final Logger LOGGER =
            Logger.getLogger(LearningResourcesView.class.getName());
    private static final int FEATURED_RESOURCE_LIMIT = 3;

    private final LearningResourceApiService apiService;
    private final AiApiService aiApi;
    private final StudentProfileApiService studentProfileApi;
    private final Runnable onProgressChanged;
    private final Runnable onSessionExpired;
    private SkillNavigationContext selectedSkillContext;
    private List<LearningResource> selectedSkillResources = List.of();
    private final Label selectedSkillBanner = new Label();
    private final Label selectedSkillMessage = new Label();
    private HBox selectedSkillBannerContainer;
    private final BorderPane root;
    private final VBox browseView;
    private final VBox resourceRows;
    private final Label statusLabel;
    private final Label emptyStateLabel;
    private final Button refreshButton;
    private Button viewAllButton;
    private ScrollPane pageScrollPane;
    private final TextField searchField;
    private final Button clearSearchButton;
    private final ComboBox<SortOrder> sortOrderSelector;
    private final FlowPane categoryFilters;
    private final Map<Category, Button> categoryButtons =
            new EnumMap<>(Category.class);
    private final Set<Integer> bookmarkUpdates = new HashSet<>();

    private List<LearningResource> resources = List.of();
    private LearningResource selectedResource;
    private Button bookmarkButton;
    private Button saveCompletionButton;
    private Button openResourceButton;
    private ComboBox<CompletionStatus> completionStatusFilter;
    private Label lastAccessedLabel;
    private Label detailsStatusLabel;
    private Category selectedCategory = Category.ALL_RESOURCES;
    private boolean loadingResources;
    private boolean resourceLoadError;
    private boolean showAllResources;

    public LearningResourcesView(AuthSession session) {
        this(session, () -> {
        });
    }

    public LearningResourcesView(AuthSession session, Runnable onProgressChanged) {
        this(session, onProgressChanged, null);
    }

    public LearningResourcesView(
            AuthSession session,
            Runnable onProgressChanged,
            SkillNavigationContext selectedSkillContext) {
        this(session, onProgressChanged, selectedSkillContext, () -> { });
    }

    public LearningResourcesView(
            AuthSession session,
            Runnable onProgressChanged,
            SkillNavigationContext selectedSkillContext,
            Runnable onSessionExpired) {
        apiService = new LearningResourceApiService(session);
        aiApi = new AiApiService(session);
        studentProfileApi = new StudentProfileApiService(session);
        this.onProgressChanged = java.util.Objects.requireNonNull(
                onProgressChanged,
                "onProgressChanged"
        );
        this.onSessionExpired = java.util.Objects.requireNonNull(
                onSessionExpired,
                "onSessionExpired"
        );
        this.selectedSkillContext = selectedSkillContext;
        root = new BorderPane();
        root.getStyleClass().add("screen-root");

        browseView = new VBox(16);
        browseView.setPadding(new Insets(22, 24, 26, 24));
        browseView.setMaxWidth(Double.MAX_VALUE);
        browseView.getStyleClass().addAll(
                "learning-resources-page",
                "learning-resources-shell"
        );

        resourceRows = new VBox(10);
        resourceRows.getStyleClass().add("learning-resource-list");

        statusLabel = new Label("Loading learning resources...");
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("body-muted");
        emptyStateLabel = new Label();
        emptyStateLabel.setWrapText(true);
        emptyStateLabel.getStyleClass().add("resource-empty-state");
        searchField = new TextField();
        searchField.setPromptText("Search for resources...");
        searchField.getStyleClass().add("resource-search-field");
        searchField.textProperty().addListener(
                (observable, previous, current) -> {
                    if (!loadingResources && !resourceLoadError) {
                        renderResources();
                    }
                }
        );
        clearSearchButton = new Button("✕");
        clearSearchButton.getStyleClass().add("resource-search-clear");
        clearSearchButton.setOnAction(event -> searchField.clear());
        sortOrderSelector = new ComboBox<>();
        sortOrderSelector.getItems().setAll(SortOrder.values());
        sortOrderSelector.setValue(SortOrder.DEFAULT);
        sortOrderSelector.getStyleClass().add("resource-sort-selector");
        sortOrderSelector.setOnAction(event -> renderResources());
        categoryFilters = new FlowPane();
        categoryFilters.getStyleClass().add("resource-category-filters");

        refreshButton = new Button("Refresh");
        refreshButton.getStyleClass().add("resource-refresh-button");
        refreshButton.setOnAction(event -> loadResources());

        buildBrowseView();
        buildPageSurface();
        loadResources();
    }

    private void buildPageSurface() {
        pageScrollPane = new ScrollPane(browseView);
        pageScrollPane.setFitToWidth(true);
        pageScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        pageScrollPane.setPadding(new Insets(14, 16, 14, 16));
        pageScrollPane.getStyleClass().add("resource-page-scroll");
        Region waveTop = new Region();
        waveTop.setMinSize(400, 150);
        waveTop.setPrefSize(400, 150);
        waveTop.setMaxSize(400, 150);
        waveTop.getStyleClass().add("resource-page-wave-top");
        Region waveBottom = new Region();
        waveBottom.setMinSize(400, 150);
        waveBottom.setPrefSize(400, 150);
        waveBottom.setMaxSize(400, 150);
        waveBottom.getStyleClass().add("resource-page-wave-bottom");
        StackPane.setAlignment(waveTop, Pos.TOP_RIGHT);
        StackPane.setAlignment(waveBottom, Pos.BOTTOM_LEFT);

        StackPane canvas = new StackPane(
                waveTop,
                waveBottom,
                pageScrollPane
        );
        canvas.getStyleClass().add("learning-resources-canvas");
        root.setCenter(canvas);
    }

    private HBox createSelectedSkillBanner() {
        selectedSkillBanner.getStyleClass().add("selected-skill-name");
        selectedSkillMessage.getStyleClass().add("selected-skill-message");
        selectedSkillMessage.setWrapText(true);
        VBox copy = new VBox(3, selectedSkillBanner, selectedSkillMessage);
        HBox banner = new HBox(10, new Label("⌖"), copy);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().add("selected-skill-banner");
        banner.setVisible(false);
        banner.setManaged(false);
        selectedSkillBannerContainer = banner;
        return banner;
    }

    public Parent getView() {
        return root;
    }

    private void buildBrowseView() {
        Label heading = new Label("Learning Resources");
        heading.getStyleClass().add("page-title");
        Label description = new Label(
                "Access curated resources to enhance your learning."
        );
        description.setWrapText(true);
        description.getStyleClass().add("page-subtitle");
        VBox pageTitle = new VBox(5, heading, description);
        Label pageIcon = new Label("✧");
        pageIcon.getStyleClass().add("resource-page-icon");
        HBox titleRow = new HBox(12, pageIcon, pageTitle);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        Button aiResourcesButton = new Button("AI Resource Suggestions");
        aiResourcesButton.getStyleClass().add("secondary-button");
        aiResourcesButton.setOnAction(event ->
                showResourceSuggestions(aiResourcesButton));
        HBox pageHeader = new HBox(12, titleRow, aiResourcesButton, refreshButton);
        pageHeader.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(titleRow, Priority.ALWAYS);

        HBox banner = buildLearningBanner();
        buildCategoryFilters();
        HBox searchControls = new HBox(8, searchField, clearSearchButton);
        searchControls.setAlignment(Pos.CENTER_LEFT);
        searchControls.getStyleClass().add("resource-search-controls");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        HBox searchRow = new HBox(12, searchControls, sortOrderSelector);
        searchRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(searchControls, Priority.ALWAYS);

        Label recommendedHeading = new Label("Recommended for You");
        recommendedHeading.getStyleClass().add("resource-section-title");
        viewAllButton = new Button("View All  →");
        viewAllButton.getStyleClass().add("resource-view-all-button");
        viewAllButton.setVisible(false);
        viewAllButton.setManaged(false);
        viewAllButton.setOnAction(event -> {
            showAllResources = !showAllResources;
            renderResources();
        });
        HBox recommendationHeader = new HBox(12, recommendedHeading, viewAllButton);
        recommendationHeader.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(recommendedHeading, Priority.ALWAYS);

        HBox statusRow = new HBox(statusLabel);
        statusRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);

        StackPane results = new StackPane(resourceRows, emptyStateLabel);
        results.setMaxWidth(Double.MAX_VALUE);
        VBox.setVgrow(results, Priority.ALWAYS);

        browseView.getChildren().addAll(
                pageHeader,
                createSelectedSkillBanner(),
                banner,
                categoryFilters,
                searchRow,
                recommendationHeader,
                statusRow,
                results
        );
    }

    private void showResourceSuggestions(Button button) {
        button.setDisable(true);
        studentProfileApi.getProfile()
                .thenCompose(profile -> profile == null
                        || profile.branchId() <= 0
                        || profile.semesterId() <= 0
                        ? CompletableFuture.<List<SubjectOption>>completedFuture(List.of())
                        : studentProfileApi.getSubjects(
                                profile.branchId(),
                                profile.semesterId()
                        ))
                .whenComplete((subjects, error) -> Platform.runLater(() -> {
                    button.setDisable(false);
                    List<SubjectOption> availableSubjects = subjects == null
                            ? List.of()
                            : subjects;
                    String subjectMessage = error == null
                            ? availableSubjects.isEmpty()
                                    ? "No subjects are configured for your profile. "
                                            + "You can still search by topic."
                                    : ""
                            : "Could not load your subjects: "
                                    + AiApiService.userMessage(error)
                                    + " You can still search by topic.";
                    AiFeatureDialogs.showResourceSuggestionsDialog(
                            root,
                            aiApi,
                            searchField.getText(),
                            availableSubjects,
                            subjectMessage,
                            this::saveSuggestedResourcesForLater
                    );
                }));
    }

    private HBox buildLearningBanner() {
        StackPane illustration = createBooksIllustration();

        Label heading = new Label("Learn Today, Grow Tomorrow");
        heading.getStyleClass().add("resource-banner-title");
        Label subtitle = new Label(
                "Explore notes, videos, and study materials tailored for your career."
        );
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("resource-banner-subtitle");
        VBox message = new VBox(8, heading, subtitle);
        message.setMinWidth(180);
        message.setPrefWidth(440);
        message.getStyleClass().add("resource-banner-message");
        HBox.setHgrow(message, Priority.ALWAYS);

        Button recommendedButton = new Button(
                "✨  View Recommended Resources  →"
        );
        recommendedButton.getStyleClass().add("resource-recommended-button");
        recommendedButton.setOnAction(event -> showRecommendedResources());

        HBox banner = new HBox(18, illustration, message, recommendedButton);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.setMaxWidth(Double.MAX_VALUE);
        banner.getStyleClass().add("resource-learning-banner");
        return banner;
    }

    private StackPane createBooksIllustration() {
        StackPane illustration = new StackPane();
        illustration.getStyleClass().add("resource-banner-illustration");
        VBox books = new VBox(
                -4,
                createBook(64, 15, "#7656D8"),
                createBook(57, 14, "#41A7BA"),
                createBook(51, 13, "#F2A64A")
        );
        books.setAlignment(Pos.CENTER_LEFT);
        StackPane.setAlignment(books, Pos.BOTTOM_LEFT);
        StackPane.setMargin(books, new Insets(0, 0, 9, 12));

        Polygon capTop = new Polygon(
                0.0, 10.0, 25.0, 0.0, 50.0, 10.0, 25.0, 20.0
        );
        capTop.setFill(Color.web("#6246D5"));
        Polygon capBase = new Polygon(
                8.0, 13.0, 25.0, 20.0, 42.0, 13.0, 42.0, 19.0, 25.0,
                26.0, 8.0, 19.0
        );
        capBase.setFill(Color.web("#8B63EA"));
        Line tassel = new Line(44, 11, 44, 25);
        tassel.setStroke(Color.web("#F0A83E"));
        tassel.setStrokeWidth(2);
        Circle tasselEnd = new Circle(2.5, Color.web("#F0A83E"));
        tasselEnd.setTranslateX(44);
        tasselEnd.setTranslateY(26);
        Pane cap = new Pane(capTop, capBase, tassel, tasselEnd);
        cap.setMinSize(52, 31);
        cap.setPrefSize(52, 31);
        cap.setMaxSize(52, 31);
        StackPane.setAlignment(cap, Pos.TOP_RIGHT);
        StackPane.setMargin(cap, new Insets(8, 10, 0, 0));

        Circle sparkle = new Circle(3, Color.web("#F3B857"));
        StackPane.setAlignment(sparkle, Pos.TOP_LEFT);
        StackPane.setMargin(sparkle, new Insets(18, 0, 0, 18));
        illustration.getChildren().addAll(books, cap, sparkle);
        illustration.setAccessibleText(
                "Colorful stacked books with a purple graduation cap"
        );
        return illustration;
    }

    private StackPane createBook(
            double width,
            double height,
            String coverColor) {
        Rectangle cover = new Rectangle(
                width,
                height,
                Color.web(coverColor)
        );
        cover.setArcWidth(6);
        cover.setArcHeight(6);
        Rectangle pages = new Rectangle(
                width - 7,
                height - 4,
                Color.web("#FFFDF8")
        );
        pages.setArcWidth(4);
        pages.setArcHeight(4);
        pages.setTranslateX(3.5);
        Line pageLine = new Line(
                -width / 2 + 13,
                0,
                width / 2 - 7,
                0
        );
        pageLine.setStroke(Color.web("#DED8E9"));
        StackPane book = new StackPane(cover, pages, pageLine);
        book.setPrefSize(width, height);
        book.setMaxSize(width, height);
        return book;
    }

    private void buildCategoryFilters() {
        for (Category category : List.of(
                Category.ALL_RESOURCES,
                Category.NOTES,
                Category.VIDEOS,
                Category.EBOOKS,
                Category.PRACTICE_SITES,
                Category.TOOLS,
                Category.OTHERS
        )) {
            Button chip = new Button(category.icon() + "   " + category.label());
            chip.getStyleClass().add("resource-filter-chip");
            chip.setAccessibleText("Filter: " + category.label());
            chip.setOnAction(event -> {
                selectedCategory = category;
                updateCategorySelection();
                renderResources();
            });
            categoryButtons.put(category, chip);
            categoryFilters.getChildren().add(chip);
        }
        updateCategorySelection();
    }

    private void updateCategorySelection() {
        categoryButtons.forEach((category, button) -> {
            button.getStyleClass().remove("resource-filter-chip-selected");
            if (category == selectedCategory) {
                button.getStyleClass().add("resource-filter-chip-selected");
            }
        });
    }

    private void loadResources() {
        loadingResources = true;
        resourceLoadError = false;
        statusLabel.setText("Loading learning resources...");
        setStatusStyle(false);
        resourceRows.getChildren().clear();
        showEmptyState("Loading resources...");
        viewAllButton.setVisible(false);
        viewAllButton.setManaged(false);
        refreshButton.setDisable(true);
        searchField.setDisable(true);
        clearSearchButton.setDisable(true);
        sortOrderSelector.setDisable(true);
        categoryButtons.values().forEach(button -> button.setDisable(true));

        apiService.getResources().whenComplete((loadedResources, error) ->
                Platform.runLater(() -> {
                    loadingResources = false;
                    refreshButton.setDisable(false);
                    searchField.setDisable(false);
                    clearSearchButton.setDisable(false);
                    sortOrderSelector.setDisable(false);
                    categoryButtons.values().forEach(
                            button -> button.setDisable(false)
                    );

                    if (error != null) {
                        if (AuthenticationApiService.isInvalidSessionError(error)) {
                            onSessionExpired.run();
                            return;
                        }
                        resourceLoadError = true;
                        statusLabel.setText(
                                "Could not load learning resources. "
                                        + errorMessage(error)
                        );
                        setStatusStyle(true);
                        showEmptyState(
                                "Resources could not be loaded. Use Refresh to try again."
                        );
                        return;
                    }

                    resources = loadedResources == null
                            ? List.of()
                            : loadedResources.stream()
                                    .filter(resource -> resource != null)
                                    .toList();
                    applySelectedSkillContext();
                    renderResources();
                })
        );
    }

    private void showRecommendedResources() {
        selectedCategory = Category.ALL_RESOURCES;
        searchField.clear();
        sortOrderSelector.setValue(SortOrder.DEFAULT);
        showAllResources = true;
        updateCategorySelection();
        renderResources();
        statusLabel.setText("Showing recommended resources.");
        pageScrollPane.setVvalue(0.62);
    }

    private void renderResources() {
        resourceRows.getChildren().clear();

        if (loadingResources) {
            showEmptyState("Loading resources...");
            return;
        }
        if (resourceLoadError) {
            showEmptyState(
                    "Resources could not be loaded. Use Refresh to try again."
            );
            return;
        }
        if (resources.isEmpty()) {
            statusLabel.setText("No learning resources are currently available.");
            setStatusStyle(false);
            showEmptyState("No learning resources are available yet.");
            return;
        }

        List<LearningResource> sourceResources = selectedSkillContext == null
                ? resources
                : selectedSkillResources;
        List<LearningResource> filteredResources =
                LearningResourcesSupport.filterResources(
                        sourceResources,
                        selectedCategory,
                        searchField.getText()
                );
        filteredResources = LearningResourcesSupport.sortResources(
                filteredResources,
                sortOrderSelector.getValue()
        );

        if (filteredResources.isEmpty()) {
            statusLabel.setText("Showing 0 matching resources.");
            viewAllButton.setVisible(false);
            viewAllButton.setManaged(false);
            showEmptyState(
                    "No resources match your search and category. Try another term or choose All."
            );
        } else {
            int visibleCount = showAllResources
                    ? filteredResources.size()
                    : Math.min(FEATURED_RESOURCE_LIMIT, filteredResources.size());
            statusLabel.setText("Showing " + visibleCount + " of "
                    + filteredResources.size() + " matching resources.");
            emptyStateLabel.setVisible(false);
            emptyStateLabel.setManaged(false);
            resourceRows.setVisible(true);
            resourceRows.setManaged(true);
            for (LearningResource resource : filteredResources.subList(
                    0, visibleCount)) {
                resourceRows.getChildren().add(createResourceRow(resource));
            }
            boolean canExpand = filteredResources.size()
                    > FEATURED_RESOURCE_LIMIT;
            viewAllButton.setText(showAllResources
                    ? "Show Less"
                    : "View All  →");
            viewAllButton.setVisible(canExpand);
            viewAllButton.setManaged(canExpand);
        }
        setStatusStyle(false);
    }

    private void applySelectedSkillContext() {
        if (selectedSkillContext == null) {
            selectedSkillResources = resources;
            selectedSkillBannerContainer.setVisible(false);
            selectedSkillBannerContainer.setManaged(false);
            return;
        }
        String skillName = selectedSkillContext.skillName();
        selectedSkillBanner.setText(
                "Selected skill: " + (skillName == null || skillName.isBlank()
                        ? "Skill information unavailable"
                        : skillName)
        );
        LearningResourcesSupport.SkillMatch match =
                LearningResourcesSupport.matchSkill(
                        resources,
                        selectedSkillContext
                );
        boolean exactMatch = !match.exact().isEmpty();
        selectedSkillResources = exactMatch
                ? match.exact()
                : !match.alternatives().isEmpty()
                        ? match.alternatives()
                        : resources;
        selectedSkillMessage.setText(
                !selectedSkillContext.hasSkillId()
                        && !selectedSkillContext.hasSkillName()
                        ? "Selected skill information is unavailable. "
                                + "Showing all resources."
                        : exactMatch
                                ? "Showing exact resources for this selected skill."
                                : !match.alternatives().isEmpty()
                                        ? "Exact resources unavailable. "
                                                + "Showing relevant alternatives."
                                        : "Exact resources unavailable and no "
                                                + "relevant alternatives were found. "
                                                + "Showing all resources."
        );
        selectedSkillBannerContainer.setVisible(true);
        selectedSkillBannerContainer.setManaged(true);
        searchField.clear();
        selectedCategory = Category.ALL_RESOURCES;
        updateCategorySelection();
    }

    private void showEmptyState(String message) {
        viewAllButton.setVisible(false);
        viewAllButton.setManaged(false);
        emptyStateLabel.setText(message);
        emptyStateLabel.setVisible(true);
        emptyStateLabel.setManaged(true);
        resourceRows.setVisible(false);
        resourceRows.setManaged(false);
    }

    private HBox createResourceRow(LearningResource resource) {
        StackPane thumbnail = createResourceThumbnail(resource);

        Label title = new Label(displayOr(
                resource.resourceTitle(),
                "Untitled resource"
        ));
        title.setWrapText(true);
        title.getStyleClass().add("resource-row-title");
        Label description = createBodyLabel(displayOr(
                resource.description(),
                "No description is available."
        ));
        description.getStyleClass().add("resource-row-description");
        FlowPane metadata = new FlowPane(8, 6);
        metadata.getStyleClass().add("resource-row-metadata");
        metadata.getChildren().add(createResourceTag(
                LearningResourcesSupport.categoryOf(resource).label()
        ));
        if (hasText(resource.resourceType())) {
            metadata.getChildren().add(createResourceTag(
                    LearningResourcesSupport.displayStatus(resource.resourceType())
            ));
        }
        if (hasText(resource.difficulty())) {
            metadata.getChildren().add(createResourceTag(
                    LearningResourcesSupport.displayStatus(resource.difficulty())
            ));
        }
        if (hasText(resource.completionStatus())) {
            Label completion = createResourceTag(
                    LearningResourcesSupport.displayStatus(
                            resource.completionStatus()
                    )
            );
            completion.getStyleClass().add("resource-completion-status");
            metadata.getChildren().add(completion);
        }
        if (hasText(resource.subjectName())) {
            metadata.getChildren().add(createResourceTag(
                    "Subject: " + displayOr(resource.subjectName(), "")
            ));
        }
        VBox details = new VBox(6, title, description, metadata);
        details.setMinWidth(0);
        HBox.setHgrow(details, Priority.ALWAYS);

        Button detailsButton = new Button("Preview");
        detailsButton.getStyleClass().add("resource-row-open-button");
        detailsButton.setOnAction(event -> showDetails(resource));
        detailsButton.setAccessibleText(
                "Preview " + displayOr(resource.resourceTitle(), "resource")
        );
        Button downloadButton = new Button("Download");
        downloadButton.getStyleClass().add("resource-row-download-button");
        downloadButton.setTooltip(new Tooltip(
                "Open the resource link; downloads are handled by its source."
        ));
        downloadButton.setAccessibleText(
                "Open or download " + displayOr(resource.resourceTitle(), "resource")
        );
        downloadButton.setOnAction(event ->
                openResourceLink(resource, downloadButton));
        Button bookmark = new Button(
                resource.isBookmarked() ? "★" : "☆"
        );
        bookmark.getStyleClass().add("resource-row-bookmark-button");
        bookmark.setAccessibleText(resource.isBookmarked()
                ? "Remove bookmark"
                : "Bookmark");
        bookmark.setOnAction(event -> toggleBookmark(resource, bookmark));
        Button moreButton = new Button("⋯");
        moreButton.getStyleClass().add("resource-row-more-button");
        moreButton.setAccessibleText("More actions for "
                + displayOr(resource.resourceTitle(), "resource"));
        MenuItem previewItem = new MenuItem("Preview resource");
        previewItem.setOnAction(event -> showDetails(resource));
        MenuItem bookmarkItem = new MenuItem(resource.isBookmarked()
                ? "Remove bookmark"
                : "Add to favorites");
        bookmarkItem.setOnAction(event -> toggleBookmark(resource, bookmark));
        MenuItem openItem = new MenuItem("Open resource link");
        openItem.setDisable(!hasText(resource.resourceUrl()));
        openItem.setOnAction(event -> openResourceLink(resource, downloadButton));
        ContextMenu actionsMenu = new ContextMenu(
                previewItem,
                bookmarkItem,
                openItem
        );
        moreButton.setOnAction(event ->
                actionsMenu.show(moreButton, Side.BOTTOM, 0, 0));
        HBox actions = new HBox(8, detailsButton, downloadButton, moreButton);
        actions.setAlignment(Pos.CENTER_RIGHT);
        HBox row = new HBox(14, thumbnail, details, actions);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMaxWidth(Double.MAX_VALUE);
        row.getStyleClass().add("resource-row");
        if (Boolean.TRUE.equals(resource.isVerified())) {
            metadata.getChildren().add(createResourceTag("Verified"));
        }
        return row;
    }

    private void openResourceLink(
            LearningResource resource,
            Button actionButton) {
        URI resourceUri;
        try {
            resourceUri = validatedWebUri(resource.resourceUrl());
        } catch (IllegalArgumentException exception) {
            statusLabel.setText(exception.getMessage());
            setStatusStyle(true);
            return;
        }
        if (!Desktop.isDesktopSupported()) {
            statusLabel.setText(
                    "Opening links is not supported on this system."
            );
            setStatusStyle(true);
            return;
        }

        actionButton.setDisable(true);
        statusLabel.setText("Opening resource in your browser...");
        setStatusStyle(false);
        CompletableFuture.runAsync(() -> {
            try {
                Desktop desktop = Desktop.getDesktop();
                if (!desktop.isSupported(Desktop.Action.BROWSE)) {
                    throw new IOException(
                            "The system browser action is not available."
                    );
                }
                desktop.browse(resourceUri);
            } catch (IOException | UnsupportedOperationException exception) {
                throw new CompletionException(exception);
            }
        }).whenComplete((unused, error) -> Platform.runLater(() -> {
            actionButton.setDisable(false);
            if (error != null) {
                statusLabel.setText(
                        "Could not open the resource URL: " + errorMessage(error)
                );
                setStatusStyle(true);
                LOGGER.log(Level.WARNING,
                        "Could not open learning resource in browser.", error);
                return;
            }
            statusLabel.setText("Resource opened; updating last accessed time...");
            setStatusStyle(false);
            saveProgress(
                    resource,
                    resource.isBookmarked(),
                    CompletionStatus.fromValue(resource.completionStatus()),
                    "Resource opened; last accessed time updated.",
                    "Resource opened, but last accessed time could not be saved."
            );
        }));
    }

    private Label createResourceTag(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("learning-resource-tag");
        return label;
    }

    private StackPane createResourceThumbnail(LearningResource resource) {
        String identity = (displayOr(resource.skillName(), "") + " "
                + displayOr(resource.subjectName(), "") + " "
                + displayOr(resource.resourceTitle(), ""))
                .toLowerCase(Locale.ROOT);
        String brand;
        String brandStyle;
        String mark;
        if (identity.contains("autocad")) {
            brand = "AutoCAD";
            brandStyle = "autocad";
            mark = "A";
        } else if (identity.contains("solidworks")) {
            brand = "SOLIDWORKS";
            brandStyle = "solidworks";
            mark = "SW";
        } else if (identity.contains("matlab")) {
            brand = "MATLAB";
            brandStyle = "matlab";
            mark = "M";
        } else {
            brand = displayOr(
                    resource.skillName(),
                    displayOr(
                            resource.subjectName(),
                            displayOr(resource.resourceType(), "Resource")
                    )
            );
            brandStyle = "generic";
            mark = resourceMonogram(resource);
        }

        StackPane thumbnail = new StackPane();
        thumbnail.getStyleClass().add("resource-row-thumbnail");
        StackPane emblem = createResourceEmblem(brandStyle, mark);
        Label brandLabel = new Label(brand);
        brandLabel.setWrapText(true);
        brandLabel.setMaxWidth(88);
        brandLabel.getStyleClass().addAll(
                "resource-visual-brand-name",
                "resource-visual-brand-name-" + brandStyle
        );
        VBox illustration = new VBox(4, emblem, brandLabel);
        illustration.setAlignment(Pos.CENTER);
        thumbnail.getChildren().add(illustration);
        thumbnail.setAccessibleText(
                "Illustration for " + displayOr(resource.resourceTitle(), brand)
        );
        return thumbnail;
    }

    private StackPane createResourceEmblem(String style, String mark) {
        StackPane emblem = new StackPane();
        emblem.getStyleClass().addAll(
                "resource-visual-emblem",
                "resource-visual-emblem-" + style
        );
        emblem.setPrefSize(42, 38);
        emblem.setMinSize(42, 38);
        emblem.setMaxSize(42, 38);

        switch (style) {
            case "autocad" -> {
                Polygon outerA = new Polygon(
                        20.0, 1.0, 40.0, 37.0, 31.0, 37.0,
                        20.0, 17.0, 9.0, 37.0, 0.0, 37.0
                );
                outerA.setFill(Color.web("#E74949"));
                Polygon innerA = new Polygon(
                        20.0, 21.0, 26.0, 33.0, 14.0, 33.0
                );
                innerA.setFill(Color.web("#F5EFFB"));
                emblem.getChildren().addAll(outerA, innerA);
            }
            case "solidworks" -> {
                Pane connections = new Pane();
                Line connector = new Line(9, 20, 33, 20);
                connector.setStroke(Color.web("#337EB8"));
                connector.setStrokeWidth(4);
                Circle leftNode = new Circle(10, 20, 7, Color.web("#2C78B4"));
                Circle rightNode = new Circle(32, 20, 7, Color.web("#56A9D3"));
                connections.getChildren().addAll(
                        connector, leftNode, rightNode
                );
                emblem.getChildren().add(connections);
            }
            case "matlab" -> {
                Polyline wave = new Polyline(
                        2.0, 25.0, 9.0, 21.0, 15.0, 9.0,
                        22.0, 28.0, 29.0, 14.0, 39.0, 20.0
                );
                wave.setStroke(Color.web("#D84E3F"));
                wave.setFill(Color.TRANSPARENT);
                wave.setStrokeWidth(3.2);
                wave.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
                wave.setStrokeLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
                emblem.getChildren().add(wave);
            }
            default -> {
                Label monogram = new Label(mark);
                monogram.getStyleClass().add("resource-visual-monogram");
                emblem.getChildren().add(monogram);
            }
        }
        return emblem;
    }

    private String resourceMonogram(LearningResource resource) {
        String value = displayOr(
                resource.resourceTitle(),
                displayOr(resource.resourceType(), "Resource")
        ).replaceAll("[^A-Za-z0-9]+", " ").trim();
        String[] words = value.split("\\s+");
        if (words.length == 1) {
            return words[0].substring(0, Math.min(2, words[0].length()))
                    .toUpperCase(Locale.ROOT);
        }
        return (words[0].substring(0, 1) + words[1].substring(0, 1))
                .toUpperCase(Locale.ROOT);
    }

    private void showDetails(LearningResource resource) {
        selectedResource = resource;

        VBox details = new VBox(18);
        details.setPadding(new Insets(27, 30, 36, 30));
        details.getStyleClass().add("page-content");

        Button backButton = new Button("Back to resources");
        backButton.setOnAction(event -> pageScrollPane.setContent(browseView));

        Label heading = new Label(resource.resourceTitle());
        heading.setWrapText(true);
        heading.getStyleClass().add("page-title");

        VBox informationCard = new VBox(11);
        informationCard.setPadding(new Insets(22));
        informationCard.getStyleClass().add("surface-card");
        informationCard.getChildren().addAll(
                createDetailLabel("Type", displayOr(
                        resource.resourceType(), "Not available"
                )),
                createDetailLabel("Description", displayOr(
                        resource.description(), "No description is available."
                )),
                createDetailLabel("Difficulty", displayOr(
                        resource.difficulty(), "Not available"
                )),
                createDetailLabel("URL", displayOr(
                        resource.resourceUrl(), "No URL is available."
                )),
                createDetailLabel("Related subject", subjectSummary(resource)),
                createDetailLabel(
                        "Related skill",
                        "Skill information is not linked to learning resources " +
                                "in the current database schema."
                ),
                createDetailLabel("Verification", verificationSummary(resource))
        );

        VBox progressCard = createProgressCard(resource);

        details.getChildren().addAll(
                backButton,
                heading,
                informationCard,
                progressCard
        );

        pageScrollPane.setContent(details);
        pageScrollPane.setVvalue(0);
    }

    private VBox createProgressCard(LearningResource resource) {
        VBox card = new VBox(12);
        card.setPadding(new Insets(22));
        card.getStyleClass().add("surface-card");

        Label heading = new Label("Your progress");
        heading.getStyleClass().add("section-title");

        lastAccessedLabel = createMetadataLabel(
                "Last accessed: " +
                        displayOr(resource.lastAccessed(), "Never")
        );
        detailsStatusLabel = createMetadataLabel("");

        bookmarkButton = new Button(
                resource.isBookmarked() ? "Remove bookmark" : "Bookmark"
        );
        bookmarkButton.getStyleClass().add("text-button");
        bookmarkButton.setOnAction(event -> saveProgress(
                !selectedResource.isBookmarked(),
                selectedCompletionStatus(),
                "Bookmark status updated.",
                "Could not update the bookmark status."
        ));

        completionStatusFilter = new ComboBox<>();
        completionStatusFilter.getItems().addAll(CompletionStatus.values());
        completionStatusFilter.setValue(
                CompletionStatus.fromValue(resource.completionStatus())
        );

        saveCompletionButton = new Button("Save completion status");
        saveCompletionButton.getStyleClass().add("primary-button");
        saveCompletionButton.setOnAction(event -> saveProgress(
                selectedResource.isBookmarked(),
                selectedCompletionStatus(),
                "Completion status updated.",
                "Could not update the completion status."
        ));

        openResourceButton = new Button("Open resource in browser");
        openResourceButton.getStyleClass().add("secondary-button");
        openResourceButton.setDisable(!hasText(resource.resourceUrl()));
        openResourceButton.setOnAction(event -> openResourceInBrowser());

        card.getChildren().addAll(
                heading,
                createMetadataLabel(
                        "Completion: " +
                                displayOr(resource.completionStatus(), "Not available")
                ),
                lastAccessedLabel,
                bookmarkButton,
                completionStatusFilter,
                saveCompletionButton,
                openResourceButton,
                detailsStatusLabel
        );
        return card;
    }

    private void saveProgress(
            boolean isBookmarked,
            CompletionStatus completionStatus,
            String successMessage,
            String failureMessage) {
        if (selectedResource == null) {
            return;
        }

        saveProgress(
                selectedResource,
                isBookmarked,
                completionStatus,
                successMessage,
                failureMessage
        );
    }

    private void saveProgress(
            LearningResource resourceBeingUpdated,
            boolean isBookmarked,
            CompletionStatus completionStatus,
            String successMessage,
            String failureMessage) {
        if (isSelectedResource(resourceBeingUpdated)) {
            setProgressControlsDisabled(true);
            detailsStatusLabel.setText("Saving progress...");
            setDetailStatusStyle(false);
        }

        apiService.updateProgress(
                resourceBeingUpdated.resourceId(),
                isBookmarked,
                completionStatus.name()
        ).whenComplete((progress, error) -> Platform.runLater(() -> {
            boolean isStillSelected = isSelectedResource(resourceBeingUpdated);
            if (isStillSelected) {
                setProgressControlsDisabled(false);
            }

            if (error != null) {
                if (isStillSelected) {
                    detailsStatusLabel.setText(
                            failureMessage + " " + errorMessage(error)
                    );
                    setDetailStatusStyle(true);
                } else {
                    statusLabel.setText(
                            failureMessage + " " + errorMessage(error)
                    );
                    setStatusStyle(true);
                }
                LOGGER.log(Level.WARNING,
                        "Could not save learning resource progress.", error);
                return;
            }
            if (progress == null) {
                if (isStillSelected) {
                    detailsStatusLabel.setText(
                            failureMessage +
                                    " The server returned no progress data."
                    );
                    setDetailStatusStyle(true);
                } else {
                    statusLabel.setText(
                            failureMessage +
                                    " The server returned no progress data."
                    );
                    setStatusStyle(true);
                }
                return;
            }

            LearningResource updatedResource = resourceBeingUpdated.withProgress(
                    progress.isBookmarked(),
                    progress.completionStatus(),
                    progress.lastAccessed()
            );
            replaceResource(updatedResource);

            if (isStillSelected) {
                bookmarkButton.setText(
                        updatedResource.isBookmarked()
                                ? "Remove bookmark"
                                : "Bookmark"
                );
                completionStatusFilter.setValue(
                        CompletionStatus.fromValue(updatedResource.completionStatus())
                );
                lastAccessedLabel.setText(
                        "Last accessed: " +
                                displayOr(updatedResource.lastAccessed(), "Never")
                );
                detailsStatusLabel.setText(successMessage);
                setDetailStatusStyle(false);
            } else {
                statusLabel.setText(successMessage);
                setStatusStyle(false);
            }
            renderResources();
            onProgressChanged.run();
        }));
    }

    private CompletableFuture<Void> saveSuggestedResourcesForLater(
            List<AiApiService.ResourceItem> suggestedResources) {
        List<CompletableFuture<Void>> updates = suggestedResources.stream()
                .map(resource -> apiService.updateProgress(
                        resource.resourceId(),
                        true,
                        resource.completionStatus() == null
                                || resource.completionStatus().isBlank()
                                ? CompletionStatus.NOT_STARTED.name()
                                : resource.completionStatus()
                ).thenAccept(progress -> {
                    if (progress == null) {
                        throw new CompletionException(new IOException(
                                "The server returned no progress data."
                        ));
                    }
                }))
                .toList();
        CompletableFuture<Void> saved = CompletableFuture.allOf(
                updates.toArray(CompletableFuture[]::new)
        );
        return saved.whenComplete((ignored, error) -> {
            if (error != null
                    && AuthenticationApiService.isInvalidSessionError(error)) {
                Platform.runLater(onSessionExpired);
            }
        }).thenRun(() -> Platform.runLater(() -> {
            loadResources();
            onProgressChanged.run();
        }));
    }

    private void toggleBookmark(
            LearningResource resource,
            Button bookmarkButton) {
        int resourceId = resource.resourceId();
        if (!bookmarkUpdates.add(resourceId)) {
            return;
        }
        bookmarkButton.setDisable(true);
        CompletionStatus completionStatus =
                CompletionStatus.fromValue(resource.completionStatus());
        apiService.updateProgress(
                resourceId,
                !resource.isBookmarked(),
                completionStatus.name()
        ).whenComplete((progress, error) -> Platform.runLater(() -> {
            bookmarkUpdates.remove(resourceId);
            if (error != null || progress == null) {
                bookmarkButton.setDisable(false);
                statusLabel.setText(error == null
                        ? "Bookmark update failed. The server returned no progress data."
                        : "Bookmark update failed. " + errorMessage(error));
                setStatusStyle(true);
                return;
            }

            LearningResource updatedResource = resource.withProgress(
                    progress.isBookmarked(),
                    progress.completionStatus(),
                    progress.lastAccessed()
            );
            replaceResource(updatedResource);
            renderResources();
            onProgressChanged.run();
        }));
    }

    private void replaceResource(LearningResource updatedResource) {
        resources = resources.stream()
                .map(resource -> resource.resourceId()
                        == updatedResource.resourceId()
                        ? updatedResource
                        : resource)
                .toList();
        if (selectedResource != null
                && selectedResource.resourceId() == updatedResource.resourceId()) {
            selectedResource = updatedResource;
        }
    }

    private void openResourceInBrowser() {
        if (selectedResource == null) {
            return;
        }

        LearningResource resourceBeingOpened = selectedResource;
        CompletionStatus completionStatus = selectedCompletionStatus();
        URI resourceUri;
        try {
            resourceUri = validatedWebUri(resourceBeingOpened.resourceUrl());
        } catch (IllegalArgumentException exception) {
            detailsStatusLabel.setText(exception.getMessage());
            setDetailStatusStyle(true);
            return;
        }

        if (!Desktop.isDesktopSupported()) {
            detailsStatusLabel.setText(
                    "Opening links is not supported on this system."
            );
            setDetailStatusStyle(true);
            return;
        }

        setProgressControlsDisabled(true);
        detailsStatusLabel.setText("Opening resource in your browser...");
        setDetailStatusStyle(false);

        CompletableFuture<Void> browserOpening = CompletableFuture.runAsync(() -> {
            try {
                Desktop desktop = Desktop.getDesktop();
                if (!desktop.isSupported(Desktop.Action.BROWSE)) {
                    throw new IOException(
                            "The system browser action is not available."
                    );
                }
                desktop.browse(resourceUri);
            } catch (IOException | UnsupportedOperationException exception) {
                throw new CompletionException(exception);
            }
        });
        afterSuccessfulBrowserOpen(
                browserOpening,
                resourceBeingOpened,
                openedResource -> Platform.runLater(() -> saveProgress(
                        openedResource,
                        openedResource.isBookmarked(),
                        completionStatus,
                        "Resource opened; last accessed time updated.",
                        "Resource opened, but last accessed time could not be saved."
                )),
                error -> Platform.runLater(() -> {
                    if (isSelectedResource(resourceBeingOpened)) {
                        setProgressControlsDisabled(false);
                        detailsStatusLabel.setText(
                                "Could not open the resource URL: "
                                        + errorMessage(error)
                        );
                        setDetailStatusStyle(true);
                    }
                    LOGGER.log(Level.WARNING,
                            "Could not open learning resource in browser.", error);
                })
        );
    }

    static void afterSuccessfulBrowserOpen(
            CompletableFuture<?> browserOpening,
            LearningResource resourceBeingOpened,
            Consumer<LearningResource> onSuccess,
            Consumer<Throwable> onFailure) {
        browserOpening.whenComplete((unused, error) -> {
            if (error == null) {
                onSuccess.accept(resourceBeingOpened);
            } else {
                onFailure.accept(error);
            }
        });
    }

    private boolean isSelectedResource(LearningResource resource) {
        return selectedResource != null
                && selectedResource.resourceId() == resource.resourceId();
    }

    private URI validatedWebUri(String url) {
        if (!hasText(url)) {
            throw new IllegalArgumentException("No resource URL is available.");
        }

        URI uri;
        try {
            uri = URI.create(url.trim());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("The resource URL is invalid.");
        }

        String scheme = uri.getScheme();
        boolean httpScheme = "http".equalsIgnoreCase(scheme);
        boolean httpsScheme = "https".equalsIgnoreCase(scheme);
        if (!uri.isAbsolute()
                || uri.getHost() == null
                || uri.getUserInfo() != null
                || (!httpScheme && !httpsScheme)) {
            throw new IllegalArgumentException(
                    "Only valid HTTP or HTTPS resource URLs can be opened."
            );
        }
        return uri;
    }

    private CompletionStatus selectedCompletionStatus() {
        CompletionStatus selected = completionStatusFilter.getValue();
        return selected == null
                ? CompletionStatus.NOT_STARTED
                : selected;
    }

    private void setProgressControlsDisabled(boolean disabled) {
        bookmarkButton.setDisable(disabled);
        completionStatusFilter.setDisable(disabled);
        saveCompletionButton.setDisable(disabled);
        openResourceButton.setDisable(
                disabled || !hasText(selectedResource.resourceUrl())
        );
    }

    private String subjectSummary(LearningResource resource) {
        if (!hasText(resource.subjectName())) {
            return "Related subject: None";
        }

        StringBuilder subject = new StringBuilder(resource.subjectName());
        if (hasText(resource.subjectCode())) {
            subject.append(" (").append(resource.subjectCode()).append(")");
        }
        if (hasText(resource.subjectDescription())) {
            subject.append(" — ").append(resource.subjectDescription());
        }
        return "Related subject: " + subject;
    }

    private String verificationSummary(LearningResource resource) {
        if (resource.isVerified() == null) {
            return "Verification status is not available.";
        }
        return resource.isVerified()
                ? "Verified"
                : "Not verified";
    }

    private Label createDetailLabel(String title, String value) {
        Label label = createBodyLabel(title + ": " + value);
        return label;
    }

    private Label createMetadataLabel(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("body-muted");
        return label;
    }

    private Label createBodyLabel(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("body-muted");
        return label;
    }

    private void setStatusStyle(boolean isError) {
        statusLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: " + (isError ? "#DC2626;" : "#64748B;")
        );
    }

    private void setDetailStatusStyle(boolean isError) {
        detailsStatusLabel.setStyle(
                "-fx-font-size: 12px;" +
                "-fx-text-fill: " + (isError ? "#DC2626;" : "#64748B;")
        );
    }

    private String displayOr(String value, String fallback) {
        return hasText(value) ? value : fallback;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String errorMessage(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null
                ? cause.getClass().getSimpleName()
                : cause.getMessage();
    }

    private enum CompletionStatus {
        NOT_STARTED("Not started"),
        IN_PROGRESS("In progress"),
        COMPLETED("Completed");

        private final String label;

        CompletionStatus(String label) {
            this.label = label;
        }

        private static CompletionStatus fromValue(String value) {
            if (value == null || value.isBlank()) {
                return NOT_STARTED;
            }
            return CompletionStatus.valueOf(value.toUpperCase(Locale.ROOT));
        }

        @Override
        public String toString() {
            return label;
        }
    }

}
