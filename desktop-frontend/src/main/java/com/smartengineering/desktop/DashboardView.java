package com.smartengineering.desktop;

import com.fasterxml.jackson.databind.JsonNode;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.model.SkillNavigationContext;
import com.smartengineering.desktop.model.LearningResource;
import com.smartengineering.desktop.model.Roadmap;
import com.smartengineering.desktop.model.StudySchedule;
import com.smartengineering.desktop.screens.AiFeatureDialogs;
import com.smartengineering.desktop.service.AiApiService;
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
import com.smartengineering.desktop.screens.SettingsView;
import com.smartengineering.desktop.service.StudyScheduleApiService;
import com.smartengineering.desktop.service.StudyTaskApiService;
import com.smartengineering.desktop.service.StudyTaskApiService.StudyTask;
import com.smartengineering.desktop.service.RoadmapApiService;
import com.smartengineering.desktop.service.LearningResourceApiService;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.paint.Color;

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
    private final HBox appTopbar;
    private final DashboardApiService apiClient;
    private final AuthenticationApiService authService =
            new AuthenticationApiService();
    private final GoogleOAuthFlow googleOAuthFlow = new GoogleOAuthFlow();
    private final GitHubOAuthFlow gitHubOAuthFlow = new GitHubOAuthFlow();
    private final StudyTaskApiService taskApi;
    private final StudyScheduleApiService scheduleApi;
    private final RoadmapApiService roadmapApi;
    private final LearningResourceApiService resourceApi;
    private final AiApiService aiApi;
    private final AuthSession session;
    private final Runnable onLogout;
    private final SidebarNavigation sidebarNavigation;
    private final ScrollPane dashboardContent;
    private GridPane dashboardLayout;
    private VBox dashboardRoadmapPanel;
    private VBox dashboardAssistantPanel;
    private VBox dashboardWeeklyPanel;
    private VBox dashboardContinuePanel;
    private VBox dashboardUpcomingPanel;
    private SettingsView settingsView;
    private SidebarNavigation.Screen currentScreen =
            SidebarNavigation.Screen.DASHBOARD;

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
    private final VBox roadmapRows = new VBox(8);
    private final VBox weeklyChartRows = new VBox(8);
    private final VBox continueLearningContent = new VBox(8);
    private final Label roadmapPanelProgress = new Label("0%");
    private final ProgressBar roadmapPanelBar = new ProgressBar(0);
    private boolean roadmapRequestInProgress;
    private boolean resourceRequestInProgress;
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
        this.onLogout = java.util.Objects.requireNonNull(onLogout);
        root = new BorderPane();
        root.getStyleClass().add("app-root");
        apiClient = new DashboardApiService(session);
        taskApi = new StudyTaskApiService(session);
        scheduleApi = new StudyScheduleApiService(session);
        roadmapApi = new RoadmapApiService(session);
        resourceApi = new LearningResourceApiService(session);
        aiApi = new AiApiService(session);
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
                this::handleLogout
        );
        root.setLeft(sidebarNavigation);
        workspace.getStyleClass().add("main-area");
        appTopbar = createTopbar();
        workspace.setTop(appTopbar);
        dashboardContent = createDashboardContent();
        workspace.setCenter(dashboardContent);
        root.setCenter(workspace);
        root.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.widthProperty().addListener(
                        (widthObserver, oldWidth, newWidth) ->
                                applyDashboardResponsive(newWidth.doubleValue())
                );
                applyDashboardResponsive(newScene.getWidth());
            }
        });

        loadDashboard();
        loadGmailStatus();
        loadGitHubStatus();
    }

    public Parent getView() {
        return root;
    }

    private void navigateTo(SidebarNavigation.Screen screen) {
        navigateTo(screen, null);
    }

    private void navigateTo(
            SidebarNavigation.Screen screen,
            SkillNavigationContext skillContext) {
        if (screen == SidebarNavigation.Screen.SETTINGS
                && currentScreen == SidebarNavigation.Screen.SETTINGS) {
            sidebarNavigation.selectScreen(screen);
            return;
        }
        if (currentScreen == SidebarNavigation.Screen.SETTINGS
                && settingsView != null
                && !settingsView.confirmNavigation()) {
            sidebarNavigation.selectScreen(currentScreen);
            return;
        }
        settingsView = null;
        sidebarNavigation.selectScreen(screen);
        currentScreen = screen;
        workspace.setTop(
                screen == SidebarNavigation.Screen.STUDENT_PROFILE
                        ? null
                        : appTopbar
        );
        Parent content;

        switch (screen) {
            case DASHBOARD:
                content = dashboardContent;
                loadDashboard();
                break;
            case STUDENT_PROFILE:
                content = new StudentProfileView(
                        session,
                        this::loadDashboard,
                        () -> navigateTo(SidebarNavigation.Screen.SETTINGS),
                        this::handleLogout
                ).getView();
                break;
            case CAREER_EXPLORATION:
                content = new CareerExplorationView(session).getView();
                break;
            case LEARNING_ROADMAP:
                content = new LearningRoadmapView(
                        session,
                        () -> navigateTo(
                                SidebarNavigation.Screen.CAREER_EXPLORATION
                        ),
                        context -> navigateTo(
                                SidebarNavigation.Screen.LEARNING_RESOURCES,
                                context
                        ),
                        this::handleExpiredSession
                ).getView();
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
                        this::loadDashboard,
                        skillContext,
                        this::handleExpiredSession
                ).getView();
                break;
            case STUDY_SCHEDULE:
                content = new StudyScheduleView(
                        session,
                        this::loadDashboard,
                        () -> navigateTo(
                                SidebarNavigation.Screen.LEARNING_ROADMAP
                        ),
                        () -> navigateTo(
                                SidebarNavigation.Screen.MY_PROGRESS
                        )
                ).getView();
                break;
            case MY_PROGRESS:
                content = new MyProgressView(apiClient, session).getView();
                break;
            case SETTINGS:
                settingsView = new SettingsView(
                        session,
                        () -> navigateTo(
                                SidebarNavigation.Screen.STUDENT_PROFILE
                        ),
                        this::handleLogout
                );
                content = settingsView.getView();
                break;
            default:
                throw new IllegalArgumentException(
                        "Unsupported screen: " + screen
                );
        }

        workspace.setCenter(content);
    }

    private void handleLogout() {
        if (currentScreen == SidebarNavigation.Screen.SETTINGS
                && settingsView != null
                && !settingsView.confirmNavigation()) {
            sidebarNavigation.selectScreen(currentScreen);
            return;
        }
        settingsView = null;
        onLogout.run();
    }

    private void handleExpiredSession() {
        onLogout.run();
    }

    private HBox createTopbar() {
        Label title = new Label("Welcome back, " + displayOr(session.name(), "Student") + "!");
        title.setWrapText(true);
        title.getStyleClass().add("welcome-title");
        Label subtitle = new Label("Here's your learning progress at a glance.");
        subtitle.getStyleClass().add("welcome-subtitle");
        VBox heading = new VBox(4, title, subtitle);
        heading.setMinWidth(0);
        heading.getStyleClass().add("dashboard-heading");
        HBox user = createUserBadge();
        Button notificationButton = new Button("🔔");
        notificationButton.getStyleClass().add("notification-button");
        notificationButton.setOnAction(event ->
                showNotificationMenu(notificationButton));
        Button aiAssistantButton = new Button("Ask AI");
        aiAssistantButton.getStyleClass().add("topbar-ai-button");
        aiAssistantButton.setOnAction(event ->
                AiFeatureDialogs.showAssistantDialog(
                        root,
                        aiApi,
                        null,
                        session.name()
                ));
        StackPane robot = createRobotIllustration();
        Label assistantGreeting = new Label(
                "Hello " + displayOr(session.name(), "Student") + "!"
        );
        assistantGreeting.getStyleClass().add("topbar-ai-title");
        Label assistantPrompt = new Label("Need help finding resources?");
        assistantPrompt.setWrapText(true);
        assistantPrompt.getStyleClass().add("topbar-ai-copy");
        VBox assistantText = new VBox(3, assistantGreeting, assistantPrompt);
        HBox aiAssistantCard = new HBox(9, robot, assistantText, aiAssistantButton);
        aiAssistantCard.getStyleClass().add("topbar-ai-card");
        aiAssistantCard.setAlignment(Pos.CENTER_LEFT);
        aiAssistantCard.setMinWidth(0);
        assistantText.setMinWidth(0);
        HBox.setHgrow(assistantText, Priority.ALWAYS);
        Label notificationBadge = new Label("2");
        notificationBadge.getStyleClass().add("notification-badge");
        StackPane notificationStack = new StackPane(
                notificationButton,
                notificationBadge
        );
        StackPane.setAlignment(notificationBadge, Pos.TOP_RIGHT);
        HBox topbar = new HBox(14, heading, aiAssistantCard,
                notificationStack, user);
        topbar.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(heading, Priority.ALWAYS);
        topbar.getStyleClass().add("topbar");
        return topbar;
    }

    private StackPane createRobotIllustration() {
        StackPane icon = new StackPane();
        icon.getStyleClass().add("topbar-ai-icon");
        icon.setAccessibleText("Friendly robot AI assistant");

        Circle antennaTip = new Circle(3, Color.web("#F5A957"));
        Rectangle antennaStem = new Rectangle(2, 6, Color.web("#7755D8"));
        VBox antenna = new VBox(-1, antennaTip, antennaStem);
        antenna.setAlignment(Pos.CENTER);

        Rectangle headShape = new Rectangle(28, 22, Color.web("#8059DD"));
        headShape.setArcWidth(9);
        headShape.setArcHeight(9);
        Circle leftEye = new Circle(2, Color.WHITE);
        Circle rightEye = new Circle(2, Color.WHITE);
        HBox eyes = new HBox(6, leftEye, rightEye);
        eyes.setAlignment(Pos.CENTER);
        Rectangle smile = new Rectangle(8, 2, Color.web("#CFF6EE"));
        smile.setArcWidth(2);
        smile.setArcHeight(2);
        VBox face = new VBox(3, eyes, smile);
        face.setAlignment(Pos.CENTER);
        StackPane head = new StackPane(headShape, face);

        Rectangle bodyShape = new Rectangle(19, 8, Color.web("#5BC9B5"));
        bodyShape.setArcWidth(5);
        bodyShape.setArcHeight(5);
        VBox robot = new VBox(-1, antenna, head, bodyShape);
        robot.setAlignment(Pos.CENTER);
        icon.getChildren().add(robot);
        return icon;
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
        } else {
            Label initial = new Label(
                    displayOr(session.name(), "S").substring(0, 1).toUpperCase()
            );
            initial.getStyleClass().add("topbar-avatar-fallback");
            badge.getChildren().add(0, initial);
        }
        ContextMenu menu = new ContextMenu();
        MenuItem profileItem = new MenuItem("My Profile");
        profileItem.setOnAction(event ->
                navigateTo(SidebarNavigation.Screen.STUDENT_PROFILE));
        MenuItem settingsItem = new MenuItem("Settings");
        settingsItem.setOnAction(event ->
                navigateTo(SidebarNavigation.Screen.SETTINGS));
        MenuItem logoutItem = new MenuItem("Logout");
        logoutItem.setOnAction(event -> handleLogout());
        menu.getItems().addAll(profileItem, settingsItem, logoutItem);
        badge.setOnMouseClicked(event -> menu.show(
                badge,
                event.getScreenX(),
                event.getScreenY()
        ));
        return badge;
    }

    private void showNotificationMenu(Button owner) {
        ContextMenu menu = new ContextMenu();
        MenuItem gmailItem = new MenuItem(gmailStatus.getText());
        gmailItem.setOnAction(event ->
                navigateTo(SidebarNavigation.Screen.SETTINGS));
        MenuItem githubItem = new MenuItem(githubStatus.getText());
        githubItem.setOnAction(event ->
                navigateTo(SidebarNavigation.Screen.SETTINGS));
        menu.getItems().addAll(gmailItem, githubItem);
        menu.show(owner, javafx.geometry.Side.BOTTOM, 0, 0);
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
        content.setPadding(new Insets(20, 28, 28, 28));
        content.getStyleClass().addAll("page-content", "dashboard-content");

        FlowPane cards = new FlowPane();
        cards.setHgap(14);
        cards.setVgap(14);
        cards.setAlignment(Pos.TOP_LEFT);
        cards.getStyleClass().add("dashboard-stat-grid");
        cards.getChildren().addAll(
                createCard("⌖", "Roadmaps", roadmapValue,
                        "Learning paths in your plan", "blue"),
                createCard("✓", "Tasks Completed", taskValue,
                        "Completed tasks", "mint"),
                createCard("▣", "Resources Completed", resourceValue,
                        "Learning resources", "violet"),
                createCard("▥", "Overall Progress", progressValue,
                        "Across your learning plan", "green")
        );

        GridPane layout = new GridPane();
        layout.setHgap(16);
        layout.setVgap(16);
        layout.getStyleClass().add("dashboard-layout");
        ColumnConstraints left = new ColumnConstraints();
        left.setPercentWidth(68);
        left.setHgrow(Priority.ALWAYS);
        ColumnConstraints right = new ColumnConstraints();
        right.setPercentWidth(32);
        right.setHgrow(Priority.ALWAYS);
        layout.getColumnConstraints().addAll(left, right);
        VBox roadmapPanel = createLearningRoadmapPanel();
        VBox upcomingPanel = createUpcomingTasksPanel();
        VBox weeklyPanel = createWeeklyProgressPanel();
        VBox continuePanel = createContinueLearningPanel();
        VBox assistantPanel = createAssistantPanel();
        dashboardLayout = layout;
        dashboardRoadmapPanel = roadmapPanel;
        dashboardAssistantPanel = assistantPanel;
        dashboardWeeklyPanel = weeklyPanel;
        dashboardContinuePanel = continuePanel;
        dashboardUpcomingPanel = upcomingPanel;
        GridPane.setHgrow(roadmapPanel, Priority.ALWAYS);
        GridPane.setHgrow(upcomingPanel, Priority.ALWAYS);
        GridPane.setHgrow(weeklyPanel, Priority.ALWAYS);
        GridPane.setHgrow(continuePanel, Priority.ALWAYS);
        GridPane.setHgrow(assistantPanel, Priority.ALWAYS);
        layout.add(roadmapPanel, 0, 0);
        layout.add(assistantPanel, 1, 0);
        layout.add(weeklyPanel, 0, 1);
        layout.add(continuePanel, 1, 1);
        layout.add(upcomingPanel, 0, 2);
        GridPane.setHgrow(layout, Priority.ALWAYS);

        content.getChildren().addAll(cards, layout);

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("dashboard-scroll");
        return scrollPane;
    }

    private void applyDashboardResponsive(double width) {
        if (dashboardLayout == null) {
            return;
        }
        boolean narrow = width < 900;
        ColumnConstraints left = dashboardLayout.getColumnConstraints().get(0);
        ColumnConstraints right = dashboardLayout.getColumnConstraints().get(1);
        left.setPercentWidth(narrow ? 100 : 68);
        right.setPercentWidth(narrow ? 0 : 32);
        if (narrow) {
            placeDashboardPanel(dashboardRoadmapPanel, 0, 0);
            placeDashboardPanel(dashboardAssistantPanel, 0, 1);
            placeDashboardPanel(dashboardWeeklyPanel, 0, 2);
            placeDashboardPanel(dashboardContinuePanel, 0, 3);
            placeDashboardPanel(dashboardUpcomingPanel, 0, 4);
        } else {
            placeDashboardPanel(dashboardRoadmapPanel, 0, 0);
            placeDashboardPanel(dashboardAssistantPanel, 1, 0);
            placeDashboardPanel(dashboardWeeklyPanel, 0, 1);
            placeDashboardPanel(dashboardContinuePanel, 1, 1);
            placeDashboardPanel(dashboardUpcomingPanel, 0, 2);
        }
    }

    private void placeDashboardPanel(VBox panel, int column, int row) {
        GridPane.setColumnIndex(panel, column);
        GridPane.setRowIndex(panel, row);
        GridPane.setColumnSpan(panel, 1);
    }

    private VBox createCard(
            String iconText,
            String title,
            Label valueLabel,
            String description,
            String accent) {
        VBox card = new VBox(11);
        card.setPadding(new Insets(16));
        card.setMinWidth(205);
        card.setPrefWidth(225);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setMinHeight(104);
        card.setPrefHeight(104);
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

    private VBox createLearningRoadmapPanel() {
        VBox panel = new VBox(14);
        panel.setPadding(new Insets(20));
        panel.setMinHeight(245);
        panel.getStyleClass().addAll("surface-card", "dashboard-progress-panel");

        Label icon = new Label("⌖");
        icon.getStyleClass().addAll("dashboard-panel-icon", "dashboard-panel-icon-blue");
        Label title = new Label("My Learning Roadmap");
        title.getStyleClass().add("card-title");
        HBox titleText = new HBox(10, icon, title);
        titleText.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(title, Priority.ALWAYS);

        roadmapPanelProgress.getStyleClass().add("dashboard-completion-badge");
        HBox heading = new HBox(10, titleText, roadmapPanelProgress);
        heading.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(titleText, Priority.ALWAYS);

        roadmapPanelBar.setMaxWidth(Double.MAX_VALUE);
        roadmapPanelBar.setPrefHeight(10);
        roadmapPanelBar.getStyleClass().add("dashboard-progress-overall");
        roadmapRows.getChildren().setAll(createEmptyState("Loading your learning roadmap..."));

        Button viewAll = new Button("View All");
        viewAll.getStyleClass().add("text-button");
        viewAll.setOnAction(event ->
                navigateTo(SidebarNavigation.Screen.LEARNING_ROADMAP));
        heading.getChildren().add(viewAll);
        panel.getChildren().addAll(heading, roadmapPanelBar, roadmapRows);
        panel.setOnMouseClicked(event -> navigateTo(SidebarNavigation.Screen.LEARNING_ROADMAP));
        return panel;
    }

    private VBox createAssistantPanel() {
        VBox panel = new VBox(12);
        panel.setPadding(new Insets(20));
        panel.setMinHeight(330);
        panel.getStyleClass().addAll("surface-card", "assistant-panel");

        Label sparkle = new Label("✦");
        sparkle.getStyleClass().add("assistant-sparkle");
        Label title = new Label("AI Study Assistant");
        title.getStyleClass().add("assistant-title");
        Label online = new Label("● Online");
        online.getStyleClass().add("assistant-online");
        HBox heading = new HBox(8, sparkle, title, online);
        heading.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(title, Priority.ALWAYS);

        Label bot = new Label("AI");
        bot.getStyleClass().add("assistant-bot");
        Label greeting = new Label("Hello " + displayOr(session.name(), "Student") + "! ");
        greeting.getStyleClass().add("assistant-greeting");
        Label prompt = new Label("Ask me anything about your career, courses, or study plan.");
        prompt.setWrapText(true);
        prompt.getStyleClass().add("assistant-prompt");
        VBox botContent = new VBox(5, greeting, prompt);
        HBox botRow = new HBox(12, bot, botContent);
        botRow.setAlignment(Pos.CENTER_LEFT);

        TextField input = new TextField();
        input.setPromptText("Ask your AI assistant...");
        input.getStyleClass().add("assistant-input");
        Button send = new Button("➜");
        send.getStyleClass().add("assistant-send");
        HBox inputRow = new HBox(8, input, send);
        inputRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(input, Priority.ALWAYS);
        Runnable sendMessage = () -> {
            String message = input.getText();
            if (message != null && !message.isBlank()) {
                AiFeatureDialogs.showAssistantDialog(
                        root,
                        aiApi,
                        message.trim(),
                        session.name()
                );
                input.clear();
            }
        };
        send.setOnAction(event -> sendMessage.run());
        input.setOnAction(event -> sendMessage.run());

        Label quickTitle = new Label("Quick suggestions");
        quickTitle.getStyleClass().add("assistant-quick-title");
        FlowPane suggestions = new FlowPane();
        suggestions.setHgap(8);
        suggestions.setVgap(8);
        String[] suggestionsList = {
                "Best career options",
                "Study plan",
                "Top resources",
                "Roadmap tips"
        };
        for (String suggestion : suggestionsList) {
            Button suggestionButton = new Button(suggestion);
            suggestionButton.getStyleClass().add("assistant-suggestion");
            suggestionButton.setOnAction(event ->
                    AiFeatureDialogs.showAssistantDialog(
                            root,
                            aiApi,
                            suggestion,
                            session.name()
                    ));
            suggestions.getChildren().add(suggestionButton);
        }

        panel.getChildren().addAll(
                heading, botRow, inputRow, quickTitle, suggestions
        );
        return panel;
    }

    private VBox createWeeklyProgressPanel() {
        VBox panel = new VBox(14);
        panel.setPadding(new Insets(20));
        panel.setMinHeight(205);
        panel.getStyleClass().addAll("surface-card", "dashboard-progress-panel");

        Label icon = new Label("▥");
        icon.getStyleClass().addAll("dashboard-panel-icon", "dashboard-panel-icon-blue");
        Label title = new Label("Weekly Study Progress");
        title.getStyleClass().add("card-title");
        HBox heading = new HBox(10, icon, title);
        heading.setAlignment(Pos.CENTER_LEFT);

        weeklyChartRows.setAlignment(Pos.BOTTOM_LEFT);
        weeklyChartRows.getChildren().setAll(createEmptyState("Loading weekly study activity..."));
        panel.getChildren().addAll(heading, weeklyChartRows);
        return panel;
    }

    private VBox createContinueLearningPanel() {
        VBox panel = new VBox(14);
        panel.setPadding(new Insets(20));
        panel.setMinHeight(205);
        panel.getStyleClass().addAll("surface-card", "dashboard-progress-panel");

        Label icon = new Label("▣");
        icon.getStyleClass().addAll("dashboard-panel-icon", "dashboard-panel-icon-blue");
        Label title = new Label("Continue Learning");
        title.getStyleClass().add("card-title");
        HBox heading = new HBox(10, icon, title);
        heading.setAlignment(Pos.CENTER_LEFT);

        continueLearningContent.getChildren().setAll(
                createEmptyState("Loading a learning resource...")
        );
        panel.getChildren().addAll(heading, continueLearningContent);
        return panel;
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
        loadLearningRoadmap();
        loadContinueLearning();
    }

    private void loadLearningRoadmap() {
        if (roadmapRequestInProgress) {
            return;
        }
        roadmapRequestInProgress = true;
        roadmapApi.getRoadmaps().whenComplete((roadmaps, error) ->
                Platform.runLater(() -> {
                    roadmapRequestInProgress = false;
                    if (error != null) {
                        roadmapRows.getChildren().setAll(
                                createEmptyState("Your learning roadmap is unavailable.")
                        );
                        roadmapPanelProgress.setText("—");
                        roadmapPanelBar.setProgress(0);
                        return;
                    }
                    updateLearningRoadmap(roadmaps);
                }));
    }

    private void updateLearningRoadmap(List<Roadmap> roadmaps) {
        List<Roadmap> items = roadmaps.stream().limit(4).toList();

        if (items.isEmpty()) {
            roadmapRows.getChildren().setAll(
                    createEmptyState("No roadmap items yet. Add or generate a roadmap to begin.")
            );
            roadmapPanelProgress.setText("0% Complete");
            roadmapPanelBar.setProgress(0);
            return;
        }

        long completed = items.stream()
                .flatMap(roadmap -> roadmap.items() == null
                        ? java.util.stream.Stream.<Roadmap.Item>empty()
                        : roadmap.items().stream())
                .filter(item -> "COMPLETED".equalsIgnoreCase(item.status()))
                .count();
        long total = items.stream()
                .flatMap(roadmap -> roadmap.items() == null
                        ? java.util.stream.Stream.<Roadmap.Item>empty()
                        : roadmap.items().stream())
                .count();
        double percentage = total <= 0 ? 0 : completed * 100.0 / total;
        roadmapPanelProgress.setText(
                String.format(Locale.ROOT, "%.0f%% Complete", percentage)
        );
        roadmapPanelBar.setProgress(percentage / 100.0);
        roadmapRows.getChildren().setAll(items.stream()
                .map(this::createRoadmapRow)
                .toList());
    }

    private HBox createRoadmapRow(Roadmap roadmap) {
        String status = roadmap.status();
        Circle indicator = new Circle(10);
        indicator.getStyleClass().addAll(
                "roadmap-status-circle",
                statusStyleClass(status).replace("dashboard-status-", "roadmap-status-")
        );

        Label name = new Label(displayOr(
                roadmap.roadmapTitle(),
                displayOr(roadmap.careerPath(), "Untitled roadmap")
        ));
        name.setWrapText(true);
        name.getStyleClass().add("roadmap-row-title");
        HBox textRow = new HBox(12, indicator, name);
        textRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(name, Priority.ALWAYS);

        Label badge = new Label(displayStatus(status));
        badge.getStyleClass().addAll(
                "dashboard-status-pill",
                statusStyleClass(status)
        );
        long completed = roadmap.items() == null ? 0 : roadmap.items().stream()
                .filter(item -> "COMPLETED".equalsIgnoreCase(item.status()))
                .count();
        long total = roadmap.items() == null ? 0 : roadmap.items().size();
        int progress = total <= 0 ? 0 :
                (int) Math.round(completed * 100.0 / total);
        Label progressLabel = new Label(progress + "%");
        progressLabel.getStyleClass().add("roadmap-progress-label");
        HBox row = new HBox(12, textRow, progressLabel, badge);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("roadmap-row");
        return row;
    }

    private void loadContinueLearning() {
        if (resourceRequestInProgress) {
            return;
        }
        resourceRequestInProgress = true;
        resourceApi.getResources().whenComplete((resources, error) ->
                Platform.runLater(() -> {
                    resourceRequestInProgress = false;
                    if (error != null) {
                        continueLearningContent.getChildren().setAll(
                                createEmptyState("Learning resources are unavailable.")
                        );
                        return;
                    }
                    updateContinueLearning(resources);
                }));
    }

    private void updateContinueLearning(List<LearningResource> resources) {
        LearningResource resource = resources.stream()
                .filter(item -> !"COMPLETED".equalsIgnoreCase(
                        item.completionStatus() == null ? "" : item.completionStatus()
                ))
                .findFirst()
                .orElse(resources.isEmpty() ? null : resources.get(0));

        if (resource == null) {
            continueLearningContent.getChildren().setAll(
                    createEmptyState("No learning resources are available yet.")
            );
            return;
        }

        Label thumbnail = new Label("▰");
        thumbnail.getStyleClass().add("continue-learning-thumbnail");
        Label resourceTitle = new Label(displayOr(resource.resourceTitle(), "Learning resource"));
        resourceTitle.setWrapText(true);
        resourceTitle.getStyleClass().add("continue-learning-title");
        Label description = new Label(displayOr(resource.description(), "Continue from your assigned learning content."));
        description.setWrapText(true);
        description.getStyleClass().add("continue-learning-description");
        Label status = new Label(displayStatus(resource.completionStatus()));
        status.getStyleClass().addAll(
                "dashboard-status-pill",
                statusStyleClass(resource.completionStatus())
        );
        VBox text = new VBox(4, resourceTitle, description, status);
        HBox.setHgrow(text, Priority.ALWAYS);

        Button continueButton = new Button("▶   Continue Learning");
        continueButton.getStyleClass().add("primary-button");
        continueButton.setOnAction(event ->
                navigateTo(SidebarNavigation.Screen.LEARNING_RESOURCES)
        );
        HBox contentRow = new HBox(14, thumbnail, text);
        contentRow.setAlignment(Pos.CENTER_LEFT);
        continueLearningContent.getChildren().setAll(contentRow, continueButton);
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

    private void updateWeeklyProgress(List<StudyTask> tasks) {
        LocalDate monday = LocalDate.now().with(java.time.DayOfWeek.MONDAY);
        long scheduledThisWeek = tasks.stream()
                .filter(task -> task.scheduledDate() != null
                        && !task.scheduledDate().isBefore(monday)
                        && !task.scheduledDate().isAfter(monday.plusDays(6)))
                .count();

        if (scheduledThisWeek == 0) {
            weeklyChartRows.getChildren().setAll(
                    createEmptyState("No scheduled tasks are available for this week.")
            );
            return;
        }

        HBox chart = new HBox(12);
        chart.setAlignment(Pos.BOTTOM_CENTER);
        chart.setMaxWidth(Double.MAX_VALUE);
        chart.getStyleClass().add("weekly-chart");
        String[] dayNames = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        for (int dayIndex = 0; dayIndex < 7; dayIndex++) {
            LocalDate day = monday.plusDays(dayIndex);
            List<StudyTask> dayTasks = tasks.stream()
                    .filter(task -> day.equals(task.scheduledDate()))
                    .toList();
            long completed = dayTasks.stream()
                    .filter(task -> "COMPLETED".equalsIgnoreCase(task.status()))
                    .count();
            int percentage = dayTasks.isEmpty()
                    ? 0
                    : (int) Math.round(completed * 100.0 / dayTasks.size());

            Label value = new Label(percentage + "%");
            value.getStyleClass().add("weekly-chart-value");
            javafx.scene.layout.Region bar = new javafx.scene.layout.Region();
            bar.getStyleClass().add("weekly-chart-bar");
            bar.setMinHeight(8);
            bar.setPrefHeight(Math.max(8, percentage * 1.15));
            bar.setPrefWidth(38);
            bar.setMaxWidth(38);
            Label name = new Label(dayNames[dayIndex]);
            name.getStyleClass().add("weekly-chart-name");
            VBox column = new VBox(5, value, bar, name);
            column.setAlignment(Pos.BOTTOM_CENTER);
            HBox.setHgrow(column, Priority.ALWAYS);
            chart.getChildren().add(column);
        }
        weeklyChartRows.getChildren().setAll(chart);
    }

    private void updateUpcomingTasks(List<StudyTask> tasks) {
        updateWeeklyProgress(tasks);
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
        taskValue.setText(completedTasks + " / " + totalTasks);
        completedValue.setText(String.valueOf(completedTasks));
        pendingTaskValue.setText(String.valueOf(pendingTasks));
        resourceValue.setText(completedResources + " / " + totalResources);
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