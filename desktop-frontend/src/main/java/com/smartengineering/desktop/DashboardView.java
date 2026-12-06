package com.smartengineering.desktop;

import com.fasterxml.jackson.databind.JsonNode;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.DashboardApiService;
import com.smartengineering.desktop.navigation.SidebarNavigation;
import com.smartengineering.desktop.screens.CareerExplorationView;
import com.smartengineering.desktop.screens.LearningResourcesView;
import com.smartengineering.desktop.screens.LearningRoadmapView;
import com.smartengineering.desktop.screens.MyProgressView;
import com.smartengineering.desktop.screens.StudyScheduleView;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class DashboardView {

    private final BorderPane root;
    private final DashboardApiService apiClient;
    private final AuthSession session;

    private final Label roadmapValue = new Label("Loading...");
    private final Label taskValue = new Label("Loading...");
    private final Label completedValue = new Label("Loading...");
    private final Label resourceValue = new Label("Loading...");

    private final Label progressValue = new Label("Loading...");
    private final ProgressBar overallProgress = new ProgressBar(0);

    private final Label scheduleValue = new Label("Loading...");
    private final Label statusLabel = new Label("Connecting to server...");
    private final ProgressIndicator loadingIndicator =
            new ProgressIndicator();
    private final Button retryButton = new Button("Retry");
    private boolean dashboardRequestInProgress;

    public DashboardView(AuthSession session, Runnable onLogout) {
        this.session = java.util.Objects.requireNonNull(session);
        root = new BorderPane();
        apiClient = new DashboardApiService(session);
        retryButton.setOnAction(event -> loadDashboard());
        retryButton.setVisible(false);
        retryButton.setManaged(false);
        loadingIndicator.setMaxSize(22, 22);
        loadingIndicator.setVisible(false);
        loadingIndicator.setManaged(false);

        root.setStyle("-fx-background-color: #F4F6FB;");

        root.setLeft(new SidebarNavigation(
                this::navigateTo,
                session.name(),
                onLogout
        ));
        root.setCenter(createDashboardContent());

        loadDashboard();
    }

    public Parent getView() {
        return root;
    }

    private void navigateTo(SidebarNavigation.Screen screen) {
        Parent content;

        switch (screen) {
            case DASHBOARD:
                content = createDashboardContent();
                loadDashboard();
                break;
            case CAREER_EXPLORATION:
                content = new CareerExplorationView().getView();
                break;
            case LEARNING_ROADMAP:
                content = new LearningRoadmapView(session).getView();
                break;
            case LEARNING_RESOURCES:
                content = new LearningResourcesView(session).getView();
                break;
            case STUDY_SCHEDULE:
                content = new StudyScheduleView(session).getView();
                break;
            case MY_PROGRESS:
                content = new MyProgressView(apiClient).getView();
                break;
            default:
                throw new IllegalArgumentException(
                        "Unsupported screen: " + screen
                );
        }

        root.setCenter(content);
    }

    // Build the original dashboard screen.
    private VBox createDashboardContent() {

        VBox content = new VBox(25);
        content.setPadding(new Insets(35));

        Label welcome = new Label("Welcome to Your Dashboard!");

        welcome.setStyle(
                "-fx-font-size: 27px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        Label description = new Label(
                "Plan your learning, manage your time and track your progress."
        );

        description.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-text-fill: #64748B;"
        );

        VBox heading = new VBox(8, welcome, description);

        GridPane cards = new GridPane();

        cards.setHgap(15);
        cards.setVgap(15);

        cards.add(createCard(
                "Total Roadmaps", roadmapValue, "Career learning paths"
        ), 0, 0);

        cards.add(createCard(
                "Study Tasks", taskValue, "Tasks assigned"
        ), 1, 0);

        cards.add(createCard(
                "Completed Tasks", completedValue, "Tasks finished"
        ), 2, 0);

        cards.add(createCard(
                "Learning Resources", resourceValue, "Resources tracked"
        ), 3, 0);

        for (int i = 0; i < 4; i++) {
            javafx.scene.layout.ColumnConstraints column =
                    new javafx.scene.layout.ColumnConstraints();

            column.setPercentWidth(25);
            column.setHgrow(Priority.ALWAYS);

            cards.getColumnConstraints().add(column);
        }

        VBox progressBox = new VBox(15);

        progressBox.setPadding(new Insets(22));
        progressBox.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 12;"
        );

        Label progressTitle = new Label("Overall Learning Progress");

        progressTitle.setStyle(
                "-fx-font-size: 18px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        progressValue.setStyle(
                "-fx-font-size: 25px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #2563EB;"
        );

        overallProgress.setMaxWidth(Double.MAX_VALUE);
        overallProgress.setPrefHeight(15);

        progressBox.getChildren().addAll(
                progressTitle,
                progressValue,
                overallProgress
        );

        VBox scheduleBox = new VBox(15);

        scheduleBox.setPadding(new Insets(22));
        scheduleBox.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 12;"
        );

        Label scheduleTitle = new Label("Study Schedule Overview");

        scheduleTitle.setStyle(
                "-fx-font-size: 18px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        scheduleValue.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-text-fill: #64748B;"
        );

        statusLabel.setStyle(
                "-fx-font-size: 12px;" +
                "-fx-text-fill: #64748B;"
        );

        scheduleBox.getChildren().addAll(
                scheduleTitle,
                scheduleValue,
                statusLabel,
                loadingIndicator,
                retryButton
        );

        content.getChildren().addAll(
                heading,
                cards,
                progressBox,
                scheduleBox
        );

        return content;
    }

    // Reusable statistics card.
    private VBox createCard(
            String title,
            Label valueLabel,
            String description) {

        VBox card = new VBox(12);

        card.setPadding(new Insets(20));
        card.setMinWidth(130);

        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 12;"
        );

        Label titleLabel = new Label(title);

        titleLabel.setStyle(
                "-fx-font-size: 12px;" +
                "-fx-text-fill: #64748B;"
        );

        valueLabel.setStyle(
                "-fx-font-size: 27px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        Label descriptionLabel = new Label(description);

        descriptionLabel.setStyle(
                "-fx-font-size: 11px;" +
                "-fx-text-fill: #94A3B8;"
        );

        card.getChildren().addAll(
                titleLabel,
                valueLabel,
                descriptionLabel
        );

        return card;
    }

    // Fetch dashboard information from Spring Boot.
    private void loadDashboard() {
        if (dashboardRequestInProgress) {
            return;
        }

        dashboardRequestInProgress = true;
        loadingIndicator.setVisible(true);
        loadingIndicator.setManaged(true);
        retryButton.setVisible(false);
        retryButton.setManaged(false);
        statusLabel.setText("Loading dashboard data...");
        statusLabel.setStyle("-fx-text-fill: #64748B;");
        apiClient.getDashboardSummary()
                .whenComplete((data, error) -> Platform.runLater(() -> {
                    dashboardRequestInProgress = false;
                    loadingIndicator.setVisible(false);
                    loadingIndicator.setManaged(false);

                    if (error != null) {
                        showDashboardError(
                                DashboardApiService.userMessage(error)
                        );
                    } else if (data == null || !data.isObject()) {
                        showDashboardError(
                                "The server returned an invalid dashboard response."
                        );
                    } else {
                        updateDashboard(data);
                    }
                }));
    }

    private void showDashboardError(String message) {
        roadmapValue.setText("Unavailable");
        taskValue.setText("Unavailable");
        completedValue.setText("Unavailable");
        resourceValue.setText("Unavailable");
        progressValue.setText("Unavailable");
        scheduleValue.setText("Study schedule unavailable.");
        statusLabel.setText(message);
        statusLabel.setStyle("-fx-text-fill: #DC2626;");
        retryButton.setDisable(false);
        retryButton.setVisible(true);
        retryButton.setManaged(true);
    }

    // Update dashboard using actual API values.
    private void updateDashboard(JsonNode data) {

        int totalRoadmaps =
                data.path("totalRoadmaps").asInt(0);

        int totalTasks =
                data.path("totalTasks").asInt(0);

        int completedTasks =
                data.path("completedTasks").asInt(0);

        int totalResources =
                data.path("totalResources").asInt(0);

        double progress =
                data.path("overallProgress").asDouble(0);

        roadmapValue.setText(String.valueOf(totalRoadmaps));
        taskValue.setText(String.valueOf(totalTasks));
        completedValue.setText(String.valueOf(completedTasks));
        resourceValue.setText(String.valueOf(totalResources));

        progressValue.setText(
                String.format("%.1f%%", progress)
        );

        overallProgress.setProgress(
                Math.max(0, Math.min(1, progress / 100.0))
        );

        int todaySchedules =
                data.path("todayScheduleCount").asInt(0);
        int upcomingSchedules =
                data.path("upcomingScheduleCount").asInt(0);
        int completedSchedules =
                data.path("completedScheduleCount").asInt(0);
        scheduleValue.setText(
                "Today: " + todaySchedules +
                        " · Upcoming: " + upcomingSchedules +
                        " · Completed: " + completedSchedules
        );

        boolean noDashboardData = totalRoadmaps == 0
                && totalTasks == 0
                && totalResources == 0
                && todaySchedules == 0
                && upcomingSchedules == 0
                && completedSchedules == 0;
        statusLabel.setText(
                noDashboardData
                        ? "No dashboard data available yet."
                        : "Dashboard data loaded successfully."
        );

        statusLabel.setStyle(
                noDashboardData
                        ? "-fx-text-fill: #64748B;"
                        : "-fx-text-fill: #16A34A;"
        );
    }
}