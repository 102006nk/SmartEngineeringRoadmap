package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AdminOverview;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.AdminDashboardApiService;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;

import java.text.NumberFormat;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletionException;
import java.util.function.Function;

public final class ModernAdminDashboardView {

    private static final int PAGE_SCROLL_PIXELS = 42;

    private final AuthSession session;
    private final Runnable onSignOut;
    private final AdminDashboardApiService overviewApi;
    private final Function<String, Parent> moduleFactory;
    private final BorderPane root = new BorderPane();
    private final VBox sidebar = new VBox(18);
    private final VBox pageHost = new VBox();
    private final Label pageTitle = new Label();
    private final Label accountLabel = new Label();
    private final Button refreshButton = new Button("Refresh data");
    private final VBox overviewContent = new VBox(20);
    private TilePane overviewMetrics;
    private final Label overviewStatus = new Label("Loading dashboard data...");
    private final ProgressIndicator overviewProgress = new ProgressIndicator();
    private final Button overviewRetry = new Button("Try again");
    private final EnumMap<Section, Button> navigationButtons =
            new EnumMap<>(Section.class);
    private final Map<String, ModulePage> modulePages = new HashMap<>();
    private Label brandName;
    private Label brandCaption;
    private Label profileName;
    private Label profileRole;
    private Button signOutButton;

    private Section currentSection;
    private long overviewRequest;
    private SettingsView settingsView;

    public ModernAdminDashboardView(
            AuthSession session,
            Runnable onSignOut) {
        this(
                session,
                onSignOut,
                new AdminDashboardApiService(session),
                moduleKey ->
                        new AdminManagementModuleView(session, moduleKey).getView()
        );
    }

    ModernAdminDashboardView(
            AuthSession session,
            Runnable onSignOut,
            AdminDashboardApiService overviewApi,
            Function<String, Parent> moduleFactory) {
        this.session = Objects.requireNonNull(session, "session");
        this.onSignOut = Objects.requireNonNull(onSignOut, "onSignOut");
        this.overviewApi = Objects.requireNonNull(overviewApi, "overviewApi");
        this.moduleFactory = Objects.requireNonNull(moduleFactory, "moduleFactory");
        if (!"ADMIN".equalsIgnoreCase(session.role())) {
            throw new IllegalArgumentException(
                    "The Admin Dashboard requires an ADMIN session."
            );
        }

        root.setId("admin-v2-root");
        root.getStyleClass().addAll("screen-root", "admin-dashboard-root",
                "admin-v2-root");
        addStylesheet("/admin-dashboard-v2.css");
        root.setLeft(buildSidebar());
        root.setCenter(buildWorkspace());

        overviewRetry.setId("admin-v2-overview-retry");
        overviewRetry.getStyleClass().add("admin-v2-secondary-button");
        overviewRetry.setOnAction(event -> loadOverview());
        overviewContent.setId("admin-v2-overview-content");
        overviewContent.getStyleClass().add("admin-v2-page-content");
        overviewContent.setPadding(new Insets(24));
        ScrollPane overviewScroll = createPageScroll(
                overviewContent,
                "admin-v2-overview-scroll"
        );
        modulePages.put("OVERVIEW", new ModulePage(overviewScroll));
        showSection(Section.OVERVIEW);
        loadOverview();
        root.widthProperty().addListener((observable, oldWidth, newWidth) ->
                applyResponsiveLayout(newWidth.doubleValue()));
        applyResponsiveLayout(1240);
    }

