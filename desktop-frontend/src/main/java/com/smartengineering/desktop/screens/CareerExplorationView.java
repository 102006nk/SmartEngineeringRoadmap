package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.Career;
import com.smartengineering.desktop.service.CareerApiService;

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
    private final BorderPane root;
    private final VBox browseView;
    private final VBox careerCards;
    private final Label statusLabel;
    private final Button refreshButton;

    private List<Career> careers = List.of();

    public CareerExplorationView() {
        apiService = new CareerApiService();
        root = new BorderPane();
        root.setStyle("-fx-background-color: #F4F6FB;");

        browseView = new VBox(20);
        browseView.setPadding(new Insets(35));
        browseView.setStyle("-fx-background-color: #F4F6FB;");

        careerCards = new VBox(14);
        statusLabel = new Label("Loading careers...");
        statusLabel.setWrapText(true);
        statusLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #64748B;"
        );

        refreshButton = new Button("Refresh");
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
        heading.setStyle(
                "-fx-font-size: 27px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        Label description = new Label(
                "Browse engineering careers available in the career catalogue."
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

        ScrollPane careerScrollPane = new ScrollPane(careerCards);
        careerScrollPane.setFitToWidth(true);
        careerScrollPane.setPannable(true);
        careerScrollPane.setStyle(
                "-fx-background-color: transparent;"
        );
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
                        error.printStackTrace();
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
        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 12;"
        );

        Label careerName = new Label(career.careerName());
        careerName.setWrapText(true);
        careerName.setStyle(
                "-fx-font-size: 18px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        Label careerDescription = new Label(descriptionOrFallback(career));
        careerDescription.setWrapText(true);
        careerDescription.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #64748B;"
        );

        Button detailsButton = new Button("View Details");
        detailsButton.setStyle(
                "-fx-background-color: #2563EB;" +
                "-fx-text-fill: white;" +
                "-fx-background-radius: 7;" +
                "-fx-cursor: hand;"
        );
        detailsButton.setOnAction(event -> showCareerDetails(career));

        card.getChildren().addAll(
                careerName,
                careerDescription,
                detailsButton
        );
        return card;
    }

    private void showCareerDetails(Career career) {
        VBox details = new VBox(20);
        details.setPadding(new Insets(35));
        details.setStyle("-fx-background-color: #F4F6FB;");

        Button backButton = new Button("Back to careers");
        backButton.setOnAction(event -> root.setCenter(browseView));

        Label heading = new Label(career.careerName());
        heading.setWrapText(true);
        heading.setStyle(
                "-fx-font-size: 27px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        VBox descriptionCard = new VBox(12);
        descriptionCard.setPadding(new Insets(22));
        descriptionCard.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 12;"
        );

        Label descriptionHeading = new Label("Career description");
        descriptionHeading.setStyle(
                "-fx-font-size: 17px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        Label careerDescription = new Label(descriptionOrFallback(career));
        careerDescription.setWrapText(true);
        careerDescription.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-text-fill: #64748B;"
        );

        descriptionCard.getChildren().addAll(
                descriptionHeading,
                careerDescription
        );
        details.getChildren().addAll(backButton, heading, descriptionCard);

        ScrollPane detailsScrollPane = new ScrollPane(details);
        detailsScrollPane.setFitToWidth(true);
        detailsScrollPane.setStyle(
                "-fx-background-color: transparent;"
        );
        root.setCenter(detailsScrollPane);
    }

    private String descriptionOrFallback(Career career) {
        if (career.description() == null || career.description().isBlank()) {
            return "No description is available.";
        }
        return career.description();
    }
}
