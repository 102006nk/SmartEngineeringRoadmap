package com.smartengineering.desktop;

import com.fasterxml.jackson.databind.JsonNode;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.model.StudySchedule;
import com.smartengineering.desktop.service.DashboardApiService;
import com.smartengineering.desktop.service.AuthenticationApiService;
import com.smartengineering.desktop.service.GoogleOAuthFlow;
import com.smartengineering.desktop.service.GitHubOAuthFlow;
import com.smartengineering.desktop.navigation.SidebarNavigation;
import com.smartengineering.desktop.screens.CareerExplorationView;
import com.smartengineering.desktop.screens.LearningResourcesView;
import com.smartengineering.desktop.screens.LearningRoadmapView;
import com.smartengineering.desktop.screens.MyProgressView;
import com.smartengineering.desktop.screens.StudentProfileView;
import com.smartengineering.desktop.screens.StudyScheduleView;
import com.smartengineering.desktop.screens.StudyTasksView;
import com.smartengineering.desktop.service.StudyScheduleApiService;
import com.smartengineering.desktop.service.StudyTaskApiService;
import com.smartengineering.desktop.service.StudyTaskApiService.StudyTask;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

import java.net.URI;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

public class DashboardView {

    private static final Logger LOGGER =
            Logger.getLogger(DashboardView.class.getName());
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEE, MMM d");
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private final BorderPane root;
    private final BorderPane workspace = new BorderPane();
    private final DashboardApiService apiClient;
    private final AuthenticationApiService authService =
            new AuthenticationApiService();
    private final GoogleOAuthFlow googleOAuthFlow = new GoogleOAuthFlow();
    private final GitHubOAuthFlow gitHubOAuthFlow = new GitHubOAuthFlow();
    private final StudyTaskApiService taskApi;
    private final StudyScheduleApiService scheduleApi;
    private final AuthSession session;
    private final SidebarNavigation sidebarNavigation;
    private final ScrollPane dashboardContent;

    private final Label roadmapValue = new Label("Loading...");
    private final Label completedRoadmapValue = new Label("Loading...");
    private final Label taskValue = new Label("Loading...");
    private final Label completedValue = new Label("Loading...");
    private final Label pendingTaskValue = new Label("Loading...");
    private final Label resourceValue = new Label("Loading...");
    private final Label completedResourceValue = new Label("Loading...");
    private final Label progressValue = new Label("Loading...");
    private final Label overallProgressLabel = new Label("Loading...");
    private final ProgressBar overallProgress = new ProgressBar(0);
    private final ProgressBar roadmapProgress = new ProgressBar(0);
    private final ProgressBar taskProgress = new ProgressBar(0);
    private final ProgressBar resourceProgress = new ProgressBar(0);
    private final Label roadmapPercentage = new Label("—");
    private final Label taskPercentage = new Label("—");
    private final Label resourcePercentage = new Label("—");

    private final Label statusLabel = new Label("Loading dashboard statistics...");
    private final Label upcomingTaskStatus =
            new Label("Loading upcoming tasks...");
    private final Label scheduleStatus =
            new Label("Loading today's schedule...");
    private final Label gmailStatus = new Label("Checking Gmail...");
    private final Button gmailButton = new Button("Connect Gmail");
    private final Label githubStatus = new Label("Checking GitHub...");
    private final Button githubButton = new Button("Connect GitHub");
    private final VBox upcomingTaskRows = new VBox(9);
    private final VBox todayScheduleRows = new VBox(9);
    private final ProgressIndicator loadingIndicator = new ProgressIndicator();
    private final ProgressIndicator tasksLoadingIndicator =
            new ProgressIndicator();
    private final ProgressIndicator scheduleLoadingIndicator =
            new ProgressIndicator();
    private final Button retryButton = new Button("Retry");
    private final Button tasksRetryButton = new Button("Retry");
    private final Button scheduleRetryButton = new Button("Retry");
    private boolean dashboardRequestInProgress;
    private boolean tasksRequestInProgress;
    private boolean scheduleRequestInProgress;