    private VBox buildSidebar() {
        sidebar.setId("admin-v2-sidebar");
        sidebar.getStyleClass().add("admin-v2-sidebar");
        sidebar.setPadding(new Insets(22, 14, 18, 14));
        sidebar.setPrefWidth(238);
        sidebar.setMinWidth(190);

        VBox brand = new VBox(3);
        brand.getStyleClass().add("admin-v2-brand");
        brandName = new Label("Smart Engineering");
        brandName.getStyleClass().add("admin-v2-brand-name");
        brandCaption = new Label("ADMIN CONSOLE");
        brandCaption.getStyleClass().add("admin-v2-brand-caption");
        brand.getChildren().addAll(brandName, brandCaption);

        VBox navItems = new VBox(7);
        navItems.getStyleClass().add("admin-v2-navigation");
        for (Section section : Section.values()) {
            Button button = navigationButton(section);
            navigationButtons.put(section, button);
            navItems.getChildren().add(button);
        }
        ScrollPane navScroll = new ScrollPane(navItems);
        navScroll.setId("admin-v2-navigation-scroll");
        navScroll.setFitToWidth(true);
        navScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        navScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        navScroll.getStyleClass().add("admin-v2-navigation-scroll");
        VBox.setVgrow(navScroll, Priority.ALWAYS);

        VBox profile = new VBox(3);
        profile.getStyleClass().add("admin-v2-profile");
        profileName = new Label(session.name() == null || session.name().isBlank()
                ? "Administrator" : session.name());
        profileName.setId("admin-v2-profile-name");
        profileName.getStyleClass().add("admin-v2-profile-name");
        profileRole = new Label("Administrator");
        profileRole.getStyleClass().add("admin-v2-profile-role");
        profile.getChildren().addAll(profileName, profileRole);

        signOutButton = new Button("Sign out");
        signOutButton.setId("admin-v2-sign-out");
        signOutButton.getStyleClass().add("admin-v2-signout-button");
        signOutButton.setMaxWidth(Double.MAX_VALUE);
        signOutButton.setOnAction(event -> {
            if (confirmSettingsNavigation()) {
                onSignOut.run();
            }
        });
        sidebar.getChildren().addAll(brand, navScroll, profile, signOutButton);
        return sidebar;
    }

    private Button navigationButton(Section section) {
        Button button = new Button(section.title);
        button.setId(section.id);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setTooltip(new Tooltip(section.title));
        button.getStyleClass().add("admin-v2-nav-button");
        button.setOnAction(event -> showSection(section));
        return button;
    }

