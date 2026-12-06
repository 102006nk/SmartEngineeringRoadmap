package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.model.Roadmap;
import com.smartengineering.desktop.service.RoadmapApiService;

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

public class LearningRoadmapView {

    private final RoadmapApiService apiService;
    private final BorderPane root;
    private final VBox browseView;
    private final VBox roadmapCards;
    private final Label statusLabel;
    private final Button refreshButton;

    public LearningRoadmapView(AuthSession session) {
        apiService = new RoadmapApiService(session);
        root = new BorderPane();
        root.setStyle("-fx-background-color: #F4F6FB;");

        browseView = new VBox(20);
        browseView.setPadding(new Insets(35));
        browseView.setStyle("-fx-background-color: #F4F6FB;");

        roadmapCards = new VBox(16);
        statusLabel = new Label("Loading roadmaps...");
        statusLabel.setWrapText(true);
        statusLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #64748B;"
        );

        refreshButton = new Button("Refresh");
        refreshButton.setOnAction(event -> loadRoadmaps());

        buildBrowseView();
        root.setCenter(browseView);
        loadRoadmaps();
    }

    public Parent getView() {
        return root;
    }

    private void buildBrowseView() {
        Label heading = new Label("Learning Roadmap");
        heading.setStyle(
                "-fx-font-size: 27px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        Label description = new Label(
                "Review your roadmaps, milestones, target dates, and linked skills."
        );
        description.setWrapText(true);
        description.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-text-fill: #64748B;"
        );

        HBox statusRow = new HBox(12, statusLabel, refreshButton);
        statusRow.setStyle(
                "-fx-padding: 12;" +
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;"
        );
        HBox.setHgrow(statusLabel, Priority.ALWAYS);

        ScrollPane roadmapScrollPane = new ScrollPane(roadmapCards);
        roadmapScrollPane.setFitToWidth(true);
        roadmapScrollPane.setPannable(true);
        roadmapScrollPane.setStyle("-fx-background-color: transparent;");
        VBox.setVgrow(roadmapScrollPane, Priority.ALWAYS);

        browseView.getChildren().addAll(
                heading,
                description,
                statusRow,
                roadmapScrollPane
        );
    }

    private void loadRoadmaps() {
        statusLabel.setText("Loading roadmaps...");
        statusLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #64748B;"
        );
        roadmapCards.getChildren().clear();
        refreshButton.setDisable(true);

        apiService.getRoadmaps().whenComplete((roadmaps, error) ->
                Platform.runLater(() -> {
                    refreshButton.setDisable(false);

                    if (error != null) {
                        statusLabel.setText(
                                "Could not load roadmaps. Check the backend " +
                                        "connection and try again."
                        );
                        statusLabel.setStyle(
                                "-fx-font-size: 13px;" +
                                "-fx-text-fill: #DC2626;"
                        );
                        error.printStackTrace();
                        return;
                    }

                    if (roadmaps.isEmpty()) {
                        statusLabel.setText(
                                "No roadmaps are currently available for this account."
                        );
                        return;
                    }

                    statusLabel.setText(
                            "Roadmaps available: " + roadmaps.size()
                    );
                    for (Roadmap roadmap : roadmaps) {
                        roadmapCards.getChildren().add(
                                createRoadmapCard(roadmap)
                        );
                    }
                })
        );
    }

    private VBox createRoadmapCard(Roadmap roadmap) {
        VBox card = new VBox(14);
        card.setPadding(new Insets(20));
        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 12;"
        );

        Label title = new Label(roadmap.roadmapTitle());
        title.setWrapText(true);
        title.setStyle(
                "-fx-font-size: 19px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        Label careerPath = createMetadataLabel(
                "Career path: " + displayOr(roadmap.careerPath(), "Not specified")
        );
        Label status = createMetadataLabel(
                "Status: " + displayOr(roadmap.status(), "Unknown")
        );
        Label dates = createMetadataLabel(
                "Start: " + displayOr(roadmap.startDate(), "Not set") +
                        "    Target: " +
                        displayOr(roadmap.targetDate(), "Not set")
        );
        Label description = createBodyLabel(
                displayOr(roadmap.description(), "No description is available.")
        );

        Label itemsHeading = new Label("Roadmap items");
        itemsHeading.setStyle(
                "-fx-font-size: 16px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        card.getChildren().addAll(
                title,
                careerPath,
                status,
                dates,
                description,
                itemsHeading
        );

        if (roadmap.items().isEmpty()) {
            card.getChildren().add(
                    createBodyLabel("No roadmap items are currently available.")
            );
        } else {
            for (Roadmap.Item item : roadmap.items()) {
                card.getChildren().add(createRoadmapItem(item));
            }
        }

        return card;
    }

    private VBox createRoadmapItem(Roadmap.Item item) {
        VBox itemCard = new VBox(8);
        itemCard.setPadding(new Insets(15));
        itemCard.setStyle(
                "-fx-background-color: #F8FAFC;" +
                "-fx-background-radius: 8;"
        );

        Label title = new Label(
                item.sequenceOrder() + ". " + item.itemTitle()
        );
        title.setWrapText(true);
        title.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        Label status = createMetadataLabel(
                "Status: " + displayOr(item.status(), "Unknown") +
                        "    Target: " +
                        displayOr(item.targetDate(), "Not set")
        );
        Label description = createBodyLabel(
                displayOr(item.itemDescription(), "No description is available.")
        );
        Label skillInformation = createSkillInformation(item.skill());

        itemCard.getChildren().addAll(
                title,
                status,
                description,
                skillInformation
        );
        return itemCard;
    }

    private Label createSkillInformation(Roadmap.Skill skill) {
        if (skill == null) {
            return createMetadataLabel("Associated skill: None");
        }

        StringBuilder information = new StringBuilder(
                "Associated skill: " + skill.skillName()
        );
        if (hasText(skill.skillCategory())) {
            information.append("\nCategory: ").append(skill.skillCategory());
        }
        if (hasText(skill.description())) {
            information.append("\n").append(skill.description());
        }
        return createMetadataLabel(information.toString());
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

    private String displayOr(String value, String fallback) {
        return hasText(value) ? value : fallback;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
