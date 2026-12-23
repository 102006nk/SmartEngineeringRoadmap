package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AdminOverview;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.AdminDashboardApiService;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ContentDisplay;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AdminDashboardView {

    private static final Logger LOGGER =
            Logger.getLogger(AdminDashboardView.class.getName());
    private static final double SCROLL_LINE_HEIGHT = 40.0;
    private static final String DASHBOARD_ICON =
            "M3 13h8V3H3v10zm0 8h8v-6H3v6zm10 0h8V11h-8v10zm0-18v6h8V3h-8z";
    private static final String LOGOUT_ICON =
            "M10 17l1.41-1.41L8.83 13H20v-2H8.83l2.58-2.59L10 7l-5 5 5 5zm9-14H5a2 2 0 0 0-2 2v4h2V5h14v14H5v-4H3v4a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V5a2 2 0 0 0-2-2z";
    private static final String USERS_ICON =
            "M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5s-3 1.34-3 3 1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5C15 14.17 10.33 13 8 13zm8 .17c-.29 0-.62.02-.97.05 1.16.84 1.97 1.95 1.97 3.28V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z";
    private static final String BOOK_ICON =
            "M18 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2zm0 18H6V4h12v16zM8 6h8v2H8zm0 4h8v2H8zm0 4h5v2H8z";
    private static final String CAREER_ICON =
            "M12 2a4 4 0 1 0 0 8 4 4 0 0 0 0-8zm0 2a2 2 0 1 1 0 4 2 2 0 0 1 0-4zm-1 7h2v3h5v2h-5v4h-2v-4H6v-2h5v-3zm-6 2a3 3 0 1 0 0 6 3 3 0 0 0 0-6zm14 0a3 3 0 1 0 0 6 3 3 0 0 0 0-6z";
    private static final String BRANCH_ICON =
            "M7 3a3 3 0 1 0 2 2.83V8a3 3 0 0 0 3 3h2v2.17a3 3 0 1 0 2 0V11a2 2 0 0 0-2-2h-2a1 1 0 0 1-1-1V5.83A3 3 0 0 0 7 3zm0 2a1 1 0 1 1 0 2 1 1 0 0 1 0-2zm8 12a1 1 0 1 1 0 2 1 1 0 0 1 0-2z";
    private static final String SEMESTER_ICON =
            "M7 2h2v2h6V2h2v2h3a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h3V2zm13 8H4v10h16V10zM4 6v2h16V6H4z";
    private static final String SUBJECT_ICON =
            "M4 3h16a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zm0 2v14h16V5H4zm2 2h12v2H6zm0 4h12v2H6zm0 4h8v2H6z";
    private static final String SKILL_ICON =
            "M12 2a7 7 0 0 0-4 12.74V18h8v-3.26A7 7 0 0 0 12 2zm2 13.6V16h-4v-.4l-.88-.62A5 5 0 1 1 14.88 15L14 15.6zM9 20h6v2H9z";
    private static final String CHART_ICON =
            "M3 3h2v16h16v2H3V3zm4 10h3v4H7v-4zm5-5h3v9h-3V8zm5-4h3v13h-3V4z";
    private static final String ACTIVITY_ICON =
            "M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm0 18a8 8 0 1 1 0-16 8 8 0 0 1 0 16zm1-13h-2v6l5 3 1-1.73-4-2.27V7z";
    private static final String BELL_ICON =
            "M12 22a2 2 0 0 0 2-2h-4a2 2 0 0 0 2 2zm6-6v-5a6 6 0 0 0-5-5.91V4a1 1 0 0 0-2 0v1.09A6 6 0 0 0 6 11v5l-2 2v1h16v-1l-2-2zm-2 0H8v-5a4 4 0 1 1 8 0v5z";
    private static final String REFRESH_ICON =
            "M17.65 6.35A7.95 7.95 0 0 0 12 4a8 8 0 1 0 7.93 9h-2.02A6 6 0 1 1 12 6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z";
    private static final String CAP_ICON =
            "M12 3 1 9l11 6 9-4.91V17h2V9L12 3zm-7 9.16V17l7 4 7-4v-4.84l-7 3.82-7-3.82z";
    private static final String USER_MANAGEMENT_ICON =
            "M16 11c1.66 0 3-1.34 3-3s-1.34-3-3-3-3 1.34-3 3 1.34 3 3 3zM8 11c1.66 0 3-1.34 3-3S9.66 5 8 5 5 6.34 5 8s1.34 3 3 3zm8 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5C23 14.17 18.33 13 16 13zm-8 0c-2.67 0-8 1.34-8 4v2h8v-2.5c0-.85.33-1.61.88-2.29C9.67 13.71 8.55 13 8 13z";
    private static final String CONTENT_ICON =
            "M5 2h14a2 2 0 0 1 2 2v16H3V4a2 2 0 0 1 2-2zm0 2v14h14V4H5zm2 2h10v2H7zm0 4h10v2H7zm0 4h7v2H7z";
    private static final String RESOURCE_ICON =
            "M4 4h6a2 2 0 0 1 2 2v14a3 3 0 0 0-3-3H4V4zm16 0h-6a2 2 0 0 0-2 2v14a3 3 0 0 1 3-3h5V4z";
    private static final String SETTINGS_ICON =
            "M19.43 12.98c.04-.32.07-.65.07-.98s-.03-.66-.08-.98l2.11-1.65-2-3.46-2.49 1c-.52-.4-1.08-.73-1.69-.98L15 3h-4l-.38 2.93c-.61.25-1.17.59-1.69.98l-2.49-1-2 3.46 2.11 1.65c-.05.32-.09.65-.09.98s.03.66.08.98l-2.11 1.65 2 3.46 2.49-1c.52.4 1.08.73 1.69.98L11 21h4l.38-2.93c.61-.25 1.17-.59 1.69-.98l2.49 1 2-3.46-2.13-1.65zM12 15.5A3.5 3.5 0 1 1 12 8a3.5 3.5 0 0 1 0 7.5z";
    private static final String REPORT_ICON =
            "M6 2h9l5 5v15H4V2h2zm8 2v5h5l-5-5zM7 13h10v2H7zm0 4h10v2H7z";
    private static final String ANALYTICS_ICON =
            "M3 3h2v16h16v2H3V3zm4 10h3v4H7v-4zm5-5h3v9h-3V8zm5-4h3v13h-3V4z";

    private final AuthSession session;
    private final AdminDashboardApiService apiService;
    private final Runnable onLogout;
    private final BorderPane root = new BorderPane();
    private final Label totalUsers = metricValue("admin-total-users");
    private final Label totalBranches = metricValue("admin-total-branches");
    private final Label totalSemesters = metricValue("admin-total-semesters");
    private final Label totalSubjects = metricValue("admin-total-subjects");
    private final Label totalCareerPaths = metricValue("admin-total-career-paths");
    private final Label totalSkills = metricValue("admin-total-skills");
    private final Label totalLearningResources =
            metricValue("admin-total-learning-resources");
    private final Label statusLabel = new Label("Loading platform overview...");
    private final ProgressIndicator loadingIndicator =
            new ProgressIndicator();
    private final Button refreshButton = new Button("Refresh");
    private final Button retryButton = new Button("Retry");
    private boolean requestInProgress;
    private final BorderPane workspace = new BorderPane();
    private final ScrollPane dashboardContent = createContent();
    private AdminScreen currentScreen = AdminScreen.DASHBOARD;
    private final java.util.EnumMap<AdminScreen, Parent> cachedScreens =
            new java.util.EnumMap<>(AdminScreen.class);
    private final java.util.EnumMap<AdminScreen, Button> navigationButtons =
            new java.util.EnumMap<>(AdminScreen.class);
    private SettingsView settingsView;

    public AdminDashboardView(AuthSession session, Runnable onLogout) {
        this(session, onLogout, new AdminDashboardApiService(session));
    }

    AdminDashboardView(
            AuthSession session,
            Runnable onLogout,
            AdminDashboardApiService apiService) {
        this.session = Objects.requireNonNull(session, "session");
        this.onLogout = Objects.requireNonNull(onLogout, "onLogout");
        this.apiService = Objects.requireNonNull(apiService, "apiService");
        if (!"ADMIN".equalsIgnoreCase(session.role())) {
            throw new IllegalArgumentException(
                    "The Admin Dashboard requires an ADMIN session."
            );
        }
        buildView();
        loadOverview();
    }

    public Parent getView() {
        return root;
    }

    private void buildView() {
        root.getStyleClass().add("admin-dashboard-root");
        root.getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/admin-dashboard.css"),
                "Admin Dashboard stylesheet is missing"
        ).toExternalForm());
        root.setLeft(createSidebar());

        workspace.getStyleClass().add("admin-workspace");
        workspace.setTop(createHeader());
        workspace.setCenter(dashboardContent);
        root.setCenter(workspace);

        refreshButton.setId("admin-refresh");
        refreshButton.getStyleClass().add("admin-refresh-button");
        refreshButton.setGraphic(icon(REFRESH_ICON, "admin-refresh-icon"));
        refreshButton.setOnAction(event -> loadOverview());

        retryButton.setId("admin-retry");
        retryButton.getStyleClass().add("admin-retry-button");
        retryButton.setVisible(false);
        retryButton.setManaged(false);
        retryButton.setOnAction(event -> loadOverview());

        loadingIndicator.setId("admin-loading");
        loadingIndicator.setMaxSize(17, 17);
        loadingIndicator.setVisible(false);
        loadingIndicator.setManaged(false);
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(0);
        sidebar.getStyleClass().add("admin-sidebar");
        sidebar.setPrefWidth(212);
        sidebar.setMinWidth(196);
        sidebar.setMaxWidth(240);

        VBox brand = new VBox(8);
        brand.setAlignment(Pos.CENTER);
        brand.getStyleClass().add("admin-brand");
        StackPane logo = new StackPane(
                icon(CAP_ICON, "admin-brand-icon")
        );
        logo.getStyleClass().add("admin-logo-mark");
        Label name = new Label("Smart Engineering\nRoadmap");
        name.setWrapText(true);
        name.setAlignment(Pos.CENTER);
        name.getStyleClass().add("admin-brand-name");
        brand.getChildren().addAll(logo, name);

        Region divider = new Region();
        divider.getStyleClass().add("admin-sidebar-divider");
        VBox.setMargin(divider, new Insets(0, 0, 12, 0));

        VBox navigation = new VBox(4);
        navigation.getStyleClass().add("admin-navigation");
        addNavigationButton(navigation, AdminScreen.DASHBOARD,
                "Dashboard", DASHBOARD_ICON);
        addNavigationButton(navigation, AdminScreen.USER_MANAGEMENT,
                "User Management", USER_MANAGEMENT_ICON);
        addNavigationButton(navigation, AdminScreen.BRANCH_MANAGEMENT,
                "Branch Management", BRANCH_ICON);
        addNavigationButton(navigation, AdminScreen.SEMESTER_MANAGEMENT,
                "Semester Management", SEMESTER_ICON);
        addNavigationButton(navigation, AdminScreen.SUBJECT_MANAGEMENT,
                "Subject Management", SUBJECT_ICON);
        addNavigationButton(navigation, AdminScreen.CAREER_ROADMAP_MANAGEMENT,
                "Career & Roadmap Management", CAREER_ICON);
        addNavigationButton(navigation, AdminScreen.SKILLS_MANAGEMENT,
                "Skills Management", SKILL_ICON);
        addNavigationButton(navigation, AdminScreen.LEARNING_RESOURCE_MANAGEMENT,
                "Learning Resource Management", RESOURCE_ICON);
        addNavigationButton(navigation, AdminScreen.ANALYTICS,
                "Analytics", ANALYTICS_ICON);
        addNavigationButton(navigation, AdminScreen.ACTIVITY_LOGS,
                "Activity Logs", ACTIVITY_ICON);
        addNavigationButton(navigation, AdminScreen.REPORTS,
                "Reports", REPORT_ICON);
        addNavigationButton(navigation, AdminScreen.SETTINGS,
                "Settings", SETTINGS_ICON);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button logoutButton = navigationButton(
                "Logout",
                LOGOUT_ICON,
                false
        );
        logoutButton.setId("admin-logout");
        logoutButton.getStyleClass().add("admin-logout-button");
        logoutButton.setOnAction(event -> confirmAndLogout());

        Label footer = new Label("Plan • Learn • Achieve");
        footer.getStyleClass().add("admin-sidebar-footer");
        footer.setWrapText(true);

        sidebar.getChildren().addAll(
                brand,
                divider,
                navigation,
                spacer,
                logoutButton,
                footer
        );
        return sidebar;
    }

    private void addNavigationButton(
            VBox navigation,
            AdminScreen screen,
            String text,
            String iconPath) {
        Button button = navigationButton(
                text,
                iconPath,
                screen == AdminScreen.DASHBOARD
        );
        button.setId("admin-" + screen.name().toLowerCase().replace('_', '-') + "-nav");
        button.setOnAction(event -> navigateTo(screen));
        navigationButtons.put(screen, button);
        navigation.getChildren().add(button);
    }

    private void navigateTo(AdminScreen screen) {
        if (currentScreen == AdminScreen.SETTINGS
                && screen != AdminScreen.SETTINGS
                && settingsView != null
                && !settingsView.confirmNavigation()) {
            return;
        }
        Parent target;
        try {
            target = screenView(screen);
        } catch (RuntimeException exception) {
            LOGGER.log(Level.SEVERE,
                    "Could not construct Admin Dashboard screen " + screen,
                    exception);
            showNavigationError(screen, exception);
            return;
        }
        currentScreen = screen;
        for (java.util.Map.Entry<AdminScreen, Button> entry :
                navigationButtons.entrySet()) {
            entry.getValue().getStyleClass().remove("admin-nav-button-active");
        }
        Button active = navigationButtons.get(screen);
        if (active != null
                && !active.getStyleClass().contains("admin-nav-button-active")) {
            active.getStyleClass().add("admin-nav-button-active");
        }
        workspace.setCenter(target);
    }

    private Parent screenView(AdminScreen screen) {
        return switch (screen) {
            case DASHBOARD -> {
                yield dashboardContent;
            }
            case SETTINGS -> {
                if (settingsView == null) {
                    settingsView = new SettingsView(
                            session,
                            () -> navigateTo(AdminScreen.DASHBOARD),
                            this::confirmAndLogout
                    );
                }
                yield settingsView.getView();
            }
            default -> cachedScreens.computeIfAbsent(
                    screen,
                    key -> createModuleScrollPane(new AdminModuleView(
                            session,
                            key.name()
                    ).getView())
            );
        };
    }

    private void showNavigationError(
            AdminScreen screen,
            RuntimeException exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Could not open screen");
        alert.setHeaderText(screen.getTitle());
        String detail = exception.getMessage();
        alert.setContentText(detail == null || detail.isBlank()
                ? exception.getClass().getName()
                : detail);
        if (root.getScene() != null) {
            alert.initOwner(root.getScene().getWindow());
        }
        alert.show();
    }

    private void confirmAndLogout() {
        if (currentScreen == AdminScreen.SETTINGS
                && settingsView != null
                && !settingsView.confirmNavigation()) {
            return;
        }
        onLogout.run();
    }

    private ScrollPane createModuleScrollPane(Parent moduleContent) {
        ScrollPane scrollPane = new ScrollPane(moduleContent);
        scrollPane.setId("admin-module-scroll");
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setPannable(true);
        scrollPane.setMinHeight(0);
        scrollPane.setPrefHeight(Region.USE_COMPUTED_SIZE);
        scrollPane.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        scrollPane.addEventFilter(ScrollEvent.SCROLL, event -> {
            double contentHeight = moduleContent.getLayoutBounds().getHeight();
            double viewportHeight = scrollPane.getViewportBounds().getHeight();
            double scrollableHeight = contentHeight - viewportHeight;
            double deltaY = event.getDeltaY();
            if (deltaY == 0) {
                deltaY = switch (event.getTextDeltaYUnits()) {
                    case LINES -> event.getTextDeltaY() * SCROLL_LINE_HEIGHT;
                    case PAGES -> event.getTextDeltaY() * viewportHeight;
                    case NONE -> 0;
                };
            }
            if (deltaY == 0 || scrollableHeight <= 0) return;

            double valueRange = scrollPane.getVmax() - scrollPane.getVmin();
            double nextValue = scrollPane.getVvalue()
                    - deltaY / scrollableHeight * valueRange;
            nextValue = Math.max(
                    scrollPane.getVmin(),
                    Math.min(scrollPane.getVmax(), nextValue)
            );
            if (nextValue != scrollPane.getVvalue()) {
                scrollPane.setVvalue(nextValue);
                event.consume();
            }
        });
        scrollPane.getStyleClass().addAll("admin-scroll", "admin-module-scroll");
        return scrollPane;
    }

    private enum AdminScreen {
        DASHBOARD("Dashboard"),
        USER_MANAGEMENT("User Management"),
        BRANCH_MANAGEMENT("Branch Management"),
        SEMESTER_MANAGEMENT("Semester Management"),
        SUBJECT_MANAGEMENT("Subject Management"),
        CAREER_ROADMAP_MANAGEMENT("Career & Roadmap Management"),
        SKILLS_MANAGEMENT("Skills Management"),
        LEARNING_RESOURCE_MANAGEMENT("Learning Resource Management"),
        ANALYTICS("Analytics"),
        SETTINGS("Settings"),
        ACTIVITY_LOGS("Activity Logs"),
        REPORTS("Reports");

        private final String title;

        AdminScreen(String title) {
            this.title = title;
        }

        private String getTitle() {
            return title;
        }
    }

    private Button navigationButton(
            String text,
            String iconPath,
            boolean active) {
        Button button = new Button(text);
        button.setGraphic(icon(iconPath, "admin-navigation-icon"));
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setContentDisplay(ContentDisplay.LEFT);
        button.getStyleClass().add("admin-nav-button");
        if (active) {
            button.getStyleClass().add("admin-nav-button-active");
        }
        return button;
    }

    private HBox createHeader() {
        Label title = new Label("Welcome back, Admin!");
        title.getStyleClass().add("admin-welcome-title");
        Label subtitle = new Label(
                "Manage your platform and help students achieve their goals."
        );
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("admin-welcome-subtitle");
        VBox heading = new VBox(5, title, subtitle);

        StackPane notification = new StackPane(
                icon(BELL_ICON, "admin-notification-icon")
        );
        notification.getStyleClass().add("admin-notification");
        notification.setAccessibleText("Notifications");

        Label initial = new Label(profileInitial());
        initial.getStyleClass().add("admin-profile-initial");
        StackPane avatar = new StackPane(initial);
        avatar.getStyleClass().add("admin-profile-avatar");

        Label adminName = new Label(profileName());
        adminName.setId("admin-profile-name");
        adminName.getStyleClass().add("admin-profile-name");
        Label role = new Label("Administrator");
        role.getStyleClass().add("admin-profile-role");
        VBox profileText = new VBox(2, adminName, role);
        HBox profile = new HBox(10, avatar, profileText);
        profile.setAlignment(Pos.CENTER_LEFT);
        profile.getStyleClass().add("admin-profile");

        HBox actions = new HBox(16, notification, profile, refreshButton);
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(actions, Priority.NEVER);
        HBox header = new HBox(12, heading, actions);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(heading, Priority.ALWAYS);
        header.getStyleClass().add("admin-header");
        return header;
    }

    private ScrollPane createContent() {
        statusLabel.setId("admin-status");
        statusLabel.getStyleClass().add("admin-status-text");
        HBox status = new HBox(
                9,
                loadingIndicator,
                statusLabel,
                retryButton
        );
        status.setAlignment(Pos.CENTER_LEFT);
        status.getStyleClass().add("admin-status-row");

        VBox content = new VBox(
                13,
                status,
                createPrimaryMetrics(),
                createSecondaryMetrics(),
                createPromotionPanel()
        );
        content.setPadding(new Insets(8, 24, 22, 24));
        content.getStyleClass().add("admin-page-content");

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.ALWAYS);
        scrollPane.setId("admin-dashboard-scroll");
        scrollPane.setMinHeight(0);
        scrollPane.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        scrollPane.getStyleClass().add("admin-scroll");
        return scrollPane;
    }

    private GridPane createPrimaryMetrics() {
        GridPane grid = metricGrid(4);
        grid.getStyleClass().add("admin-primary-metrics");
        addMetric(grid, 0, "Total Users", totalUsers, USERS_ICON, "blue");
        addMetric(
                grid,
                1,
                "Learning Resources",
                totalLearningResources,
                BOOK_ICON,
                "green"
        );
        addMetric(
                grid,
                2,
                "Career Paths",
                totalCareerPaths,
                CAREER_ICON,
                "purple"
        );
        addMetric(grid, 3, "Branches", totalBranches, BRANCH_ICON, "mint");
        return grid;
    }

    private GridPane createSecondaryMetrics() {
        GridPane grid = metricGrid(3);
        grid.getStyleClass().add("admin-secondary-metrics");
        addCompactMetric(
                grid,
                0,
                "Semesters",
                totalSemesters,
                SEMESTER_ICON
        );
        addCompactMetric(
                grid,
                1,
                "Subjects",
                totalSubjects,
                SUBJECT_ICON
        );
        addCompactMetric(grid, 2, "Skills", totalSkills, SKILL_ICON);
        return grid;
    }

    private GridPane metricGrid(int columns) {
        GridPane grid = new GridPane();
        grid.setHgap(13);
        grid.setVgap(12);
        for (int index = 0; index < columns; index++) {
            ColumnConstraints constraint = new ColumnConstraints();
            constraint.setPercentWidth(100.0 / columns);
            constraint.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(constraint);
        }
        return grid;
    }

    private void addMetric(
            GridPane grid,
            int column,
            String title,
            Label value,
            String iconPath,
            String tone) {
        StackPane badge = iconBadge(iconPath, "admin-metric-icon-" + tone);
        Label titleLabel = new Label(title);
        titleLabel.setWrapText(true);
        titleLabel.getStyleClass().add("admin-metric-title");
        value.getStyleClass().add("admin-metric-value");
        VBox text = new VBox(5, titleLabel, value);
        text.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(text, Priority.ALWAYS);

        HBox card = new HBox(14, badge, text);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMaxWidth(Double.MAX_VALUE);
        card.getStyleClass().addAll(
                "admin-metric-card",
                "admin-metric-card-" + tone
        );
        grid.add(card, column, 0);
    }

    private void addCompactMetric(
            GridPane grid,
            int column,
            String title,
            Label value,
            String iconPath) {
        StackPane badge = iconBadge(iconPath, "admin-compact-icon");
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("admin-compact-title");
        value.getStyleClass().add("admin-compact-value");
        HBox text = new HBox(8, titleLabel, value);
        text.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(titleLabel, Priority.ALWAYS);

        HBox card = new HBox(10, badge, text);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMaxWidth(Double.MAX_VALUE);
        card.getStyleClass().add("admin-compact-card");
        grid.add(card, column, 0);
    }

    private HBox createPromotionPanel() {
        StackPane illustration = createEducationIllustration();
        Label title = new Label("Build a Better Engineering Future");
        title.setWrapText(true);
        title.getStyleClass().add("admin-promo-title");
        Label subtitle = new Label("Plan • Learn • Achieve");
        subtitle.getStyleClass().add("admin-promo-subtitle");

        Button action = new Button("Refresh overview");
        action.setId("admin-promo-refresh");
        action.getStyleClass().add("admin-promo-button");
        action.setGraphic(icon(REFRESH_ICON, "admin-promo-button-icon"));
        action.setOnAction(event -> loadOverview());

        VBox text = new VBox(9, title, subtitle, action);
        text.setAlignment(Pos.CENTER_LEFT);
        HBox panel = new HBox(13, illustration, text);
        panel.setAlignment(Pos.CENTER);
        panel.setPadding(new Insets(16));
        panel.getStyleClass().add("admin-promo-panel");
        return panel;
    }

    private StackPane createEducationIllustration() {
        Rectangle bottomBook = book("admin-book-blue");
        Rectangle middleBook = book("admin-book-light");
        Rectangle topBook = book("admin-book-green");
        VBox books = new VBox(0, bottomBook, middleBook, topBook);
        books.setAlignment(Pos.BOTTOM_CENTER);
        StackPane illustration = new StackPane(
                books,
                icon(CAP_ICON, "admin-promo-cap")
        );
        illustration.getStyleClass().add("admin-promo-illustration");
        StackPane.setAlignment(books, Pos.BOTTOM_CENTER);
        StackPane.setAlignment(illustration.getChildren().get(1), Pos.TOP_CENTER);
        illustration.getChildren().get(1).setTranslateY(7);
        return illustration;
    }

    private Rectangle book(String styleClass) {
        Rectangle book = new Rectangle(82, 13);
        book.getStyleClass().add(styleClass);
        book.setArcWidth(8);
        book.setArcHeight(8);
        return book;
    }

    private StackPane iconBadge(String path, String toneClass) {
        StackPane badge = new StackPane(icon(path, "admin-icon"));
        badge.getStyleClass().addAll("admin-icon-badge", toneClass);
        return badge;
    }

    private SVGPath icon(String path, String styleClass) {
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        icon.getStyleClass().add(styleClass);
        return icon;
    }

    private String profileName() {
        String name = session.name();
        return name == null || name.isBlank() ? "Admin" : name;
    }

    private String profileInitial() {
        return profileName().substring(0, 1).toUpperCase(Locale.ROOT);
    }

    private static Label metricValue(String id) {
        Label value = new Label("—");
        value.setId(id);
        value.getStyleClass().add("admin-metric-value");
        return value;
    }

    private void loadOverview() {
        if (requestInProgress) {
            return;
        }
        requestInProgress = true;
        refreshButton.setDisable(true);
        retryButton.setDisable(true);
        retryButton.setVisible(false);
        retryButton.setManaged(false);
        loadingIndicator.setVisible(true);
        loadingIndicator.setManaged(true);
        statusLabel.setText("Loading platform overview...");
        setStatusStyle("admin-status-muted");

        apiService.getOverview().whenComplete((overview, error) ->
                Platform.runLater(() -> {
                    requestInProgress = false;
                    refreshButton.setDisable(false);
                    retryButton.setDisable(false);
                    loadingIndicator.setVisible(false);
                    loadingIndicator.setManaged(false);

                    if (error != null) {
                        showError(error);
                        return;
                    }
                    showOverview(overview);
                })
        );
    }

    private void showOverview(AdminOverview overview) {
        NumberFormat numberFormat =
                NumberFormat.getIntegerInstance(Locale.getDefault());
        totalUsers.setText(numberFormat.format(overview.totalUsers()));
        totalBranches.setText(numberFormat.format(overview.totalBranches()));
        totalSemesters.setText(numberFormat.format(overview.totalSemesters()));
        totalSubjects.setText(numberFormat.format(overview.totalSubjects()));
        totalCareerPaths.setText(
                numberFormat.format(overview.totalCareerPaths())
        );
        totalSkills.setText(numberFormat.format(overview.totalSkills()));
        totalLearningResources.setText(
                numberFormat.format(overview.totalLearningResources())
        );
        statusLabel.setText("Live overview loaded from the platform database.");
        setStatusStyle("admin-status-success");
    }

    private void showError(Throwable error) {
        statusLabel.setText(AdminDashboardApiService.userMessage(error));
        setStatusStyle("admin-status-error");
        retryButton.setVisible(true);
        retryButton.setManaged(true);
    }

    private void setStatusStyle(String style) {
        statusLabel.getStyleClass().removeAll(
                "admin-status-muted",
                "admin-status-error",
                "admin-status-success"
        );
        statusLabel.getStyleClass().add(style);
    }
}