    private BorderPane buildWorkspace() {
        BorderPane workspace = new BorderPane();
        workspace.getStyleClass().add("admin-v2-workspace");
        HBox header = new HBox(16);
        header.setId("admin-v2-header");
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("admin-v2-header");
        header.setPadding(new Insets(20, 28, 18, 28));

        VBox titleBlock = new VBox(4);
        pageTitle.setId("admin-v2-page-title");
        pageTitle.getStyleClass().add("admin-v2-page-title");
        Label breadcrumb = new Label("ADMINISTRATION");
        breadcrumb.getStyleClass().add("admin-v2-breadcrumb");
        titleBlock.getChildren().addAll(breadcrumb, pageTitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        refreshButton.setId("admin-v2-refresh");
        refreshButton.getStyleClass().add("admin-v2-primary-button");
        refreshButton.setOnAction(event -> loadOverview());
        accountLabel.setText(session.email() == null ? "" : session.email());
        accountLabel.getStyleClass().add("admin-v2-account-label");
        header.getChildren().addAll(
                titleBlock, spacer, accountLabel, refreshButton);

        pageHost.setId("admin-v2-page-host");
        pageHost.getStyleClass().add("admin-v2-page-host");
        VBox.setVgrow(pageHost, Priority.ALWAYS);
        workspace.setTop(header);
        workspace.setCenter(pageHost);
        return workspace;
    }

    private void showSection(Section section) {
        Objects.requireNonNull(section, "section");
        if (section == currentSection) {
            if (section == Section.OVERVIEW) {
                loadOverview();
            }
            return;
        }
        if (!confirmSettingsNavigation()) {
            return;
        }

        currentSection = section;
        pageTitle.setText(section.title);
        refreshButton.setVisible(section == Section.OVERVIEW);
        refreshButton.setManaged(section == Section.OVERVIEW);
        navigationButtons.values().forEach(button ->
                button.getStyleClass().remove("admin-v2-nav-button-active"));
        Button selected = navigationButtons.get(section);
        if (selected != null) {
            selected.getStyleClass().add("admin-v2-nav-button-active");
        }

        switch (section) {
            case OVERVIEW -> {
                pageHost.getChildren().setAll(modulePages.get("OVERVIEW").scrollPane);
                VBox.setVgrow(modulePages.get("OVERVIEW").scrollPane,
                        Priority.ALWAYS);
            }
            case USERS -> showModulePage("USER_MANAGEMENT");
            case BRANCHES -> showModulePage("BRANCH_MANAGEMENT");
            case SEMESTERS -> showModulePage("SEMESTER_MANAGEMENT");
            case SUBJECTS -> showModulePage("SUBJECT_MANAGEMENT");
            case CAREERS -> showModulePage("CAREER_MANAGEMENT");
            case ROADMAPS -> showModulePage("ROADMAP_MANAGEMENT");
            case ROADMAP_ITEMS -> showModulePage("ROADMAP_ITEMS_MANAGEMENT");
            case SKILLS -> showModulePage("SKILLS_MANAGEMENT");
            case LEARNING_RESOURCES ->
                    showModulePage("LEARNING_RESOURCE_MANAGEMENT");
            case STUDENT_PROGRESS -> showModulePage("STUDENT_PROGRESS");
            case ACTIVITY_LOGS -> showModulePage("ACTIVITY_LOGS");
            case REPORTS -> showModulePage("REPORTS");
            case SETTINGS -> showSettings();
        }
    }

    private void showModulePage(String moduleKey) {
        ModulePage page = modulePages.computeIfAbsent(
                moduleKey,
                this::createModulePage
        );
        pageHost.getChildren().setAll(page.scrollPane);
        VBox.setVgrow(page.scrollPane, Priority.ALWAYS);
    }

    private ModulePage createModulePage(String moduleKey) {
        Parent moduleView = Objects.requireNonNull(
                moduleFactory.apply(moduleKey),
                "The admin module view must not be null."
        );
        VBox pageContent = new VBox(18);
        pageContent.getStyleClass().add("admin-v2-page-content");
        pageContent.setPadding(new Insets(20, 26, 30, 26));

        if ("STUDENT_PROGRESS".equals(moduleKey)) {
            Label scopeNote = new Label(
                    "Progress data is read from student profiles, task completion, "
                            + "and resource activity."
            );
            scopeNote.setWrapText(true);
            scopeNote.getStyleClass().add("admin-v2-scope-note");
            pageContent.getChildren().add(scopeNote);
        }
        pageContent.getChildren().add(moduleView);
        VBox.setVgrow(moduleView, Priority.ALWAYS);
        ScrollPane scrollPane = createPageScroll(
                pageContent,
                "admin-v2-scroll-" + moduleKey.toLowerCase().replace('_', '-')
        );
        return new ModulePage(scrollPane);
    }

    void applyResponsiveLayout(double width) {
        boolean compact = width < 1100;
        sidebar.setPrefWidth(compact ? 72 : 238);
        sidebar.setMinWidth(compact ? 72 : 190);
        sidebar.setPadding(compact
                ? new Insets(18, 8, 14, 8)
                : new Insets(22, 14, 18, 14));
        brandName.setVisible(!compact);
        brandName.setManaged(!compact);
        brandCaption.setVisible(!compact);
        brandCaption.setManaged(!compact);
        profileName.setVisible(!compact);
        profileName.setManaged(!compact);
        profileRole.setVisible(!compact);
        profileRole.setManaged(!compact);
        accountLabel.setVisible(!compact);
        accountLabel.setManaged(!compact);
        signOutButton.setText(compact ? "Exit" : "Sign out");
        for (Section section : Section.values()) {
            Button button = navigationButtons.get(section);
            button.setText(compact ? section.compactTitle : section.title);
            button.setAlignment(compact ? Pos.CENTER : Pos.CENTER_LEFT);
        }
        if (overviewMetrics != null) {
            overviewMetrics.setPrefColumns(compact ? 2 : 4);
            overviewMetrics.setPrefTileWidth(compact ? 200 : 220);
        }
    }

    private void showSettings() {
        if (settingsView == null) {
            settingsView = new SettingsView(session, () -> { }, onSignOut);
        }
        Node view = settingsView.getView();
        pageHost.getChildren().setAll(view);
        VBox.setVgrow(view, Priority.ALWAYS);
    }

    private boolean confirmSettingsNavigation() {
        return settingsView == null
                || currentSection != Section.SETTINGS
                || settingsView.confirmNavigation();
    }

    private ScrollPane createPageScroll(Parent content, String id) {
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setId(id);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setPannable(false);
        scrollPane.getStyleClass().add("admin-v2-page-scroll");
        scrollPane.addEventFilter(ScrollEvent.SCROLL, event -> {
            if ((event.getDeltaY() == 0 && event.getTextDeltaY() == 0)
                    || !scrollPane.isVisible()
                    || originatedInTable(event.getTarget())) {
                return;
            }
            double viewportHeight = scrollPane.getViewportBounds().getHeight();
            double contentHeight = content.getBoundsInLocal().getHeight();
            double scrollableHeight = contentHeight - viewportHeight;
            if (scrollableHeight <= 0) {
                return;
            }
            double pixels = event.getTextDeltaY() != 0
                    ? event.getTextDeltaY() * PAGE_SCROLL_PIXELS
                    : event.getDeltaY();
            double range = scrollPane.getVmax() - scrollPane.getVmin();
            double next = scrollPane.getVvalue()
                    - pixels / scrollableHeight * range;
            double clamped = Math.max(scrollPane.getVmin(),
                    Math.min(scrollPane.getVmax(), next));
            if (Math.abs(clamped - scrollPane.getVvalue()) > 0.0001) {
                scrollPane.setVvalue(clamped);
                event.consume();
            }
        });
        return scrollPane;
    }

    private boolean originatedInTable(Object target) {
        if (!(target instanceof Node node)) {
            return false;
        }
        Node current = node;
        while (current != null) {
            if (current instanceof javafx.scene.control.TableView<?>) {
                return true;
            }
            current = current.getParent();
        }
        return false;
    }

    private void loadOverview() {
        long request = ++overviewRequest;
        overviewStatus.setText("Loading dashboard data...");
        overviewStatus.getStyleClass().remove("admin-v2-error-text");
        overviewProgress.setVisible(true);
        overviewProgress.setManaged(true);
        overviewRetry.setVisible(false);
        overviewRetry.setManaged(false);
        overviewContent.getChildren().setAll(
                overviewIntro(),
                overviewStatus,
                overviewProgress
        );

        try {
            overviewApi.getOverview().whenComplete((overview, error) ->
                    Platform.runLater(() -> {
                        if (request != overviewRequest) {
                            return;
                        }
                        if (error != null) {
                            showOverviewError(error);
                            return;
                        }
                        if (overview == null) {
                            showOverviewError(new CompletionException(
                                    new IllegalStateException(
                                            "The server returned no overview."
                                    )
                            ));
                            return;
                        }
                        showOverview(overview);
                    })
            );
        } catch (RuntimeException error) {
            showOverviewError(error);
        }
    }

    private Node overviewIntro() {
        VBox intro = new VBox(5);
        Label heading = new Label("Your administration overview");
        heading.getStyleClass().add("admin-v2-section-heading");
        Label description = new Label(
                "A live snapshot of the data managed by this workspace."
        );
        description.getStyleClass().add("admin-v2-muted-text");
        intro.getChildren().addAll(heading, description);
        return intro;
    }

    private void showOverview(AdminOverview overview) {
        overviewProgress.setVisible(false);
        overviewProgress.setManaged(false);
        overviewStatus.setText("Data is up to date.");
        overviewStatus.getStyleClass().remove("admin-v2-error-text");

        overviewMetrics = new TilePane();
        overviewMetrics.setId("admin-v2-overview-metrics");
        overviewMetrics.getStyleClass().add("admin-v2-metrics");
        overviewMetrics.setHgap(14);
        overviewMetrics.setVgap(14);
        overviewMetrics.setPrefColumns(root.getWidth() < 1100 ? 2 : 4);
        overviewMetrics.setPrefTileWidth(root.getWidth() < 1100 ? 200 : 220);
        overviewMetrics.setTileAlignment(Pos.CENTER_LEFT);
        overviewMetrics.getChildren().addAll(
                metricCard("Users", overview.totalUsers(), "Users"),
                metricCard("Branches", overview.totalBranches(), "Branches"),
                metricCard("Semesters", overview.totalSemesters(), "Semesters"),
                metricCard("Subjects", overview.totalSubjects(), "Subjects"),
                metricCard("Career paths", overview.totalCareerPaths(),
                        "Career paths"),
                metricCard("Skills", overview.totalSkills(), "Skills"),
                metricCard("Learning resources", overview.totalLearningResources(),
                        "Learning resources")
        );
        overviewContent.getChildren().setAll(
                overviewIntro(),
                overviewStatus,
                overviewMetrics
        );
    }

    private Node metricCard(String title, long value, String id) {
        VBox card = new VBox(9);
        card.setId("admin-v2-metric-" + id.toLowerCase().replace(' ', '-'));
        card.getStyleClass().add("admin-v2-metric-card");
        card.setMinWidth(180);
        card.setPrefWidth(220);
        Label metricValue = new Label(NumberFormat.getIntegerInstance().format(value));
        metricValue.getStyleClass().add("admin-v2-metric-value");
        Label metricTitle = new Label(title);
        metricTitle.getStyleClass().add("admin-v2-metric-title");
        card.getChildren().addAll(metricValue, metricTitle);
        return card;
    }

    private void showOverviewError(Throwable error) {
        overviewProgress.setVisible(false);
        overviewProgress.setManaged(false);
        overviewStatus.setText(AdminDashboardApiService.userMessage(error));
        if (!overviewStatus.getStyleClass().contains("admin-v2-error-text")) {
            overviewStatus.getStyleClass().add("admin-v2-error-text");
        }
        overviewRetry.setVisible(true);
        overviewRetry.setManaged(true);
        overviewContent.getChildren().setAll(
                overviewIntro(),
                overviewStatus,
                overviewRetry
        );
    }

    private void addStylesheet(String path) {
        var stylesheet = Objects.requireNonNull(
                getClass().getResource(path),
                "Required Admin Dashboard stylesheet is missing: " + path
        );
        root.getStylesheets().add(stylesheet.toExternalForm());
    }

    public Parent getView() {
        return root;
    }

    private record ModulePage(ScrollPane scrollPane) {
    }

    private enum Section {
        OVERVIEW("Dashboard Overview", "Home", "admin-v2-nav-overview"),
        USERS("User Management", "Users", "admin-v2-nav-users"),
        BRANCHES("Branch Management", "Branches", "admin-v2-nav-branches"),
        SEMESTERS("Semester Management", "Semesters", "admin-v2-nav-semesters"),
        SUBJECTS("Subject Management", "Subjects", "admin-v2-nav-subjects"),
        CAREERS("Career Management", "Careers", "admin-v2-nav-careers"),
        ROADMAPS("Roadmap Management", "Roadmaps", "admin-v2-nav-roadmaps"),
        ROADMAP_ITEMS("Roadmap Items", "Items", "admin-v2-nav-roadmap-items"),
        SKILLS("Skills Management", "Skills", "admin-v2-nav-skills"),
        LEARNING_RESOURCES(
                "Learning Resources",
                "Resources",
                "admin-v2-nav-learning-resources"
        ),
        STUDENT_PROGRESS(
                "Student Progress Monitoring",
                "Progress",
                "admin-v2-nav-student-progress"
        ),
        ACTIVITY_LOGS("Activity Logs", "Activity", "admin-v2-nav-activity-logs"),
        REPORTS("Reports", "Reports", "admin-v2-nav-reports"),
        SETTINGS("Admin Settings", "Settings", "admin-v2-nav-settings");

        private final String title;
        private final String compactTitle;
        private final String id;

        Section(String title, String compactTitle, String id) {
            this.title = title;
            this.compactTitle = compactTitle;
            this.id = id;
        }
    }
}
