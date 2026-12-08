package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.Career;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.CareerApiService;
import com.smartengineering.desktop.service.CareerApiService.RequiredSkill;
import com.smartengineering.desktop.service.RoadmapApiService;

import java.util.List;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class CareerExplorationView {

    private final CareerApiService apiService;
    private final RoadmapApiService roadmapApiService;
    private final BorderPane root;
    private final VBox browseView;
    private final VBox careerCards;
    private final Label statusLabel;
    private final Button refreshButton;
    private final Label detailsStatus = new Label();
    private final VBox requiredSkillList = new VBox(8);
    private Button generateRoadmapButton;
    private Button refreshSkillsButton;
    private boolean roadmapGenerationInProgress;
    private long detailsVersion;

    private List<Career> careers = List.of();

    public CareerExplorationView(AuthSession session) {
        apiService = new CareerApiService();
        roadmapApiService = new RoadmapApiService(session);
        root = new BorderPane();
        root.getStyleClass().add("screen-root");

        browseView = new VBox(20);
        browseView.setPadding(new Insets(27, 30, 36, 30));
        browseView.getStyleClass().add("page-content");

        careerCards = new VBox(14);
        statusLabel = new Label("Loading careers...");
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("body-muted");

        refreshButton = new Button("Refresh");
        refreshButton.getStyleClass().add("secondary-button");
        refreshButton.setOnAction(event -> loadCareers());

        buildBrowseView();
        root.setCenter(browseView);
        loadCareers();
    }

    public Parent getView() {
        return root;
    }

    private void buildBrowseView() {
        Label heading = new Label("Career Exploration");
        heading.getStyleClass().add("page-title");

        Label description = new Label(
                "Browse engineering careers available in the career catalogue."
        );
        description.setWrapText(true);
        description.getStyleClass().add("page-subtitle");

        HBox statusRow = new HBox(12, statusLabel, refreshButton);
        statusRow.setPadding(new Insets(12));
        statusRow.getStyleClass().add("control-bar");
        HBox.setHgrow(statusLabel, Priority.ALWAYS);

        ScrollPane careerScrollPane = new ScrollPane(careerCards);
        careerScrollPane.setFitToWidth(true);
        careerScrollPane.setPannable(true);
        careerScrollPane.getStyleClass().add("scroll-pane");
        VBox.setVgrow(careerScrollPane, Priority.ALWAYS);

        browseView.getChildren().addAll(
                heading,
                description,
                statusRow,
                careerScrollPane
        );
    }

    private void loadCareers() {
        statusLabel.setText("Loading careers...");
        statusLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #64748B;"
        );
        careerCards.getChildren().clear();
        refreshButton.setDisable(true);

        apiService.getCareers().whenComplete((loadedCareers, error) ->
                Platform.runLater(() -> {
                    refreshButton.setDisable(false);

                    if (error != null) {
                        statusLabel.setText(
                                "Could not load careers. Check the backend " +
                                        "connection and try again."
                        );
                        statusLabel.setStyle(
                                "-fx-font-size: 13px;" +
                                "-fx-text-fill: #DC2626;"
                        );
                        return;
                    }

                    careers = loadedCareers;
                    if (careers.isEmpty()) {
                        statusLabel.setText(
                                "No careers are currently available."
                        );
                        return;
                    }

                    statusLabel.setText(
                            "Available careers: " + careers.size()
                    );
                    for (Career career : careers) {
                        careerCards.getChildren().add(
                                createCareerCard(career)
                        );
                    }
                })
        );
    }

    private VBox createCareerCard(Career career) {
        VBox card = new VBox(12);
        card.setPadding(new Insets(20));
        card.getStyleClass().add("surface-card");

        Label careerName = new Label(career.careerName());
        careerName.setWrapText(true);
        careerName.getStyleClass().add("card-title");

        Label careerDescription = new Label(descriptionOrFallback(career));
        careerDescription.setWrapText(true);
        careerDescription.getStyleClass().add("body-muted");

        Button detailsButton = new Button("View Details");
        detailsButton.getStyleClass().add("secondary-button");
        detailsButton.setOnAction(event -> showCareerDetails(career));

        card.getChildren().addAll(
                careerName,
                careerDescription,
                detailsButton
        );
        return card;
    }

    private void showCareerDetails(Career career) {
        long currentDetailsVersion = ++detailsVersion;
        VBox details = new VBox(20);
        details.setPadding(new Insets(27, 30, 36, 30));
        details.getStyleClass().add("page-content");

        Button backButton = new Button("Back to careers");
        backButton.setOnAction(event -> root.setCenter(browseView));

        Label heading = new Label(career.careerName());
        heading.setWrapText(true);
        heading.getStyleClass().add("page-title");

        VBox descriptionCard = new VBox(12);
        descriptionCard.setPadding(new Insets(22));
        descriptionCard.getStyleClass().add("surface-card");

        Label descriptionHeading = new Label("Career description");
        descriptionHeading.getStyleClass().add("section-title");

        Label careerDescription = new Label(descriptionOrFallback(career));
        careerDescription.setWrapText(true);
        careerDescription.getStyleClass().add("body-muted");

        descriptionCard.getChildren().addAll(
                descriptionHeading,
                careerDescription
        );

        Label skillsHeading = new Label("Required skills");
        skillsHeading.getStyleClass().add("section-title");
        detailsStatus.setText("Loading required skills...");
        detailsStatus.getStyleClass().add("body-muted");
        requiredSkillList.getChildren().clear();
        refreshSkillsButton = new Button("Retry skills");
        refreshSkillsButton.getStyleClass().add("secondary-button");
        refreshSkillsButton.setVisible(false);
        refreshSkillsButton.setManaged(false);
        refreshSkillsButton.setOnAction(event -> loadRequiredSkills(career));
        generateRoadmapButton = new Button("Generate personalized roadmap");
        generateRoadmapButton.getStyleClass().add("primary-button");
        generateRoadmapButton.setOnAction(
                event -> generateRoadmap(career)
        );
        details.getChildren().addAll(
                backButton,
                heading,
                descriptionCard,
                skillsHeading,
                detailsStatus,
                refreshSkillsButton,
                requiredSkillList,
                generateRoadmapButton
        );

        ScrollPane detailsScrollPane = new ScrollPane(details);
        detailsScrollPane.setFitToWidth(true);
        detailsScrollPane.getStyleClass().add("scroll-pane");
        root.setCenter(detailsScrollPane);
        loadRequiredSkills(career, currentDetailsVersion);
    }

    private void loadRequiredSkills(Career career) {
        loadRequiredSkills(career, detailsVersion);
    }

    private void loadRequiredSkills(Career career, long currentDetailsVersion) {
        detailsStatus.setText("Loading required skills...");
        detailsStatus.setStyle("-fx-text-fill: #64748B;");
        requiredSkillList.getChildren().setAll(
                new Label("Loading required skills...")
        );
        refreshSkillsButton.setDisable(true);
        refreshSkillsButton.setVisible(false);
        refreshSkillsButton.setManaged(false);
        apiService.getRequiredSkills(career.careerId())
                .whenComplete((skills, error) -> Platform.runLater(() -> {
                    if (currentDetailsVersion != detailsVersion) {
                        return;
                    }
                    refreshSkillsButton.setDisable(false);
                    if (error != null) {
                        detailsStatus.setText(
                                "Could not load required skills. " +
                                        errorMessage(error)
                        );
                        detailsStatus.setStyle("-fx-text-fill: #DC2626;");
                        requiredSkillList.getChildren().clear();
                        refreshSkillsButton.setVisible(true);
                        refreshSkillsButton.setManaged(true);
                        return;
                    }
                    renderSkills(skills);
                }));
    }

    private void renderSkills(List<RequiredSkill> skills) {
        requiredSkillList.getChildren().clear();
        if (skills.isEmpty()) {
            detailsStatus.setText(
                    "No required skills are currently mapped to this career."
            );
            detailsStatus.setStyle("-fx-text-fill: #64748B;");
            return;
        }
        detailsStatus.setText(skills.size() + " required skill(s).");
        detailsStatus.setStyle("-fx-text-fill: #64748B;");
        for (RequiredSkill skill : skills) {
            VBox card = new VBox(5);
            card.setPadding(new Insets(12));
            card.getStyleClass().add("surface-card");
            Label name = new Label(skill.skillName());
            name.getStyleClass().add("body-strong");
            Label category = new Label(
                    displayOr(skill.skillCategory(), "Uncategorized")
            );
            category.getStyleClass().add("body-muted");
            Label description = new Label(
                    displayOr(skill.description(), "No description available.")
            );
            description.setWrapText(true);
            description.getStyleClass().add("body-muted");
            card.getChildren().addAll(name, category, description);
            requiredSkillList.getChildren().add(card);
        }
    }

    private void generateRoadmap(Career career) {
        if (roadmapGenerationInProgress) {
            return;
        }
        long currentDetailsVersion = detailsVersion;
        roadmapGenerationInProgress = true;
        generateRoadmapButton.setDisable(true);
        detailsStatus.setText("Generating your personalized roadmap...");
        detailsStatus.setStyle("-fx-text-fill: #64748B;");
        roadmapApiService.generateRoadmap(career.careerId())
                .whenComplete((roadmaps, error) -> Platform.runLater(() -> {
                    roadmapGenerationInProgress = false;
                    if (currentDetailsVersion != detailsVersion) {
                        return;
                    }
                    generateRoadmapButton.setDisable(false);
                    if (error != null) {
                        detailsStatus.setText(
                                "Could not generate the roadmap. " +
                                        errorMessage(error)
                        );
                        detailsStatus.setStyle("-fx-text-fill: #DC2626;");
                        return;
                    }
                    detailsStatus.setText(
                            "Roadmap generated. Open Learning Roadmap to review " +
                                    roadmaps.size() + " roadmap(s)."
                    );
                    detailsStatus.setStyle("-fx-text-fill: #16A34A;");
                }));
    }

    private String errorMessage(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null
                ? "Check the backend connection and retry."
                : cause.getMessage();
    }

    private String displayOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String descriptionOrFallback(Career career) {
        if (career.description() == null || career.description().isBlank()) {
            return "No description is available.";
        }
        return career.description();
    }
}
