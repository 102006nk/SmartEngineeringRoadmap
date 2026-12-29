package com.smartengineering.desktop.screens;

import com.fasterxml.jackson.databind.JsonNode;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.DashboardApiService;
import com.smartengineering.desktop.service.DashboardApiService.ProgressSummary;
import com.smartengineering.desktop.service.StudentProfileApiService;
import com.smartengineering.desktop.service.StudentProfileApiService.StudentSkill;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class MyProgressView {

    private final DashboardApiService dashboardApi;
    private final StudentProfileApiService studentProfileApi;
    private final BorderPane root = new BorderPane();
    private final Button refreshButton = new Button("Refresh");
    private final Label overviewStatus = new Label("Loading your progress...");
    private final Label overallValue = new Label("Loading...");
    private final Label tasksDoneValue = new Label("Loading...");
    private final Label streakValue = new Label("Not tracked");
    private final ProgressIndicator overallIndicator =
            new ProgressIndicator(0);
    private final Label overallIndicatorValue = new Label("—");
    private final StackPane chartContent = new StackPane();
    private final VBox overviewSkillList = new VBox(10);
    private final VBox fullSkillList = new VBox(10);
    private final Label overviewSkillsStatus = new Label(
            "Loading your tracked skills..."
    );
    private final Label fullSkillsStatus = new Label(
            "Loading your tracked skills..."
    );
    private final Button chartRetryButton = new Button("Retry");
    private final Button skillsRetryButton = new Button("Retry");
    private final Button fullSkillsRetryButton = new Button("Retry");
    private final LineChart<String, Number> progressChart =
            createProgressChart();
    private boolean summaryRequestInProgress;
    private boolean chartRequestInProgress;
    private boolean skillsRequestInProgress;
    private boolean streakRequestInProgress;

    public MyProgressView(
            DashboardApiService dashboardApi,
            AuthSession session) {
        this.dashboardApi = Objects.requireNonNull(
                dashboardApi,
                "dashboardApi"
        );
        studentProfileApi = new StudentProfileApiService(
                Objects.requireNonNull(session, "session")
        );
        root.getStyleClass().addAll("screen-root", "my-progress-view");
        buildView();
        loadAll();
    }

    public Parent getView() {
        return root;
    }

    private void buildView() {
        VBox page = new VBox(18);
        page.setPadding(new Insets(26, 30, 30, 30));
        page.getStyleClass().add("my-progress-content");

        Label heading = new Label("My Progress");
        heading.getStyleClass().add("page-title");
        Label subtitle = new Label(
                "Track your learning journey and achievements."
        );
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("page-subtitle");
        VBox headingBlock = new VBox(5, heading, subtitle);
        HBox.setHgrow(headingBlock, Priority.ALWAYS);

        refreshButton.getStyleClass().addAll(
                "secondary-button",
                "my-progress-refresh-button"
        );
        refreshButton.setOnAction(event -> loadAll());
        HBox header = new HBox(16, headingBlock, refreshButton);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox overview = createOverviewTab();
        VBox skills = createSkillsTab();
        VBox achievements = createAchievementsTab();
        StackPane tabContent = new StackPane();
        tabContent.getChildren().setAll(overview);

        HBox tabs = new HBox(8);
        tabs.getStyleClass().add("my-progress-tabs");
        ToggleGroup tabGroup = new ToggleGroup();
        addTab(tabs, tabGroup, "Overview", overview, tabContent, true);
        addTab(tabs, tabGroup, "Skills", skills, tabContent, false);
        addTab(tabs, tabGroup, "Achievements", achievements, tabContent, false);

        page.getChildren().addAll(header, tabs, tabContent);
        ScrollPane scrollPane = new ScrollPane(page);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("my-progress-scroll");
        root.setCenter(scrollPane);
    }

    private VBox createOverviewTab() {
        VBox overview = new VBox(16);
        overview.getStyleClass().add("my-progress-tab-content");

        overviewStatus.setWrapText(true);
        overviewStatus.getStyleClass().addAll(
                "body-muted",
                "my-progress-message"
        );
        HBox summaryCards = new HBox(
                14,
                createOverallCard(),
                createTasksDoneCard(),
                createStreakCard()
        );
        for (javafx.scene.Node card : summaryCards.getChildren()) {
            HBox.setHgrow(card, Priority.ALWAYS);
        }

        VBox chartPanel = createChartPanel();
        VBox skillsPanel = createTopSkillsPanel();
        GridPane details = new GridPane();
        details.setHgap(16);
        details.setVgap(16);
        ColumnConstraints chartColumn = new ColumnConstraints();
        chartColumn.setPercentWidth(66);
        chartColumn.setHgrow(Priority.ALWAYS);
        ColumnConstraints skillsColumn = new ColumnConstraints();
        skillsColumn.setPercentWidth(34);
        skillsColumn.setHgrow(Priority.ALWAYS);
        details.getColumnConstraints().addAll(chartColumn, skillsColumn);
        GridPane.setHgrow(chartPanel, Priority.ALWAYS);
        GridPane.setHgrow(skillsPanel, Priority.ALWAYS);
        details.add(chartPanel, 0, 0);
        details.add(skillsPanel, 1, 0);

        overview.getChildren().addAll(
                overviewStatus,
                summaryCards,
                details
        );
        return overview;
    }

    private HBox createOverallCard() {
        Label title = new Label("Overall Progress");
        title.getStyleClass().add("my-progress-card-title");
        overallValue.getStyleClass().add("my-progress-card-value");
        overallIndicator.setMaxSize(48, 48);
        overallIndicator.getStyleClass().add("my-progress-overall-indicator");
        overallIndicatorValue.getStyleClass().add(
                "my-progress-indicator-value"
        );
        StackPane indicator = new StackPane(
                overallIndicator,
                overallIndicatorValue
        );
        indicator.setMinSize(52, 52);
        indicator.setPrefSize(52, 52);
        VBox text = new VBox(5, title, overallValue);
        HBox card = new HBox(12, text, indicator);
        configureSummaryCard(card, "blue");
        HBox.setHgrow(text, Priority.ALWAYS);
        card.setAlignment(Pos.CENTER_LEFT);
        return card;
    }

    private HBox createTasksDoneCard() {
        Label icon = new Label("✓");
        icon.getStyleClass().addAll(
                "my-progress-card-icon",
                "my-progress-card-icon-green"
        );
        Label title = new Label("Tasks Done");
        title.getStyleClass().add("my-progress-card-title");
        tasksDoneValue.getStyleClass().add("my-progress-card-value");
        VBox text = new VBox(5, title, tasksDoneValue);
        HBox card = new HBox(12, icon, text);
        configureSummaryCard(card, "green");
        card.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(text, Priority.ALWAYS);
        return card;
    }

    private HBox createStreakCard() {
        Label icon = new Label("🔥");
        icon.getStyleClass().addAll(
                "my-progress-card-icon",
                "my-progress-card-icon-amber"
        );
        Label title = new Label("Study Streak");
        title.getStyleClass().add("my-progress-card-title");
        streakValue.getStyleClass().add("my-progress-card-value-muted");
        Label note = new Label("Consecutive study days aren't tracked.");
        note.setWrapText(true);
        note.getStyleClass().add("my-progress-card-note");
        VBox text = new VBox(4, title, streakValue, note);
        HBox card = new HBox(12, icon, text);
        configureSummaryCard(card, "amber");
        card.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(text, Priority.ALWAYS);
        return card;
    }

    private void configureSummaryCard(HBox card, String accent) {
        card.getStyleClass().addAll(
                "my-progress-summary-card",
                "my-progress-summary-" + accent
        );
        card.setMinWidth(0);
        card.setPrefWidth(200);
        card.setMaxWidth(Double.MAX_VALUE);
    }

    private VBox createChartPanel() {
        Label title = new Label("Progress Chart");
        title.getStyleClass().add("my-progress-panel-title");
        Label note = new Label(
                "Current completion by learning area; daily history isn't available."
        );
        note.setWrapText(true);
        note.getStyleClass().add("my-progress-panel-note");
        chartRetryButton.getStyleClass().addAll(
                "secondary-button",
                "my-progress-retry-button"
        );
        chartRetryButton.setVisible(false);
        chartRetryButton.setManaged(false);
        chartRetryButton.setOnAction(event -> loadProgressAreas());
        showChartMessage("Loading current progress data...", false);

        VBox panel = new VBox(12, title, note, chartContent);
        panel.setPadding(new Insets(18));
        panel.getStyleClass().addAll(
                "my-progress-panel",
                "my-progress-chart-panel"
        );
        chartContent.setMinHeight(255);
        VBox.setVgrow(chartContent, Priority.ALWAYS);
        return panel;
    }

    private LineChart<String, Number> createProgressChart() {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Learning area");
        NumberAxis yAxis = new NumberAxis(0, 100, 20);
        yAxis.setLabel("Complete");
        yAxis.setForceZeroInRange(true);
        yAxis.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number value) {
                return String.format(Locale.ROOT, "%.0f%%", value.doubleValue());
            }

            @Override
            public Number fromString(String value) {
                return Double.parseDouble(value.replace("%", ""));
            }
        });
        LineChart<String, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.setLegendVisible(false);
        chart.setMinHeight(255);
        chart.setPrefHeight(300);
        chart.getStyleClass().add("my-progress-line-chart");
        return chart;
    }

    private VBox createTopSkillsPanel() {
        Label title = new Label("Top Skills");
        title.getStyleClass().add("my-progress-panel-title");
        Label note = new Label(
                "Ordered by recorded proficiency. No percentage score is stored."
        );
        note.setWrapText(true);
        note.getStyleClass().add("my-progress-panel-note");
        overviewSkillsStatus.setWrapText(true);
        overviewSkillsStatus.getStyleClass().addAll(
                "body-muted",
                "my-progress-message"
        );
        skillsRetryButton.getStyleClass().addAll(
                "secondary-button",
                "my-progress-retry-button"
        );
        skillsRetryButton.setVisible(false);
        skillsRetryButton.setManaged(false);
        skillsRetryButton.setOnAction(event -> loadStudentSkills());
        fullSkillsRetryButton.getStyleClass().addAll(
                "secondary-button",
                "my-progress-retry-button"
        );
        fullSkillsRetryButton.setVisible(false);
        fullSkillsRetryButton.setManaged(false);
        fullSkillsRetryButton.setOnAction(event -> loadStudentSkills());

        VBox panel = new VBox(
                12,
                title,
                note,
                overviewSkillsStatus,
                overviewSkillList,
                skillsRetryButton
        );
        panel.setPadding(new Insets(18));
        panel.getStyleClass().addAll(
                "my-progress-panel",
                "my-progress-top-skills-panel"
        );
        panel.setMinWidth(190);
        return panel;
    }

    private VBox createSkillsTab() {
        VBox skills = new VBox(14);
        skills.getStyleClass().add("my-progress-tab-content");
        Label title = new Label("Your Skills");
        title.getStyleClass().add("my-progress-section-title");
        Label note = new Label(
                "Proficiency and learning status are shown as recorded in your student skills."
        );
        note.setWrapText(true);
        note.getStyleClass().add("my-progress-panel-note");
        fullSkillsStatus.setWrapText(true);
        fullSkillsStatus.getStyleClass().addAll(
                "body-muted",
                "my-progress-message"
        );
        VBox panel = new VBox(
                12,
                title,
                note,
                fullSkillsStatus,
                fullSkillList,
                fullSkillsRetryButton
        );
        panel.setPadding(new Insets(20));
        panel.getStyleClass().add("my-progress-panel");
        skills.getChildren().add(panel);
        return skills;
    }

    private VBox createAchievementsTab() {
        VBox achievements = new VBox(12);
        achievements.setAlignment(Pos.CENTER);
        achievements.setPadding(new Insets(36));
        achievements.getStyleClass().addAll(
                "my-progress-panel",
                "my-progress-empty-panel"
        );
        Label icon = new Label("◇");
        icon.getStyleClass().add("my-progress-achievement-icon");
        Label title = new Label("Achievements aren't tracked yet");
        title.getStyleClass().add("my-progress-panel-title");
        Label note = new Label(
                "This app doesn't currently store badges or certificates. " +
                        "Your learning progress is available in Overview and Skills."
        );
        note.setWrapText(true);
        note.setMaxWidth(460);
        note.setAlignment(Pos.CENTER);
        note.getStyleClass().add("my-progress-empty-message");
        achievements.getChildren().addAll(icon, title, note);
        return achievements;
    }

    private void addTab(
            HBox tabs,
            ToggleGroup group,
            String title,
            Parent content,
            StackPane tabContent,
            boolean selected) {
        ToggleButton button = new ToggleButton(title);
        button.getStyleClass().add("my-progress-tab");
        button.setToggleGroup(group);
        button.setSelected(selected);
        button.setOnAction(event -> tabContent.getChildren().setAll(content));
        tabs.getChildren().add(button);
    }

    private void loadAll() {
        loadSummary();
        loadProgressAreas();
        loadStudentSkills();
        loadStreak();
    }

    private void loadStreak() {
        if (streakRequestInProgress) {
            return;
        }
        streakRequestInProgress = true;
        streakValue.setText("Loading...");
        dashboardApi.getStreak().whenComplete((streak, error) -> Platform.runLater(() -> {
            streakRequestInProgress = false;
            if (error != null || streak == null) {
                streakValue.setText("Unavailable");
                return;
            }
            streakValue.setText(streak.currentStreak() + " day"
                    + (streak.currentStreak() == 1 ? "" : "s"));
            Label note = (Label) ((VBox) streakValue.getParent()).getChildren().get(2);
            note.setText("Longest: " + streak.longestStreak()
                    + " day" + (streak.longestStreak() == 1 ? "" : "s")
                    + (streak.lastStudyDate() == null ? "" : " · Last study: " + streak.lastStudyDate()));
        }));
    }

    private void loadSummary() {
        if (summaryRequestInProgress) {
            return;
        }
        summaryRequestInProgress = true;
        updateRefreshButton();
        overviewStatus.setText("Loading your progress...");
        dashboardApi.getDashboardSummary().whenComplete((summary, error) ->
                Platform.runLater(() -> {
                    summaryRequestInProgress = false;
                    updateRefreshButton();
                    if (error != null) {
                        overallValue.setText("Unavailable");
                        tasksDoneValue.setText("Unavailable");
                        overallIndicator.setProgress(0);
                        overallIndicatorValue.setText("—");
                        overviewStatus.setText(
                                "Could not load your progress. " +
                                        DashboardApiService.userMessage(error)
                        );
                        overviewStatus.getStyleClass().add(
                                "my-progress-message-error"
                        );
                        return;
                    }
                    if (summary == null
                            || !summary.path("overallProgress").isNumber()
                            || !summary.path("completedTasks").isNumber()) {
                        overallValue.setText("Unavailable");
                        tasksDoneValue.setText("Unavailable");
                        overviewStatus.setText(
                                "The server returned an invalid progress summary."
                        );
                        overviewStatus.getStyleClass().add(
                                "my-progress-message-error"
                        );
                        return;
                    }
                    double percentage = summary.path("overallProgress").asDouble();
                    overallValue.setText(formatPercent(percentage));
                    overallIndicatorValue.setText(
                            formatPercent(percentage)
                    );
                    overallIndicator.setProgress(
                            clampPercentage(percentage) / 100.0
                    );
                    tasksDoneValue.setText(
                            Integer.toString(
                                    summary.path("completedTasks").asInt()
                            )
                    );
                    overviewStatus.setText("Latest data from your dashboard.");
                    overviewStatus.getStyleClass().remove(
                            "my-progress-message-error"
                    );
                })
        );
    }

    private void loadProgressAreas() {
        if (chartRequestInProgress) {
            return;
        }
        chartRequestInProgress = true;
        updateRefreshButton();
        showChartMessage("Loading current progress data...", false);
        CompletableFuture<ProgressSummary> roadmapRequest =
                dashboardApi.getRoadmapProgress();
        CompletableFuture<ProgressSummary> taskRequest =
                dashboardApi.getTaskProgress();
        CompletableFuture<ProgressSummary> resourceRequest =
                dashboardApi.getResourceProgress();
        CompletableFuture.allOf(
                roadmapRequest,
                taskRequest,
                resourceRequest
        ).whenComplete((ignored, error) -> Platform.runLater(() -> {
            chartRequestInProgress = false;
            updateRefreshButton();
            if (error != null) {
                showChartMessage(
                        DashboardApiService.userMessage(error),
                        true
                );
                return;
            }
            if (roadmapRequest.join() == null
                    || taskRequest.join() == null
                    || resourceRequest.join() == null) {
                showChartMessage(
                        "The server returned incomplete progress data.",
                        true
                );
                return;
            }
            showProgressAreas(
                    roadmapRequest.join(),
                    taskRequest.join(),
                    resourceRequest.join()
            );
        }));
    }

    private void showProgressAreas(
            ProgressSummary roadmap,
            ProgressSummary tasks,
            ProgressSummary resources) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Current completion");
        addProgressPoint(series, "Roadmap", roadmap.completionPercentage());
        addProgressPoint(series, "Study tasks", tasks.completionPercentage());
        addProgressPoint(series, "Resources", resources.completionPercentage());
        progressChart.getData().setAll(List.of(series));
        chartContent.getChildren().setAll(progressChart);
    }

    private void addProgressPoint(
            XYChart.Series<String, Number> series,
            String category,
            double percentage) {
        XYChart.Data<String, Number> point = new XYChart.Data<>(
                category,
                clampPercentage(percentage)
        );
        point.nodeProperty().addListener((observable, oldNode, node) -> {
            if (node != null) {
                Tooltip.install(
                        node,
                        new Tooltip(
                                category + ": " + formatPercent(percentage)
                        )
                );
            }
        });
        series.getData().add(point);
    }

    private void loadStudentSkills() {
        if (skillsRequestInProgress) {
            return;
        }
        skillsRequestInProgress = true;
        updateRefreshButton();
        overviewSkillsStatus.setText("Loading your tracked skills...");
        fullSkillsStatus.setText("Loading your tracked skills...");
        overviewSkillsStatus.getStyleClass().remove(
                "my-progress-message-error"
        );
        fullSkillsStatus.getStyleClass().remove(
                "my-progress-message-error"
        );
        skillsRetryButton.setVisible(false);
        skillsRetryButton.setManaged(false);
        fullSkillsRetryButton.setVisible(false);
        fullSkillsRetryButton.setManaged(false);
        studentProfileApi.getStudentSkills()
                .whenComplete((skills, error) -> Platform.runLater(() -> {
                    skillsRequestInProgress = false;
                    updateRefreshButton();
                    if (error != null) {
                        String message = studentSkillsErrorMessage(error);
                        showSkillsError(message);
                        return;
                    }
                    if (skills == null) {
                        showSkillsError(
                                "The server returned an invalid skills response."
                        );
                        return;
                    }
                    renderSkills(skills);
                }));
    }

    private void renderSkills(List<StudentSkill> skills) {
        List<StudentSkill> orderedSkills =
                MyProgressSupport.orderedSkills(skills);
        skillsRetryButton.setVisible(false);
        skillsRetryButton.setManaged(false);
        fullSkillsRetryButton.setVisible(false);
        fullSkillsRetryButton.setManaged(false);
        overviewSkillList.getChildren().clear();
        fullSkillList.getChildren().clear();
        overviewSkillsStatus.getStyleClass().remove(
                "my-progress-message-error"
        );
        fullSkillsStatus.getStyleClass().remove(
                "my-progress-message-error"
        );

        if (orderedSkills.isEmpty()) {
            Label overviewEmpty = emptyMessage(
                    "No tracked skills are available yet."
            );
            Label fullEmpty = emptyMessage(
                    "No skills have been added to your student profile yet."
            );
            overviewSkillList.getChildren().add(overviewEmpty);
            fullSkillList.getChildren().add(fullEmpty);
            overviewSkillsStatus.setText("");
            fullSkillsStatus.setText("");
            return;
        }

        overviewSkillsStatus.setText("");
        fullSkillsStatus.setText(
                orderedSkills.size() + " tracked skill(s), ordered by recorded proficiency."
        );
        orderedSkills.stream()
                .limit(3)
                .map(skill -> skillRow(skill, false))
                .forEach(overviewSkillList.getChildren()::add);
        orderedSkills.stream()
                .map(skill -> skillRow(skill, true))
                .forEach(fullSkillList.getChildren()::add);
    }

    private void showSkillsError(String message) {
        overviewSkillsStatus.setText("Could not load skills. " + message);
        overviewSkillsStatus.getStyleClass().add(
                "my-progress-message-error"
        );
        fullSkillsStatus.setText("Could not load skills. " + message);
        fullSkillsStatus.getStyleClass().add(
                "my-progress-message-error"
        );
        overviewSkillList.getChildren().setAll(
                emptyMessage("Skills are unavailable.")
        );
        fullSkillList.getChildren().setAll(
                emptyMessage("Skills are unavailable.")
        );
        skillsRetryButton.setVisible(true);
        skillsRetryButton.setManaged(true);
        fullSkillsRetryButton.setVisible(true);
        fullSkillsRetryButton.setManaged(true);
    }

    private VBox skillRow(StudentSkill skill, boolean details) {
        Label name = new Label(displayOr(skill.skillName(), "Unnamed skill"));
        name.setWrapText(true);
        name.getStyleClass().add("my-progress-skill-name");

        Label proficiency = new Label(
                MyProgressSupport.displayProficiency(skill.proficiency())
        );
        proficiency.getStyleClass().addAll(
                "my-progress-skill-badge",
                proficiencyStyle(skill.proficiency())
        );
        Label learningStatus = new Label(
                MyProgressSupport.displayLearningStatus(
                        skill.learningStatus()
                )
        );
        learningStatus.getStyleClass().add(
                "my-progress-skill-status"
        );
        HBox badges = new HBox(8, proficiency, learningStatus);
        badges.setAlignment(Pos.CENTER_LEFT);

        List<javafx.scene.Node> rowChildren = new ArrayList<>();
        rowChildren.add(name);
        if (details && skill.skillCategory() != null
                && !skill.skillCategory().isBlank()) {
            Label category = new Label(skill.skillCategory());
            category.getStyleClass().add("my-progress-skill-category");
            rowChildren.add(category);
        }
        rowChildren.add(badges);
        VBox row = new VBox(7);
        row.getChildren().setAll(rowChildren);
        row.getStyleClass().add("my-progress-skill-row");
        return row;
    }

    private String proficiencyStyle(String proficiency) {
        return switch (proficiency == null
                ? ""
                : proficiency.trim().toUpperCase(Locale.ROOT)) {
            case "ADVANCED" -> "my-progress-skill-advanced";
            case "INTERMEDIATE" -> "my-progress-skill-intermediate";
            case "BEGINNER" -> "my-progress-skill-beginner";
            default -> "my-progress-skill-unrated";
        };
    }

    private Label emptyMessage(String message) {
        Label label = new Label(message);
        label.setWrapText(true);
        label.getStyleClass().add("my-progress-empty-message");
        return label;
    }

    private void showChartMessage(String message, boolean error) {
        Label label = emptyMessage(message);
        chartRetryButton.setVisible(error);
        chartRetryButton.setManaged(error);
        VBox state = new VBox(12, label, chartRetryButton);
        state.setAlignment(Pos.CENTER);
        state.getStyleClass().add("my-progress-chart-empty-state");
        chartContent.getChildren().setAll(state);
    }

    private void updateRefreshButton() {
        boolean busy = summaryRequestInProgress
                || chartRequestInProgress
                || skillsRequestInProgress;
        refreshButton.setDisable(busy);
        refreshButton.setText(busy ? "Refreshing..." : "Refresh");
    }

    private String studentSkillsErrorMessage(Throwable error) {
        Throwable cause = rootCause(error);
        String message = cause.getMessage();
        if (message != null && message.contains("HTTP 401")) {
            return "Your session has expired. Please sign in again.";
        }
        if (message != null && message.contains("HTTP 403")) {
            return "You do not have permission to view these skills.";
        }
        return message == null
                ? "Check the backend connection and retry."
                : message;
    }

    private Throwable rootCause(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause;
    }

    private String displayOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String formatPercent(double percentage) {
        return String.format(Locale.ROOT, "%.0f%%", percentage);
    }

    private double clampPercentage(double percentage) {
        return Math.max(0, Math.min(100, percentage));
    }
}
