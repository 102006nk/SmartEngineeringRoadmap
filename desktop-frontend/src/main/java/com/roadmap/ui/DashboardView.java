package com.roadmap.ui;

import com.roadmap.api.DashboardApiClient;
import com.roadmap.api.DashboardSummaryDto;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class DashboardView extends BorderPane {
    private final VBox content = new VBox(20);
    private final Label greeting = new Label("Dashboard");
    private final Label profileSummary = new Label("Loading your profile...");
    private final Label roadmapSummary = new Label("Loading your roadmap...");
    private final Label taskSummary = new Label("Loading your study tasks...");
    private final Label resourceSummary = new Label("Loading your learning progress...");

    public DashboardView() {
        setStyle("-fx-background-color: " + MainApp.BG + ";");
        setLeft(createSidebar());
        setCenter(createContent());
        loadSummary();
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(14);
        sidebar.setPadding(new Insets(28, 18, 24, 18));
        sidebar.setPrefWidth(230);
        sidebar.setStyle("-fx-background-color: #111827;");

        Label logo = new Label("Smart Roadmap");
        logo.setStyle("-fx-text-fill: white; -fx-font-size: 20px; -fx-font-weight: bold;");
        sidebar.getChildren().addAll(
                logo,
                navButton("Dashboard", MainApp::showDashboard),
                navButton("My Profile", MainApp::showProfile),
                navButton("Explore Careers", MainApp::showCareer),
                navButton("My Roadmap", MainApp::showRoadmap),
                navButton("Learning Resources", MainApp::showResources),
                navButton("Study Schedule", MainApp::showSchedule));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Button logout = navButton("Logout", MainApp::logout);
        logout.setStyle("-fx-background-color: transparent; -fx-text-fill: #FCA5A5;"
                + "-fx-font-size: 14px; -fx-padding: 12px;");
        sidebar.getChildren().addAll(spacer, logout);
        return sidebar;
    }

    private Button navButton(String text, Runnable action) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setStyle("-fx-background-color: transparent; -fx-text-fill: #D1D5DB;"
                + "-fx-font-size: 14px; -fx-padding: 12px;");
        button.setOnAction(event -> action.run());
        return button;
    }

    private ScrollPane createContent() {
        content.setPadding(new Insets(32));
        greeting.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #F1F5F9;");
        profileSummary.setStyle("-fx-text-fill: #CBD5E1; -fx-font-size: 14px;");
        roadmapSummary.setStyle("-fx-text-fill: #CBD5E1; -fx-font-size: 14px;");
        taskSummary.setStyle("-fx-text-fill: #CBD5E1; -fx-font-size: 14px;");
        resourceSummary.setStyle("-fx-text-fill: #CBD5E1; -fx-font-size: 14px;");

        Label quickActions = new Label("Continue your learning workflow");
        quickActions.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: #F1F5F9;");

        HBox actions = new HBox(12,
                actionButton("Complete Profile", MainApp::showProfile),
                actionButton("Explore Careers", MainApp::showCareer),
                actionButton("Resources", MainApp::showResources),
                actionButton("Study Schedule", MainApp::showSchedule));
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox summaryCard = new VBox(12,
                greeting, profileSummary, roadmapSummary, taskSummary, resourceSummary);
        summaryCard.setPadding(new Insets(24));
        MainApp.styleRegion(summaryCard);
        content.getChildren().addAll(summaryCard, quickActions, actions);

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: " + MainApp.BG + ";");
        return scrollPane;
    }

    private Button actionButton(String text, Runnable action) {
        Button button = new Button(text);
        MainApp.styleButton(button, false);
        button.setOnAction(event -> action.run());
        return button;
    }

    private void loadSummary() {
        try {
            DashboardSummaryDto summary = new DashboardApiClient().getSummary();
            greeting.setText("Welcome back, " + summary.name());
            if (summary.profileComplete()) {
                profileSummary.setText("Profile: " + summary.branchName()
                        + " · Semester " + summary.semesterNumber()
                        + " · " + summary.dailyStudyHours() + " study hours/day");
            } else {
                profileSummary.setText("Profile: not completed. Add your branch, semester, and study availability.");
            }
            roadmapSummary.setText(summary.activeRoadmapTitle() == null
                    ? "Active roadmap: none selected"
                    : "Active roadmap: " + summary.activeRoadmapTitle()
                            + " · " + summary.completedRoadmapItems()
                            + "/" + summary.totalRoadmapItems() + " items complete");
            taskSummary.setText("Study tasks: " + summary.completedTasks() + " complete · "
                    + summary.pendingTasks() + " pending");
            resourceSummary.setText("Resources: " + summary.completedResources()
                    + " completed · " + summary.bookmarkedResources() + " bookmarked · "
                    + summary.requiredSkills() + " tracked skills");
        } catch (Exception e) {
            greeting.setText("Dashboard unavailable");
            profileSummary.setText("Backend data could not be loaded: " + e.getMessage());
            roadmapSummary.setText("");
            taskSummary.setText("");
            resourceSummary.setText("");
        }
    }
}