    public DashboardView(AuthSession session, Runnable onLogout) {
        this.session = java.util.Objects.requireNonNull(session);
        root = new BorderPane();
        root.getStyleClass().add("app-root");
        apiClient = new DashboardApiService(session);
        taskApi = new StudyTaskApiService(session);
        scheduleApi = new StudyScheduleApiService(session);
        retryButton.setOnAction(event -> loadDashboard());
        tasksRetryButton.setOnAction(event -> loadUpcomingTasks());
        scheduleRetryButton.setOnAction(event -> loadTodaySchedule());
        configureRetryButton(retryButton);
        configureRetryButton(tasksRetryButton);
        configureRetryButton(scheduleRetryButton);
        configureLoadingIndicator(loadingIndicator);
        configureLoadingIndicator(tasksLoadingIndicator);
        configureLoadingIndicator(scheduleLoadingIndicator);

        sidebarNavigation = new SidebarNavigation(
                this::navigateTo,
                session.name(),
                onLogout
        );
        root.setLeft(sidebarNavigation);
        workspace.getStyleClass().add("main-area");
        workspace.setTop(createTopbar());
        dashboardContent = createDashboardContent();
        workspace.setCenter(dashboardContent);
        root.setCenter(workspace);

        loadDashboard();
        loadGmailStatus();
        loadGitHubStatus();
    }

    public Parent getView() {
        return root;
    }

    private void navigateTo(SidebarNavigation.Screen screen) {
        sidebarNavigation.selectScreen(screen);
        Parent content;

        switch (screen) {
            case DASHBOARD:
                content = dashboardContent;
                loadDashboard();
                break;
            case STUDENT_PROFILE:
                content = new StudentProfileView(
                        session,
                        this::loadDashboard
                ).getView();
                break;
            case CAREER_EXPLORATION:
                content = new CareerExplorationView(session).getView();
                break;
            case LEARNING_ROADMAP:
                content = new LearningRoadmapView(session).getView();
                break;
            case STUDY_TASKS:
                content = new StudyTasksView(
                        session,
                        this::loadDashboard
                ).getView();
                break;
            case LEARNING_RESOURCES:
                content = new LearningResourcesView(
                        session,
                        this::loadDashboard
                ).getView();
                break;
            case STUDY_SCHEDULE:
                content = new StudyScheduleView(
                        session,
                        this::loadDashboard
                ).getView();
                break;
            case MY_PROGRESS:
                content = new MyProgressView(apiClient).getView();
                break;
            default:
                throw new IllegalArgumentException(
                        "Unsupported screen: " + screen
                );
        }

        workspace.setCenter(content);
    }

    private HBox createTopbar() {
        Label eyebrow = new Label("STUDENT WORKSPACE");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("Plan with purpose. Learn with direction.");
        title.getStyleClass().add("topbar-title");
        VBox heading = new VBox(4, eyebrow, title);

        HBox user = createUserBadge();
        gmailStatus.getStyleClass().add("body-muted");
        gmailButton.getStyleClass().add("secondary-button");
        gmailButton.setOnAction(event -> toggleGmailConnection());
        VBox gmailControl = new VBox(4, gmailStatus, gmailButton);
        gmailControl.setAlignment(Pos.CENTER_RIGHT);
        githubStatus.getStyleClass().add("body-muted");
        githubButton.getStyleClass().add("secondary-button");
        githubButton.setOnAction(event -> toggleGitHubConnection());
        VBox githubControl = new VBox(4, githubStatus, githubButton);
        githubControl.setAlignment(Pos.CENTER_RIGHT);
        HBox topbar = new HBox(18, heading, githubControl, gmailControl, user);
        topbar.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(heading, Priority.ALWAYS);
        topbar.getStyleClass().add("topbar");
        return topbar;
    }

    private HBox createUserBadge() {
        Label name = new Label(session.name());
        name.getStyleClass().add("topbar-title");
        Label email = new Label(session.email());
        email.getStyleClass().add("body-muted");
        VBox identity = new VBox(2, name, email);
        HBox badge = new HBox(8, identity);
        badge.setAlignment(Pos.CENTER_LEFT);
        badge.getStyleClass().add("user-pill");
        ImageView avatar = createAvatarImage();
        if (avatar != null) {
            badge.getChildren().add(0, avatar);
        }
        return badge;
    }

