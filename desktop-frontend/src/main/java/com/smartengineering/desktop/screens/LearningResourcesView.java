package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.model.LearningResource;
import com.smartengineering.desktop.screens.LearningResourcesSupport.Category;
import com.smartengineering.desktop.screens.LearningResourcesSupport.SortOrder;
import com.smartengineering.desktop.screens.LearningResourcesSupport.SummaryCounts;
import com.smartengineering.desktop.service.AiApiService;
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
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class LearningResourcesView {

    private static final Logger LOGGER =
            Logger.getLogger(LearningResourcesView.class.getName());
    private static final int FEATURED_RESOURCE_LIMIT = 3;

    private final LearningResourceApiService apiService;
    private final AiApiService aiApi;
    private final StudentProfileApiService studentProfileApi;
    private final Runnable onProgressChanged;
    private final BorderPane root;
    private final VBox browseView;
    private final VBox resourceRows;
    private final FlowPane summaryCards;
    private final Label statusLabel;
    private final Label emptyStateLabel;
    private final Button refreshButton;
    private Button viewAllButton;
    private final TextField searchField;
    private final Button clearSearchButton;
    private final ComboBox<SortOrder> sortOrderSelector;
    private final FlowPane categoryFilters;
    private final Map<Category, Button> categoryButtons =
            new EnumMap<>(Category.class);
    private final Map<SummaryMetric, Label> summaryValues =
            new EnumMap<>(SummaryMetric.class);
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
        apiService = new LearningResourceApiService(session);
        aiApi = new AiApiService(session);
        studentProfileApi = new StudentProfileApiService(session);
        this.onProgressChanged = java.util.Objects.requireNonNull(
                onProgressChanged,
                "onProgressChanged"
        );
        root = new BorderPane();
        root.getStyleClass().add("screen-root");

        browseView = new VBox(16);
        browseView.setPadding(new Insets(24, 28, 30, 28));
        browseView.getStyleClass().add("learning-resources-page");

        resourceRows = new VBox(10);
        resourceRows.getStyleClass().add("learning-resource-list");
        summaryCards = new FlowPane();
        summaryCards.setHgap(12);
        summaryCards.setVgap(12);
        summaryCards.getStyleClass().add("resource-summary-cards");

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
        root.setCenter(browseView);
        loadResources();
    }

    public Parent getView() {
        return root;
    }

    private void buildBrowseView() {
        Label heading = new Label("Learning Resources");
        heading.getStyleClass().add("page-title");
        Label description = new Label(
                "Explore the best learning resources to boost your skills."
        );
        description.setWrapText(true);
        description.getStyleClass().add("page-subtitle");
        VBox pageTitle = new VBox(5, heading, description);
        Button aiResourcesButton = new Button("AI Resource Suggestions");
        aiResourcesButton.getStyleClass().add("secondary-button");
        aiResourcesButton.setOnAction(event ->
                showResourceSuggestions(aiResourcesButton));
        HBox pageHeader = new HBox(12, pageTitle, aiResourcesButton, refreshButton);
        pageHeader.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(pageTitle, Priority.ALWAYS);

        FlowPane banner = buildLearningBanner();
        buildCategoryFilters();
        HBox searchControls = new HBox(8, searchField, clearSearchButton);
        searchControls.setAlignment(Pos.CENTER_LEFT);
        searchControls.getStyleClass().add("resource-search-controls");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        HBox searchRow = new HBox(12, searchControls, sortOrderSelector);
        searchRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(searchControls, Priority.ALWAYS);

        buildSummaryCards();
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
        ScrollPane resourceScrollPane = new ScrollPane(results);
        resourceScrollPane.setFitToWidth(true);
        resourceScrollPane.setPannable(true);
        resourceScrollPane.getStyleClass().add("scroll-pane");
        VBox.setVgrow(resourceScrollPane, Priority.ALWAYS);

        browseView.getChildren().addAll(
                pageHeader,
                banner,
                categoryFilters,
                searchRow,
                summaryCards,
                recommendationHeader,
                statusRow,
                resourceScrollPane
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
                            subjectMessage
                    );
                }));
    }

    private FlowPane buildLearningBanner() {
        Label cap = new Label("🎓");
        cap.getStyleClass().add("resource-banner-cap");
        Label books = new Label("📚");
        books.getStyleClass().add("resource-banner-books");
        VBox illustration = new VBox(-7, cap, books);
        illustration.setAlignment(Pos.CENTER);
        illustration.getStyleClass().add("resource-banner-illustration");

        Label heading = new Label("Learn Today, Grow Tomorrow");
        heading.getStyleClass().add("resource-banner-title");
        Label subtitle = new Label(
                "Access curated resources across all engineering branches."
        );
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("resource-banner-subtitle");
        VBox message = new VBox(8, heading, subtitle);
        message.setMinWidth(250);
        message.setPrefWidth(420);
        message.getStyleClass().add("resource-banner-message");

        Label rocket = new Label("🚀");
        rocket.getStyleClass().add("resource-banner-rocket");
        Label calloutText = new Label("Your learning journey starts here!");
        calloutText.setWrapText(true);
        calloutText.getStyleClass().add("resource-banner-callout-text");
        HBox callout = new HBox(10, rocket, calloutText);
        callout.setAlignment(Pos.CENTER_LEFT);
        callout.setMinWidth(200);
        callout.setMaxWidth(250);
        callout.getStyleClass().add("resource-banner-callout");

        FlowPane banner = new FlowPane(20, 12, illustration, message, callout);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.setMaxWidth(Double.MAX_VALUE);
        banner.getStyleClass().add("resource-learning-banner");
        return banner;
    }

    private void buildCategoryFilters() {
        for (Category category : List.of(
                Category.ALL_RESOURCES,
                Category.VIDEO_LECTURES,
                Category.ONLINE_COURSES,
                Category.DOCUMENTATION,
                Category.TUTORIALS,
                Category.BOOKS_ARTICLES,
                Category.PRACTICE_MATERIALS
        )) {
            Button chip = new Button(category.icon() + "   " + category.label());
            chip.getStyleClass().add("resource-filter-chip");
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

    private void buildSummaryCards() {
        addSummaryCard(SummaryMetric.VIDEOS, "Videos", "▶", "video");
        addSummaryCard(SummaryMetric.COURSES, "Courses", "♟", "course");
        addSummaryCard(SummaryMetric.DOCUMENTS, "Documents", "▤", "document");
        addSummaryCard(SummaryMetric.BOOKS, "Books & Articles", "▣", "books");
    }

    private void addSummaryCard(
            SummaryMetric metric,
            String title,
            String iconText,
            String styleSuffix) {
        Label icon = new Label(iconText);
        icon.getStyleClass().addAll(
                "resource-summary-icon",
                "resource-summary-icon-" + styleSuffix
        );
        Label value = new Label("—");
        value.getStyleClass().add("resource-summary-value");
        summaryValues.put(metric, value);
        Label label = new Label(title);
        label.getStyleClass().add("resource-summary-label");
        VBox text = new VBox(2, value, label);
        HBox card = new HBox(12, icon, text);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMinWidth(170);
        card.setPrefWidth(220);
        card.setMaxWidth(280);
        card.getStyleClass().addAll(
                "resource-summary-card",
                "resource-summary-" + styleSuffix
        );
        summaryCards.getChildren().add(card);
    }

    private void updateSummaryCards() {
        SummaryCounts counts = LearningResourcesSupport.countResources(resources);
        summaryValues.get(SummaryMetric.VIDEOS).setText(
                Integer.toString(counts.videos())
        );
        summaryValues.get(SummaryMetric.COURSES).setText(
                Integer.toString(counts.courses())
        );
        summaryValues.get(SummaryMetric.DOCUMENTS).setText(
                Integer.toString(counts.documents())
        );
        summaryValues.get(SummaryMetric.BOOKS).setText(
                Integer.toString(counts.books())
        );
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
                        resourceLoadError = true;
                        statusLabel.setText(
                                "Could not load learning resources. Check " +
                                        "that the backend is running and try again."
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
                    updateSummaryCards();
                    renderResources();
                })
        );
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

        List<LearningResource> filteredResources =
                LearningResourcesSupport.filterResources(
                        resources,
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

    private void showEmptyState(String message) {
        emptyStateLabel.setText(message);
        emptyStateLabel.setVisible(true);
        emptyStateLabel.setManaged(true);
        resourceRows.setVisible(false);
        resourceRows.setManaged(false);
    }

    private HBox createResourceRow(LearningResource resource) {
        Label icon = new Label(resourceIcon(resource));
        icon.getStyleClass().add("resource-row-icon");
        StackPane thumbnail = new StackPane(icon);
        thumbnail.getStyleClass().add("resource-row-thumbnail");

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

        Button detailsButton = new Button("View");
        detailsButton.getStyleClass().add("resource-row-open-button");
        detailsButton.setOnAction(event -> showDetails(resource));
        detailsButton.setAccessibleText(
                "View details for " + displayOr(resource.resourceTitle(), "resource")
        );
        Button bookmark = new Button(
                resource.isBookmarked() ? "★" : "☆"
        );
        bookmark.getStyleClass().add("resource-row-bookmark-button");
        bookmark.setAccessibleText(resource.isBookmarked()
                ? "Remove bookmark"
                : "Bookmark");
        bookmark.setOnAction(event -> toggleBookmark(resource, bookmark));
        HBox actions = new HBox(8, detailsButton, bookmark);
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

    private Label createResourceTag(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("learning-resource-tag");
        return label;
    }

    private String resourceIcon(LearningResource resource) {
        return switch (LearningResourcesSupport.categoryOf(resource)) {
            case ONLINE_COURSES -> "♟";
            case DOCUMENTATION -> "▤";
            case VIDEO_LECTURES -> "▶";
            case TUTORIALS -> "</>";
            case BOOKS_ARTICLES -> "▣";
            case PRACTICE_MATERIALS -> "✎";
            case ALL_RESOURCES -> "↗";
        };
    }

    private void showDetails(LearningResource resource) {
        selectedResource = resource;

        VBox details = new VBox(18);
        details.setPadding(new Insets(27, 30, 36, 30));
        details.getStyleClass().add("page-content");

        Button backButton = new Button("Back to resources");
        backButton.setOnAction(event -> root.setCenter(browseView));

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

        ScrollPane detailsScrollPane = new ScrollPane(details);
        detailsScrollPane.setFitToWidth(true);
        detailsScrollPane.getStyleClass().add("scroll-pane");
        root.setCenter(detailsScrollPane);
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
            }
            renderResources();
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
        Throwable cause = error.getCause() == null
                ? error
                : error.getCause();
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

    private enum SummaryMetric {
        VIDEOS,
        COURSES,
        DOCUMENTS,
        BOOKS
    }
}
