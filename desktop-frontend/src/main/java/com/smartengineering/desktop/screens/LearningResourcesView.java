package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.LearningResource;
import com.smartengineering.desktop.service.LearningResourceApiService;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class LearningResourcesView {

    private static final long TEST_USER_ID = 1L;
    private static final String ALL_TYPES = "All types";
    private static final List<String> RESOURCE_TYPES = List.of(
            "VIDEO",
            "PDF",
            "BOOK",
            "WEBSITE",
            "COURSE",
            "DOCUMENTATION"
    );

    private final LearningResourceApiService apiService;
    private final BorderPane root;
    private final VBox browseView;
    private final VBox resourceCards;
    private final Label statusLabel;
    private final Button refreshButton;
    private final ComboBox<String> typeFilter;

    private List<LearningResource> resources = List.of();
    private LearningResource selectedResource;
    private Button bookmarkButton;
    private Button saveCompletionButton;
    private Button openResourceButton;
    private ComboBox<CompletionStatus> completionStatusFilter;
    private Label lastAccessedLabel;
    private Label detailsStatusLabel;

    public LearningResourcesView() {
        apiService = new LearningResourceApiService();
        root = new BorderPane();
        root.setStyle("-fx-background-color: #F4F6FB;");

        browseView = new VBox(20);
        browseView.setPadding(new Insets(35));
        browseView.setStyle("-fx-background-color: #F4F6FB;");

        resourceCards = new VBox(14);
        statusLabel = new Label("Loading learning resources...");
        statusLabel.setWrapText(true);
        statusLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #64748B;"
        );

        refreshButton = new Button("Refresh");
        refreshButton.setOnAction(event -> loadResources());

        typeFilter = new ComboBox<>();
        typeFilter.getItems().add(ALL_TYPES);
        typeFilter.getItems().addAll(RESOURCE_TYPES);
        typeFilter.setValue(ALL_TYPES);
        typeFilter.setOnAction(event -> renderResources());

        buildBrowseView();
        root.setCenter(browseView);
        loadResources();
    }

    public Parent getView() {
        return root;
    }

    private void buildBrowseView() {
        Label heading = new Label("Learning Resources");
        heading.setStyle(
                "-fx-font-size: 27px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        Label description = new Label(
                "Browse resources, review details, and track your learning."
        );
        description.setWrapText(true);
        description.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-text-fill: #64748B;"
        );

        HBox controls = new HBox(
                12,
                statusLabel,
                typeFilter,
                refreshButton
        );
        controls.setStyle(
                "-fx-padding: 12;" +
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;"
        );
        HBox.setHgrow(statusLabel, Priority.ALWAYS);

        ScrollPane resourceScrollPane = new ScrollPane(resourceCards);
        resourceScrollPane.setFitToWidth(true);
        resourceScrollPane.setPannable(true);
        resourceScrollPane.setStyle("-fx-background-color: transparent;");
        VBox.setVgrow(resourceScrollPane, Priority.ALWAYS);

        browseView.getChildren().addAll(
                heading,
                description,
                controls,
                resourceScrollPane
        );
    }

    private void loadResources() {
        statusLabel.setText("Loading learning resources...");
        setStatusStyle(false);
        resourceCards.getChildren().clear();
        refreshButton.setDisable(true);
        typeFilter.setDisable(true);

        apiService.getResources(TEST_USER_ID).whenComplete((loadedResources, error) ->
                Platform.runLater(() -> {
                    refreshButton.setDisable(false);
                    typeFilter.setDisable(false);

                    if (error != null) {
                        statusLabel.setText(
                                "Could not load learning resources. Check " +
                                        "that the backend is running and try again."
                        );
                        setStatusStyle(true);
                        error.printStackTrace();
                        return;
                    }

                    resources = loadedResources;
                    renderResources();
                })
        );
    }

    private void renderResources() {
        resourceCards.getChildren().clear();

        if (resources.isEmpty()) {
            statusLabel.setText("No learning resources are currently available.");
            setStatusStyle(false);
            return;
        }

        String selectedType = typeFilter.getValue();
        List<LearningResource> filteredResources = resources.stream()
                .filter(resource -> ALL_TYPES.equals(selectedType)
                        || resource.resourceType().equals(selectedType))
                .toList();

        if (filteredResources.isEmpty()) {
            statusLabel.setText("No resources match the selected type.");
        } else {
            statusLabel.setText(
                    "Showing " + filteredResources.size() + " of " +
                            resources.size() + " resources."
            );
        }
        setStatusStyle(false);

        for (LearningResource resource : filteredResources) {
            resourceCards.getChildren().add(createResourceCard(resource));
        }
    }

    private VBox createResourceCard(LearningResource resource) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(20));
        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 12;"
        );

        Label title = new Label(resource.resourceTitle());
        title.setWrapText(true);
        title.setStyle(
                "-fx-font-size: 18px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        Label typeAndDifficulty = createMetadataLabel(
                "Type: " + displayOr(resource.resourceType(), "Not available") +
                        "    Difficulty: " +
                        displayOr(resource.difficulty(), "Not available")
        );
        Label subject = createMetadataLabel(subjectSummary(resource));
        Label progress = createMetadataLabel(
                (resource.isBookmarked() ? "Bookmarked" : "Not bookmarked") +
                        "    Completion: " +
                        displayOr(resource.completionStatus(), "Not available")
        );

        Button detailsButton = new Button("View Details");
        detailsButton.setOnAction(event -> showDetails(resource));

        card.getChildren().addAll(
                title,
                typeAndDifficulty,
                subject,
                progress,
                detailsButton
        );
        return card;
    }

    private void showDetails(LearningResource resource) {
        selectedResource = resource;

        VBox details = new VBox(18);
        details.setPadding(new Insets(35));
        details.setStyle("-fx-background-color: #F4F6FB;");

        Button backButton = new Button("Back to resources");
        backButton.setOnAction(event -> root.setCenter(browseView));

        Label heading = new Label(resource.resourceTitle());
        heading.setWrapText(true);
        heading.setStyle(
                "-fx-font-size: 27px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        VBox informationCard = new VBox(11);
        informationCard.setPadding(new Insets(22));
        informationCard.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 12;"
        );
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
        detailsScrollPane.setStyle("-fx-background-color: transparent;");
        root.setCenter(detailsScrollPane);
    }

    private VBox createProgressCard(LearningResource resource) {
        VBox card = new VBox(12);
        card.setPadding(new Insets(22));
        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 12;"
        );

        Label heading = new Label("Your progress");
        heading.setStyle(
                "-fx-font-size: 17px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        lastAccessedLabel = createMetadataLabel(
                "Last accessed: " +
                        displayOr(resource.lastAccessed(), "Never")
        );
        detailsStatusLabel = createMetadataLabel("");

        bookmarkButton = new Button(
                resource.isBookmarked() ? "Remove bookmark" : "Bookmark"
        );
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
        saveCompletionButton.setOnAction(event -> saveProgress(
                selectedResource.isBookmarked(),
                selectedCompletionStatus(),
                "Completion status updated.",
                "Could not update the completion status."
        ));

        openResourceButton = new Button("Open resource in browser");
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

        LearningResource resourceBeingUpdated = selectedResource;
        setProgressControlsDisabled(true);
        detailsStatusLabel.setText("Saving progress...");
        setDetailStatusStyle(false);

        apiService.updateProgress(
                TEST_USER_ID,
                resourceBeingUpdated.resourceId(),
                isBookmarked,
                completionStatus.name()
        ).whenComplete((progress, error) -> Platform.runLater(() -> {
            setProgressControlsDisabled(false);

            if (error != null) {
                detailsStatusLabel.setText(failureMessage);
                setDetailStatusStyle(true);
                error.printStackTrace();
                return;
            }

            LearningResource updatedResource = resourceBeingUpdated.withProgress(
                    progress.isBookmarked(),
                    progress.completionStatus(),
                    progress.lastAccessed()
            );
            selectedResource = updatedResource;
            resources = resources.stream()
                    .map(resource -> resource.resourceId()
                            == updatedResource.resourceId()
                            ? updatedResource
                            : resource)
                    .toList();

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
            renderResources();
        }));
    }

    private void openResourceInBrowser() {
        if (selectedResource == null) {
            return;
        }

        URI resourceUri;
        try {
            resourceUri = validatedWebUri(selectedResource.resourceUrl());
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
            setProgressControlsDisabled(false);

            if (error != null) {
                detailsStatusLabel.setText(
                        "Could not open the resource URL: " + errorMessage(error)
                );
                setDetailStatusStyle(true);
                error.printStackTrace();
                return;
            }

            saveProgress(
                    selectedResource.isBookmarked(),
                    selectedCompletionStatus(),
                    "Resource opened; last accessed time updated.",
                    "Resource opened, but last accessed time could not be saved."
            );
        }));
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
        label.setStyle(
                "-fx-font-size: 12px;" +
                "-fx-text-fill: #64748B;"
        );
        return label;
    }

    private Label createBodyLabel(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #475569;"
        );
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
}