    private ImageView createAvatarImage() {
        String avatarUrl = session.avatarUrl();
        if (avatarUrl == null || avatarUrl.isBlank()) {
            return null;
        }
        try {
            URI uri = URI.create(avatarUrl);
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || host == null
                    || !(host.equals("googleusercontent.com")
                    || host.endsWith(".googleusercontent.com")
                    || host.equals("avatars.githubusercontent.com"))
                    || uri.getRawUserInfo() != null
                    || uri.getRawFragment() != null) {
                LOGGER.warning("Ignoring a profile image from an untrusted URL.");
                return null;
            }
            ImageView imageView = new ImageView(
                    new Image(avatarUrl, 34, 34, true, true, true));
            imageView.setFitWidth(34);
            imageView.setFitHeight(34);
            imageView.setClip(new Circle(17, 17, 17));
            return imageView;
        } catch (IllegalArgumentException exception) {
            LOGGER.warning("Ignoring a malformed profile image URL.");
            return null;
        }
    }

    private void loadGmailStatus() {
        authService.gmailConnectionStatus(session).whenComplete((status, error) ->
                Platform.runLater(() -> {
                    if (error != null) {
                        gmailStatus.setText("Gmail status unavailable");
                        gmailButton.setDisable(true);
                        return;
                    }
                    gmailButton.setDisable(false);
                    setGmailConnected(status.connected(), status.email());
                    bringWindowToFront();
                }));
    }

    private void toggleGmailConnection() {
        gmailButton.setDisable(true);
        gmailStatus.setText("Updating Gmail connection...");
        if ("Disconnect Gmail".equals(gmailButton.getText())) {
            authService.disconnectGmail(session).whenComplete((ignored, error) ->
                    Platform.runLater(() -> {
                        gmailButton.setDisable(false);
                        if (error != null) {
                            showGmailError(error);
                            loadGmailStatus();
                            return;
                        }
                        setGmailConnected(false, null);
                    }));
            return;
        }

        googleOAuthFlow.connectGmail(authService, session)
                .whenComplete((status, error) -> Platform.runLater(() -> {
                    gmailButton.setDisable(false);
                    if (error != null) {
                        if (!(rootCause(error) instanceof
                                GoogleOAuthFlow.GoogleSignInCancelledException)) {
                            showGmailError(error);
                        }
                        loadGmailStatus();
                        return;
                    }
                    setGmailConnected(status.connected(), status.email());
                    bringWindowToFront();
                }));
    }

    private void setGmailConnected(boolean connected, String email) {
        gmailButton.setText(connected ? "Disconnect Gmail" : "Connect Gmail");
        gmailStatus.setText(connected
                ? "Gmail connected: " + email
                : "Gmail not connected");
    }

    private void showGmailError(Throwable error) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Gmail connection failed");
        alert.setHeaderText(null);
        Throwable cause = rootCause(error);
        alert.setContentText(cause.getMessage() == null
                ? "Gmail could not be connected. Check the backend connection and try again."
                : cause.getMessage());
        alert.show();
    }

    private void loadGitHubStatus() {
        authService.githubConnectionStatus(session)
                .whenComplete((status, error) -> Platform.runLater(() -> {
                    if (error != null) {
                        githubStatus.setText("GitHub status unavailable");
                        githubButton.setDisable(true);
                        return;
                    }
                    githubButton.setDisable(false);
                    setGitHubConnected(status.connected(), status.login());
                    bringWindowToFront();
                }));
    }

    private void toggleGitHubConnection() {
        githubButton.setDisable(true);
        githubStatus.setText("Updating GitHub connection...");
        if ("Disconnect GitHub".equals(githubButton.getText())) {
            authService.disconnectGitHub(session)
                    .whenComplete((ignored, error) -> Platform.runLater(() -> {
                        githubButton.setDisable(false);
                        if (error != null) {
                            showGitHubError(error);
                            loadGitHubStatus();
                            return;
                        }
                        setGitHubConnected(false, null);
                    }));
            return;
        }

        gitHubOAuthFlow.connect(authService, session)
                .whenComplete((status, error) -> Platform.runLater(() -> {
                    githubButton.setDisable(false);
                    if (error != null) {
                        if (!(rootCause(error) instanceof
                                GitHubOAuthFlow.GitHubSignInCancelledException)) {
                            showGitHubError(error);
                        }
                        loadGitHubStatus();
                        return;
                    }
                    setGitHubConnected(status.connected(), status.login());
                }));
    }

    private void setGitHubConnected(boolean connected, String login) {
        githubButton.setText(connected ? "Disconnect GitHub" : "Connect GitHub");
        githubStatus.setText(connected
                ? "GitHub connected: " + login
                : "GitHub not connected");
    }

    private void showGitHubError(Throwable error) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("GitHub connection failed");
        alert.setHeaderText(null);
        Throwable cause = rootCause(error);
        alert.setContentText(cause.getMessage() == null
                ? "GitHub could not be connected. Check the backend connection and try again."
                : cause.getMessage());
        alert.show();
    }

    private void bringWindowToFront() {
        if (root.getScene() != null
                && root.getScene().getWindow()
                        instanceof javafx.stage.Stage stage) {
            stage.toFront();
            stage.requestFocus();
        }
    }

    private static Throwable rootCause(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && cause != cause.getCause()) {
            cause = cause.getCause();
        }
        return cause;
    }

    private ScrollPane createDashboardContent() {
        VBox content = new VBox(20);
        content.setPadding(new Insets(26, 30, 34, 30));
        content.getStyleClass().addAll("page-content", "dashboard-content");

        Label welcome = new Label("Welcome back");
        welcome.getStyleClass().add("welcome-title");

        Label description = new Label(
                "Plan your learning, manage your time and track your progress."
        );

        description.getStyleClass().add("welcome-subtitle");

        VBox heading = new VBox(8, welcome, description);
        heading.getStyleClass().add("dashboard-heading");

        FlowPane cards = new FlowPane();
        cards.setHgap(14);
        cards.setVgap(14);
        cards.setAlignment(Pos.TOP_LEFT);
        cards.getStyleClass().add("dashboard-stat-grid");
        cards.getChildren().addAll(
                createCard("↗", "Total roadmaps", roadmapValue,
                        "Learning paths in your plan", "mint"),
                createCard("✓", "Completed roadmaps", completedRoadmapValue,
                        "Learning paths finished", "blue"),
                createCard("▣", "Total tasks", taskValue,
                        "Tasks in your study plan", "violet"),
                createCard("✓", "Completed tasks", completedValue,
                        "Tasks finished", "mint"),
                createCard("◷", "Pending tasks", pendingTaskValue,
                        "Tasks still to complete", "amber"),
                createCard("▤", "Total resources", resourceValue,
                        "Resources in your learning plan", "blue"),
                createCard("✓", "Completed resources", completedResourceValue,
                        "Resources completed", "mint"),
                createCard("◉", "Overall progress", progressValue,
                        "Across your learning plan", "violet")
        );

        VBox progressBox = createProgressPanel();
        FlowPane activityPanels = new FlowPane();
        activityPanels.setHgap(16);
        activityPanels.setVgap(16);
        activityPanels.setAlignment(Pos.TOP_LEFT);
        activityPanels.getStyleClass().add("dashboard-activity-grid");
        activityPanels.getChildren().addAll(
                createUpcomingTasksPanel(),
                createTodaySchedulePanel()
        );

        content.getChildren().addAll(
                heading,
                cards,
                progressBox,
                activityPanels
        );

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("dashboard-scroll");
        return scrollPane;
    }

    private VBox createCard(
            String iconText,
            String title,
            Label valueLabel,
            String description,
            String accent) {
        VBox card = new VBox(11);
        card.setPadding(new Insets(17));
        card.setMinWidth(190);
        card.setPrefWidth(215);
        card.setMaxWidth(250);
        card.setMinHeight(132);
        card.setPrefHeight(132);
        card.getStyleClass().addAll("surface-card", "dashboard-stat-card");

        Label icon = new Label(iconText);
        icon.getStyleClass().addAll("dashboard-stat-icon",
                "dashboard-stat-icon-" + accent);
        Label titleLabel = new Label(title);
        titleLabel.setWrapText(true);
        titleLabel.getStyleClass().add("stat-label");
        valueLabel.getStyleClass().add("stat-value");
        Label descriptionLabel = new Label(description);
        descriptionLabel.setWrapText(true);
        descriptionLabel.getStyleClass().add("stat-note");

        HBox titleRow = new HBox(10, icon, titleLabel);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().addAll(titleRow, valueLabel, descriptionLabel);

        return card;
    }

    private VBox createProgressPanel() {
        VBox panel = new VBox(16);
        panel.setPadding(new Insets(21));
        panel.getStyleClass().addAll("surface-card", "dashboard-progress-panel");

        Label title = new Label("Progress at a glance");
        title.getStyleClass().add("card-title");
        overallProgressLabel.getStyleClass().add("dashboard-overall-value");

        HBox heading = new HBox(12, title, overallProgressLabel);
        heading.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(title, Priority.ALWAYS);

        overallProgress.setMaxWidth(Double.MAX_VALUE);
        overallProgress.setPrefHeight(12);
        overallProgress.getStyleClass().add("dashboard-progress-overall");

        HBox summaryStatus = new HBox(
                10,
                loadingIndicator,
                statusLabel,
                retryButton
        );
        summaryStatus.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);

        panel.getChildren().addAll(
                heading,
                overallProgress,
                createProgressRow("Roadmaps", roadmapProgress,
                        roadmapPercentage, "dashboard-progress-roadmap"),
                createProgressRow("Tasks", taskProgress,
                        taskPercentage, "dashboard-progress-tasks"),
                createProgressRow("Resources", resourceProgress,
                        resourcePercentage, "dashboard-progress-resources"),
                summaryStatus
        );
        return panel;
    }

    private HBox createProgressRow(
            String title,
            ProgressBar progressBar,
            Label percentage,
            String styleClass) {
        Label name = new Label(title);
        name.getStyleClass().add("dashboard-progress-name");
        percentage.getStyleClass().add("dashboard-progress-percent");
        progressBar.setMaxWidth(Double.MAX_VALUE);
        progressBar.setPrefHeight(9);
        progressBar.getStyleClass().addAll(
                "dashboard-progress-bar",
                styleClass
        );

        HBox row = new HBox(12, name, progressBar, percentage);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(progressBar, Priority.ALWAYS);
        return row;
    }

    private VBox createUpcomingTasksPanel() {
        VBox panel = createActivityPanel();
        Label title = new Label("Upcoming study tasks");
        title.getStyleClass().add("card-title");

        Button viewTasksButton = new Button("View all");
        viewTasksButton.getStyleClass().add("text-button");
        viewTasksButton.setOnAction(event ->
                navigateTo(SidebarNavigation.Screen.STUDY_TASKS)
        );

        HBox heading = new HBox(10, title, viewTasksButton);
        heading.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(title, Priority.ALWAYS);

        upcomingTaskStatus.setWrapText(true);
        upcomingTaskStatus.getStyleClass().addAll(
                "body-muted",
                "dashboard-section-status"
        );
        upcomingTaskRows.getChildren().setAll(
                createEmptyState("Loading your upcoming tasks...")
        );

        HBox statusRow = new HBox(
                9,
                tasksLoadingIndicator,
                upcomingTaskStatus,
                tasksRetryButton
        );
        statusRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(upcomingTaskStatus, Priority.ALWAYS);
        panel.getChildren().addAll(heading, statusRow, upcomingTaskRows);
        return panel;
    }

    private VBox createTodaySchedulePanel() {
        VBox panel = createActivityPanel();
        Label title = new Label("Today's schedule");
        title.getStyleClass().add("card-title");

        scheduleStatus.setWrapText(true);
        scheduleStatus.getStyleClass().addAll(
                "body-muted",
                "dashboard-section-status"
        );
        todayScheduleRows.getChildren().setAll(
                createEmptyState("Loading today's schedule...")
        );

        HBox heading = new HBox(10, title, scheduleRetryButton);
        heading.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(title, Priority.ALWAYS);

        HBox statusRow = new HBox(
                9,
                scheduleLoadingIndicator,
                scheduleStatus
        );
        statusRow.setAlignment(Pos.CENTER_LEFT);
        panel.getChildren().addAll(heading, statusRow, todayScheduleRows);
        return panel;
    }

    private VBox createActivityPanel() {
        VBox panel = new VBox(14);
        panel.setPadding(new Insets(20));
        panel.setMinWidth(320);
        panel.setPrefWidth(440);
        panel.setMaxWidth(470);
        panel.getStyleClass().addAll(
                "surface-card",
                "dashboard-activity-panel"
        );
        return panel;
    }

    private Label createEmptyState(String text) {
        Label emptyState = new Label(text);
        emptyState.setWrapText(true);
        emptyState.getStyleClass().add("dashboard-empty-state");
        return emptyState;
    }

    private HBox createActivityRow(
            String title,
            String detail,
            String status) {
        Label name = new Label(title);
        name.setWrapText(true);
        name.getStyleClass().add("dashboard-activity-title");

        Label description = new Label(detail);
        description.setWrapText(true);
        description.getStyleClass().add("dashboard-activity-detail");

        VBox text = new VBox(4, name, description);
        HBox.setHgrow(text, Priority.ALWAYS);

        Label statusLabel = new Label(displayStatus(status));
        statusLabel.getStyleClass().addAll(
                "dashboard-status-pill",
                statusStyleClass(status)
        );

        HBox row = new HBox(12, text, statusLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("dashboard-activity-row");
        return row;
    }

    private String displayStatus(String status) {
        return status == null || status.isBlank()
                ? "Unknown"
                : status.replace('_', ' ');
    }

    private String statusStyleClass(String status) {
        String normalized = status == null
                ? ""
                : status.toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "COMPLETED" -> "dashboard-status-completed";
            case "IN_PROGRESS" -> "dashboard-status-in-progress";
            case "PENDING" -> "dashboard-status-pending";
            default -> "dashboard-status-neutral";
        };
    }

    private void configureRetryButton(Button button) {
        button.getStyleClass().add("secondary-button");
        button.setVisible(false);
        button.setManaged(false);
    }

    private void configureLoadingIndicator(ProgressIndicator indicator) {
        indicator.setMaxSize(18, 18);
        indicator.setVisible(false);
        indicator.setManaged(false);
    }

    private void loadDashboard() {
        loadDashboardSummary();
        loadUpcomingTasks();
        loadTodaySchedule();
    }

    private void loadDashboardSummary() {
        if (dashboardRequestInProgress) {
            return;
        }
        dashboardRequestInProgress = true;
        loadingIndicator.setVisible(true);
        loadingIndicator.setManaged(true);
        retryButton.setVisible(false);
        retryButton.setManaged(false);
        statusLabel.setText("Loading dashboard statistics...");
        setStatusStyle(statusLabel, "dashboard-status-muted");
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

    private void loadUpcomingTasks() {
        if (tasksRequestInProgress) {
            return;
        }
        tasksRequestInProgress = true;
        setLoading(tasksLoadingIndicator, true);
        tasksRetryButton.setVisible(false);
        tasksRetryButton.setManaged(false);
        upcomingTaskStatus.setText("Loading upcoming tasks...");
        setStatusStyle(upcomingTaskStatus, "dashboard-status-muted");
        taskApi.getTasks().whenComplete((tasks, error) ->
                Platform.runLater(() -> {
                    tasksRequestInProgress = false;
                    setLoading(tasksLoadingIndicator, false);
                    if (error != null) {
                        upcomingTaskRows.getChildren().setAll(
                                createEmptyState("Upcoming tasks are unavailable.")
                        );
                        upcomingTaskStatus.setText(
                                "Could not load upcoming tasks. " +
                                        errorMessage(error)
                        );
                        setStatusStyle(
                                upcomingTaskStatus,
                                "dashboard-status-error"
                        );
                        tasksRetryButton.setVisible(true);
                        tasksRetryButton.setManaged(true);
                        return;
                    }
                    updateUpcomingTasks(tasks);
                })
        );
    }

    private void updateUpcomingTasks(List<StudyTask> tasks) {
        LocalDate today = LocalDate.now();
        List<StudyTask> upcoming = tasks.stream()
                .filter(task -> task.scheduledDate() != null
                        && !task.scheduledDate().isBefore(today)
                        && !"COMPLETED".equalsIgnoreCase(task.status()))
                .sorted(Comparator.comparing(StudyTask::scheduledDate)
                        .thenComparing(
                                StudyTask::startTime,
                                Comparator.nullsLast(Comparator.naturalOrder())
                        ))
                .limit(5)
                .toList();

        if (upcoming.isEmpty()) {
            upcomingTaskRows.getChildren().setAll(
                    createEmptyState(
                            "No upcoming study tasks. Schedule a task to see it here."
                    )
            );
            upcomingTaskStatus.setText("Your upcoming tasks are up to date.");
            setStatusStyle(upcomingTaskStatus, "dashboard-status-muted");
            return;
        }

        upcomingTaskRows.getChildren().setAll(upcoming.stream()
                .map(task -> createActivityRow(
                        displayOr(task.taskTitle(), "Untitled task"),
                        formatTaskSchedule(task),
                        task.status()
                ))
                .toList());
        upcomingTaskStatus.setText(
                upcoming.size() + " upcoming task(s)"
        );
        setStatusStyle(upcomingTaskStatus, "dashboard-status-muted");
    }

    private String formatTaskSchedule(StudyTask task) {
        String detail = DATE_FORMAT.format(task.scheduledDate());
        if (task.startTime() != null) {
            detail += " · " + TIME_FORMAT.format(task.startTime());
        }
        return detail;
    }

    private void loadTodaySchedule() {
        if (scheduleRequestInProgress) {
            return;
        }
        scheduleRequestInProgress = true;
        setLoading(scheduleLoadingIndicator, true);
        scheduleRetryButton.setVisible(false);
        scheduleRetryButton.setManaged(false);
        scheduleStatus.setText("Loading today's schedule...");
        setStatusStyle(scheduleStatus, "dashboard-status-muted");
        scheduleApi.getSchedulesForDate(LocalDate.now())
                .whenComplete((schedules, error) ->
                        Platform.runLater(() -> {
                            scheduleRequestInProgress = false;
                            setLoading(scheduleLoadingIndicator, false);
                            if (error != null) {
                                todayScheduleRows.getChildren().setAll(
                                        createEmptyState(
                                                "Today's schedule is unavailable."
                                        )
                                );
                                scheduleStatus.setText(
                                        "Could not load today's schedule. " +
                                                errorMessage(error)
                                );
                                setStatusStyle(
                                        scheduleStatus,
                                        "dashboard-status-error"
                                );
                                scheduleRetryButton.setVisible(true);
                                scheduleRetryButton.setManaged(true);
                                return;
                            }
                            updateTodaySchedule(schedules);
                        })
                );
    }

    private void updateTodaySchedule(List<StudySchedule> schedules) {
        List<StudySchedule> today = schedules.stream()
                .sorted(Comparator.comparing(
                        StudySchedule::startTime,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ))
                .toList();

        if (today.isEmpty()) {
            todayScheduleRows.getChildren().setAll(
                    createEmptyState(
                            "No study sessions are scheduled for today."
                    )
            );
            scheduleStatus.setText("Your schedule is clear today.");
            setStatusStyle(scheduleStatus, "dashboard-status-muted");
            return;
        }

        todayScheduleRows.getChildren().setAll(today.stream()
                .map(schedule -> createActivityRow(
                        displayOr(schedule.title(), "Untitled session"),
                        formatScheduleTime(schedule),
                        schedule.status()
                ))
                .toList());
        scheduleStatus.setText(today.size() + " session(s) today");
        setStatusStyle(scheduleStatus, "dashboard-status-muted");
    }

    private String formatScheduleTime(StudySchedule schedule) {
        String detail = schedule.studyDate() == null
                ? "Today"
                : DATE_FORMAT.format(schedule.studyDate());
        if (schedule.startTime() == null) {
            return detail;
        }
        detail += " · " + TIME_FORMAT.format(schedule.startTime());
        if (schedule.endTime() != null) {
            detail += " – " + TIME_FORMAT.format(schedule.endTime());
        }
        return detail;
    }

    private void setLoading(
            ProgressIndicator indicator,
            boolean loading) {
        indicator.setVisible(loading);
        indicator.setManaged(loading);
    }

    private void setStatusStyle(Label label, String styleClass) {
        label.getStyleClass().removeAll(
                "dashboard-status-muted",
                "dashboard-status-error",
                "dashboard-status-success"
        );
        label.getStyleClass().add(styleClass);
    }

    private String errorMessage(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null || cause.getMessage().isBlank()
                ? "Check the backend connection and retry."
                : cause.getMessage();
    }

    private void showDashboardError(String message) {
        roadmapValue.setText("Unavailable");
        completedRoadmapValue.setText("Unavailable");
        taskValue.setText("Unavailable");
        completedValue.setText("Unavailable");
        pendingTaskValue.setText("Unavailable");
        resourceValue.setText("Unavailable");
        completedResourceValue.setText("Unavailable");
        progressValue.setText("Unavailable");
        overallProgressLabel.setText("Unavailable");
        overallProgress.setProgress(0);
        roadmapProgress.setProgress(0);
        taskProgress.setProgress(0);
        resourceProgress.setProgress(0);
        roadmapPercentage.setText("Unavailable");
        taskPercentage.setText("Unavailable");
        resourcePercentage.setText("Unavailable");
        statusLabel.setText(message);
        setStatusStyle(statusLabel, "dashboard-status-error");
        retryButton.setDisable(false);
        retryButton.setVisible(true);
        retryButton.setManaged(true);
    }

    private void updateDashboard(JsonNode data) {
        int totalRoadmaps =
                data.path("totalRoadmaps").asInt(0);
        int completedRoadmaps =
                data.path("completedRoadmaps").asInt(0);

        int totalTasks =
                data.path("totalTasks").asInt(0);

        int completedTasks =
                data.path("completedTasks").asInt(0);
        int pendingTasks =
                data.path("pendingTasks").asInt(0);

        int totalResources =
                data.path("totalResources").asInt(0);
        int completedResources =
                data.path("completedResources").asInt(0);

        double progress = Math.max(
                0,
                Math.min(100, data.path("overallProgress").asDouble(0))
        );

        roadmapValue.setText(String.valueOf(totalRoadmaps));
        completedRoadmapValue.setText(String.valueOf(completedRoadmaps));
        taskValue.setText(String.valueOf(totalTasks));
        completedValue.setText(String.valueOf(completedTasks));
        pendingTaskValue.setText(String.valueOf(pendingTasks));
        resourceValue.setText(String.valueOf(totalResources));
        completedResourceValue.setText(String.valueOf(completedResources));

        String overallPercent = String.format(Locale.ROOT, "%.1f%%", progress);
        progressValue.setText(overallPercent);
        overallProgressLabel.setText(overallPercent);
        overallProgress.setProgress(progress / 100.0);
        updateProgressMetric(
                roadmapProgress,
                roadmapPercentage,
                completedRoadmaps,
                totalRoadmaps
        );
        updateProgressMetric(
                taskProgress,
                taskPercentage,
                completedTasks,
                totalTasks
        );
        updateProgressMetric(
                resourceProgress,
                resourcePercentage,
                completedResources,
                totalResources
        );

        int todaySchedules =
                data.path("todayScheduleCount").asInt(0);
        int upcomingSchedules =
                data.path("upcomingScheduleCount").asInt(0);
        int completedSchedules =
                data.path("completedScheduleCount").asInt(0);

        boolean noDashboardData = totalRoadmaps == 0
                && totalTasks == 0
                && totalResources == 0
                && completedRoadmaps == 0
                && completedTasks == 0
                && pendingTasks == 0
                && completedResources == 0
                && todaySchedules == 0
                && upcomingSchedules == 0
                && completedSchedules == 0;
        statusLabel.setText(
                noDashboardData
                        ? "Your dashboard is ready. Start by exploring a roadmap."
                        : "Your dashboard statistics are up to date."
        );
        setStatusStyle(
                statusLabel,
                noDashboardData
                        ? "dashboard-status-muted"
                        : "dashboard-status-success"
        );
    }

    private void updateProgressMetric(
            ProgressBar progressBar,
            Label percentageLabel,
            int completed,
            int total) {
        double ratio = total <= 0
                ? 0
                : Math.max(0, Math.min(1, (double) completed / total));
        progressBar.setProgress(ratio);
        percentageLabel.setText(
                String.format(Locale.ROOT, "%.0f%%", ratio * 100)
        );
    }

    private String displayOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}