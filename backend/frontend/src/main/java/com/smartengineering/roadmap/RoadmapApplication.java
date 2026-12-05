package com.smartengineering.roadmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import com.smartengineering.roadmap.api.BackendApiException;
import com.smartengineering.roadmap.api.BackendHttpClient;
import com.smartengineering.roadmap.api.AuthApiClient;
import com.smartengineering.roadmap.api.AuthResponse;
import com.smartengineering.roadmap.api.BookmarksApiClient;
import com.smartengineering.roadmap.api.LearningResourceDto;
import com.smartengineering.roadmap.api.LearningResourcesApiClient;
import com.smartengineering.roadmap.api.ResourceProgressApiClient;
import com.smartengineering.roadmap.api.StudentResourceProgressDto;
import com.smartengineering.roadmap.api.StudyScheduleApiClient;
import com.smartengineering.roadmap.api.StudyTaskDto;
import com.smartengineering.roadmap.api.StudyTasksApiClient;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.Tooltip;
import javafx.scene.control.Alert;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

public class RoadmapApplication extends Application {
    private static final String[] BRANCHES = {
        "Computer Engineering",
        "Electronics & Communication",
        "Mechanical Engineering",
        "Civil Engineering"
    };

    private final BackendHttpClient backendHttpClient = BackendHttpClient.fromEnvironment();
    private final AuthApiClient authApi = new AuthApiClient(backendHttpClient);
    private final LearningResourcesApiClient learningResourcesApi = new LearningResourcesApiClient(backendHttpClient);
    private final BookmarksApiClient bookmarksApi = new BookmarksApiClient(backendHttpClient);
    private final ResourceProgressApiClient resourceProgressApi = new ResourceProgressApiClient(backendHttpClient);
    private final StudyScheduleApiClient studyScheduleApi = new StudyScheduleApiClient(backendHttpClient);
    private final StudyTasksApiClient studyTasksApi = new StudyTasksApiClient(backendHttpClient);
    private final Map<String, Label> dashboardMetricValues = new HashMap<>();

    private BorderPane shell;
    private VBox pageContent;
    private Label pageTitle;
    private Label pageSubtitle;
    private ComboBox<String> branchSelector;
    private ComboBox<Integer> yearSelector;
    private ComboBox<Integer> semesterSelector;
    private TextField resourceSearch;
    private ComboBox<String> resourceType;
    private ComboBox<SubjectFilter> resourceSubject;
    private ComboBox<String> resourceDifficulty;
    private Label backendStatus;
    private Label pageNotice;
    private Label progressRingLabel;
    private Label progressDetailLabel;
    private Label todaySummaryLabel;
    private VBox todayTaskList;
    private VBox resourceList;
    private VBox roadmapTaskList;
    private VBox progressTaskList;
    private VBox progressResourceList;
    private PauseTransition resourceSearchDelay;
    private Set<Integer> bookmarkedResourceIds = Set.of();
    private Map<Integer, String> resourceStatuses = Map.of();
    private String currentPage = "Dashboard";

    @Override
    public void start(Stage stage) {
        shell = new BorderPane();
        shell.getStyleClass().add("app-root");
        shell.setLeft(createSidebar());

        VBox main = new VBox(0);
        main.getStyleClass().add("main-area");
        main.getChildren().addAll(createHeader(), createPageViewport());
        shell.setCenter(main);

        Scene scene = new Scene(shell, 1440, 900);
        scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
        stage.setTitle("Smart Engineering Roadmap");
        stage.setMinWidth(1120);
        stage.setMinHeight(740);
        stage.setScene(scene);
        stage.show();
        if (!authenticate(stage)) {
            stage.close();
            return;
        }
        resourceSearchDelay = new PauseTransition(Duration.millis(350));
        resourceSearchDelay.setOnFinished(event -> loadResources());
        showPage("Dashboard");
        checkBackendConnection();
    }

    private boolean authenticate(Stage owner) {
        while (true) {
            TextField email = new TextField();
            email.setPromptText("Email address");
            PasswordField password = new PasswordField();
            password.setPromptText("Password");

            GridPane form = new GridPane();
            form.setHgap(10);
            form.setVgap(10);
            form.addRow(0, new Label("Email"), email);
            form.addRow(1, new Label("Password"), password);

            ButtonType signIn = new ButtonType("Sign in", ButtonBar.ButtonData.OK_DONE);
            ButtonType register = new ButtonType("Create account", ButtonBar.ButtonData.OTHER);
            ButtonType cancel = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.initOwner(owner);
            dialog.setTitle("Sign in to Smart Engineering Roadmap");
            dialog.setHeaderText("Use your roadmap account to continue.");
            dialog.getDialogPane().setContent(form);
            dialog.getDialogPane().getButtonTypes().addAll(signIn, register, cancel);

            ButtonType selected = dialog.showAndWait().orElse(cancel);
            if (selected == cancel) {
                return false;
            }

            try {
                AuthResponse response;
                if (selected == register) {
                    TextInputDialog namePrompt = new TextInputDialog();
                    namePrompt.initOwner(owner);
                    namePrompt.setTitle("Create your account");
                    namePrompt.setHeaderText("Enter your name");
                    namePrompt.setContentText("Name:");
                    var name = namePrompt.showAndWait();
                    if (name.isEmpty()) {
                        continue;
                    }
                    response = authApi.register(
                            name.get(), email.getText(), password.getText()).join();
                } else {
                    response = authApi.login(email.getText(), password.getText()).join();
                }
                backendHttpClient.setBearerToken(response.token());
                return true;
            } catch (CompletionException exception) {
                Throwable cause = exception.getCause() == null
                        ? exception : exception.getCause();
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.initOwner(owner);
                alert.setTitle("Authentication failed");
                alert.setHeaderText("Could not sign in");
                alert.setContentText(cause.getMessage());
                alert.showAndWait();
            }
        }
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(0);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(244);
        sidebar.setMinWidth(224);

        HBox brand = new HBox(12);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.getStyleClass().add("brand");
        StackPane brandMark = new StackPane(new Label("S"));
        brandMark.getStyleClass().add("brand-mark");
        Label brandName = new Label("Pathfinder");
        brandName.getStyleClass().add("brand-name");
        brand.getChildren().addAll(brandMark, brandName);

        VBox profile = new VBox(4,
            new Label("STUDENT WORKSPACE"),
            new Label("Your engineering journey"));
        profile.getStyleClass().add("sidebar-profile");
        profile.getChildren().get(0).getStyleClass().add("eyebrow");
        profile.getChildren().get(1).getStyleClass().add("sidebar-profile-name");

        Label navLabel = new Label("LEARNING");
        navLabel.getStyleClass().addAll("eyebrow", "nav-label");
        VBox navigation = new VBox(7);
        navigation.getChildren().addAll(
            navButton("Dashboard", "▦"),
            navButton("My roadmap", "⌁"),
            navButton("Skills", "◇"),
            navButton("Resources", "▤"),
            navButton("Study progress", "◷")
        );

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        VBox sidebarFoot = new VBox(8,
            new Separator(),
            new Label("BUILT FOR YOUR NEXT MILESTONE"),
            new Label("Plan with purpose. Learn with direction."));
        sidebarFoot.getStyleClass().add("sidebar-foot");
        sidebarFoot.getChildren().get(1).getStyleClass().add("eyebrow");
        sidebarFoot.getChildren().get(2).getStyleClass().add("sidebar-foot-note");

        sidebar.getChildren().addAll(brand, profile, navLabel, navigation, spacer, sidebarFoot);
        return sidebar;
    }

    private Button navButton(String title, String icon) {
        Label glyph = new Label(icon);
        glyph.getStyleClass().add("nav-icon");
        Label text = new Label(title);
        text.getStyleClass().add("nav-text");
        HBox content = new HBox(13, glyph, text);
        content.setAlignment(Pos.CENTER_LEFT);
        Button button = new Button();
        button.setGraphic(content);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.getStyleClass().add("nav-button");
        if (title.equals(currentPage)) {
            button.getStyleClass().add("nav-button-active");
        }
        button.setOnAction(event -> showPage(title));
        return button;
    }

    private VBox createHeader() {
        pageTitle = new Label();
        pageTitle.getStyleClass().add("page-title");
        pageSubtitle = new Label();
        pageSubtitle.getStyleClass().add("page-subtitle");
        VBox pageHeading = new VBox(4, pageTitle, pageSubtitle);

        branchSelector = new ComboBox<>();
        branchSelector.getItems().addAll(BRANCHES);
        branchSelector.setValue(BRANCHES[0]);
        branchSelector.setPrefWidth(214);
        branchSelector.setPromptText("Engineering branch");
        branchSelector.setTooltip(new Tooltip(
            "Display preference only. The backend uses the authenticated student's saved profile."));

        yearSelector = new ComboBox<>();
        yearSelector.getItems().addAll(1, 2, 3, 4);
        yearSelector.setValue(3);
        yearSelector.setPrefWidth(96);

        semesterSelector = new ComboBox<>();
        semesterSelector.getItems().addAll(1, 2);
        semesterSelector.setValue(1);
        semesterSelector.setPrefWidth(118);

        branchSelector.setOnAction(event -> refreshPage());
        yearSelector.setOnAction(event -> refreshPage());
        semesterSelector.setOnAction(event -> refreshPage());

        Label branchLabel = new Label("BRANCH");
        branchLabel.getStyleClass().add("selector-label");
        VBox branchPicker = new VBox(5, branchLabel, branchSelector);
        Label yearLabel = new Label("YEAR");
        yearLabel.getStyleClass().add("selector-label");
        VBox yearPicker = new VBox(5, yearLabel, yearSelector);
        Label semesterLabel = new Label("SEMESTER");
        semesterLabel.getStyleClass().add("selector-label");
        VBox semesterPicker = new VBox(5, semesterLabel, semesterSelector);

        backendStatus = new Label("●  CHECKING BACKEND");
        backendStatus.getStyleClass().add("demo-badge");
        backendStatus.setTooltip(new Tooltip("Backend status is checked through GET /api/resources."));

        HBox controls = new HBox(12, branchPicker, yearPicker, semesterPicker, backendStatus);
        controls.setAlignment(Pos.CENTER_RIGHT);

        HBox header = new HBox(24, pageHeading, controls);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(pageHeading, Priority.ALWAYS);
        header.getStyleClass().add("topbar");
        return new VBox(header, new Separator());
    }

    private ScrollPane createPageViewport() {
        pageContent = new VBox(22);
        pageContent.getStyleClass().add("page-content");
        ScrollPane scrollPane = new ScrollPane(pageContent);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("page-scroll");
        return scrollPane;
    }

    private void showPage(String page) {
        currentPage = page;
        pageTitle.setText(page);
        pageSubtitle.setText("Computer Engineering  ·  Year 3  ·  Semester 1");
        refreshPage();
    }

    private void refreshPage() {
        if (pageContent == null) {
            return;
        }
        String branch = branchSelector.getValue();
        int year = yearSelector.getValue();
        int semester = (year - 1) * 2 + semesterSelector.getValue();
        pageSubtitle.setText(branch + "  ·  Year " + year + "  ·  Semester " + semester);
        List<javafx.scene.Node> content = switch (currentPage) {
            case "My roadmap" -> roadmapPage();
            case "Skills" -> skillsPage();
            case "Resources" -> resourcesPage();
            case "Study progress" -> progressPage();
            default -> dashboardPage();
        };
        pageNotice = new Label();
        pageNotice.getStyleClass().add("api-notice");
        pageNotice.setVisible(false);
        pageNotice.setManaged(false);
        pageContent.getChildren().setAll(pageNotice);
        pageContent.getChildren().addAll(content);
        shell.setLeft(createSidebar());

        switch (currentPage) {
            case "Dashboard" -> loadDashboardData();
            case "My roadmap" -> loadRoadmapTasks();
            case "Resources" -> loadResources();
            case "Skills" -> showNotice(
                    "Skills are not exposed by the current backend API, so no sample student skill data is shown.", false);
            case "Study progress" -> loadProgressData();
            default -> {
            }
        }
    }

    private void checkBackendConnection() {
        learningResourcesApi.getResources(null, null, null, null)
                .whenComplete((resources, error) -> Platform.runLater(() -> {
                    if (error == null) {
                        backendStatus.setText("●  BACKEND ONLINE");
                        backendStatus.getStyleClass().remove("demo-badge");
                        backendStatus.getStyleClass().add("backend-online");
                        backendStatus.setTooltip(new Tooltip("GET /api/resources succeeded."));
                    } else {
                        backendStatus.setText("●  BACKEND OFFLINE");
                        backendStatus.getStyleClass().remove("demo-badge");
                        backendStatus.getStyleClass().add("backend-offline");
                        backendStatus.setTooltip(new Tooltip(errorMessage(error)));
                    }
                }));
    }

    private void showNotice(String message, boolean error) {
        if (pageNotice == null) {
            return;
        }
        pageNotice.setText(message);
        pageNotice.getStyleClass().removeAll("api-notice-error", "api-notice-info");
        pageNotice.getStyleClass().add(error ? "api-notice-error" : "api-notice-info");
        pageNotice.setManaged(true);
        pageNotice.setVisible(true);
    }

    private void clearNotice() {
        if (pageNotice != null) {
            pageNotice.setText("");
            pageNotice.setVisible(false);
            pageNotice.setManaged(false);
        }
    }

    private String errorMessage(Throwable error) {
        Throwable cause = error;
        while (cause instanceof CompletionException && cause.getCause() != null) {
            cause = cause.getCause();
        }
        if (cause instanceof BackendApiException apiException) {
            if (apiException.getStatusCode() == 503 || apiException.getStatusCode() == 401) {
                return "Backend requires an authenticated student profile: " + apiException.getMessage();
            }
            return apiException.getMessage();
        }
        return "Cannot reach the backend at " + backendHttpClient.baseAddress() + ". " + cause.getMessage();
    }

    private List<javafx.scene.Node> dashboardPage() {
        List<javafx.scene.Node> nodes = new ArrayList<>();

        HBox welcome = new HBox(16);
        welcome.setAlignment(Pos.CENTER_LEFT);
        VBox welcomeText = new VBox(5,
            new Label("Your learning dashboard"),
            new Label("Live figures appear when the backend has student data for the authenticated account."));
        welcomeText.getChildren().get(0).getStyleClass().add("welcome-title");
        welcomeText.getChildren().get(1).getStyleClass().add("welcome-subtitle");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button roadmapButton = primaryButton("View my roadmap");
        roadmapButton.setOnAction(event -> showPage("My roadmap"));
        welcome.getChildren().addAll(welcomeText, spacer, roadmapButton);
        nodes.add(welcome);

        GridPane metrics = new GridPane();
        metrics.setHgap(16);
        metrics.setVgap(16);
        setEqualColumnWidths(metrics, 4);
        dashboardMetricValues.clear();
        metrics.add(dynamicStatCard("completedTasks", "COMPLETED TASKS", "—",
                "From your study task list", "mint", "✓"), 0, 0);
        metrics.add(dynamicStatCard("pendingTasks", "PENDING TASKS", "—",
                "Across your active schedule", "blue", "◷"), 1, 0);
        metrics.add(dynamicStatCard("completedResources", "COMPLETED RESOURCES", "—",
                "Tracked learning resources", "violet", "◇"), 2, 0);
        metrics.add(dynamicStatCard("bookmarks", "BOOKMARKS", "—",
                "Saved learning resources", "amber", "▤"), 3, 0);
        nodes.add(metrics);

        HBox overview = new HBox(18, semesterOverviewCard(), weeklyPlanCard());
        HBox.setHgrow(overview.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(overview.getChildren().get(1), Priority.ALWAYS);
        ((Region) overview.getChildren().get(0)).setMaxWidth(Double.MAX_VALUE);
        ((Region) overview.getChildren().get(1)).setMaxWidth(Double.MAX_VALUE);
        nodes.add(overview);

        HBox subjectsHeading = sectionHeading(
                "Subject roadmap", "The backend does not currently expose a subject REST endpoint");
        Button seeAll = textButton("See full roadmap  →");
        seeAll.setOnAction(event -> showPage("My roadmap"));
        ((Region) subjectsHeading.getChildren().get(0)).setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(subjectsHeading.getChildren().get(0), Priority.ALWAYS);
        subjectsHeading.getChildren().add(seeAll);
        nodes.add(subjectsHeading);
        nodes.add(subjectCards());
        return nodes;
    }

    private VBox semesterOverviewCard() {
        VBox card = card();
        card.setSpacing(18);
        card.getChildren().addAll(
            cardHeading("Resource progress", "Calculated from your saved progress records"),
            new Separator()
        );
        HBox completion = new HBox(16);
        completion.setAlignment(Pos.CENTER_LEFT);
        StackPane ring = new StackPane();
        ring.getStyleClass().add("progress-ring");
        progressRingLabel = new Label("—");
        progressRingLabel.getStyleClass().add("ring-label");
        ring.getChildren().add(progressRingLabel);
        progressDetailLabel = new Label("Waiting for progress data from the backend.");
        VBox details = new VBox(8, new Label("Completion among tracked resources"), progressDetailLabel);
        details.getChildren().get(0).getStyleClass().add("body-strong");
        progressDetailLabel.getStyleClass().add("body-muted");
        progressDetailLabel.setWrapText(true);
        completion.getChildren().addAll(ring, details);

        HBox streak = new HBox(10,
            chip("LIVE BACKEND DATA", "chip-mint"),
            chip("PROFILE REQUIRED", "chip-blue"));
        card.getChildren().addAll(completion, streak);
        return card;
    }

    private VBox weeklyPlanCard() {
        VBox card = card();
        card.setSpacing(13);
        todaySummaryLabel = new Label("Loading today's schedule...");
        todaySummaryLabel.getStyleClass().add("body-muted");
        todayTaskList = new VBox(10);
        card.getChildren().addAll(
                cardHeading("Today's study plan", "Loaded from /api/study-schedule/today"),
                todaySummaryLabel, todayTaskList);
        Button openSchedule = textButton("Open study progress  →");
        openSchedule.setOnAction(event -> showPage("Study progress"));
        card.getChildren().add(openSchedule);
        return card;
    }

    private VBox subjectCards() {
        VBox list = new VBox(12);
        list.getChildren().add(unavailableCard(
                "Subject catalog is not exposed by the current REST API.",
                "The branch and semester selectors remain display preferences. The authenticated student profile controls backend scheduling."));
        return list;
    }

    private List<javafx.scene.Node> roadmapPage() {
        List<javafx.scene.Node> nodes = new ArrayList<>();
        nodes.add(pageIntro("Your study roadmap",
            "Upcoming items are loaded from your active backend roadmap."));
        Button generate = primaryButton("Generate study schedule");
        generate.setOnAction(event -> generateSchedule());
        nodes.add(generate);
        nodes.add(sectionHeading("Upcoming roadmap tasks", "GET /api/study-schedule/upcoming"));
        roadmapTaskList = new VBox(12);
        nodes.add(roadmapTaskList);
        nodes.add(unavailableCard(
                "Subject milestones and roadmap editing are not exposed by the current REST API.",
                "This screen displays actual scheduled roadmap items only; it does not fabricate curriculum progress."));
        return nodes;
    }

    private List<javafx.scene.Node> skillsPage() {
        List<javafx.scene.Node> nodes = new ArrayList<>();
        nodes.add(pageIntro("Build skills that travel with you",
            "Skill data is shown only when the backend provides it."));
        nodes.add(unavailableCard(
                "The backend currently has no skills endpoint or student skill-progress table.",
                "No sample skills or progress percentages are presented as real student data."));
        return nodes;
    }

    private List<javafx.scene.Node> resourcesPage() {
        List<javafx.scene.Node> nodes = new ArrayList<>();
        nodes.add(pageIntro("Learning resources",
            "Resources are loaded from GET /api/resources; bookmark and progress actions use the existing backend routes."));

        resourceSearch = new TextField();
        resourceSearch.setPromptText("Search backend resources...");
        resourceSearch.getStyleClass().add("resource-search");
        resourceType = new ComboBox<>();
        resourceType.getItems().addAll("All types", "Course", "Video", "Documentation", "Practice");
        resourceType.setValue("All types");
        resourceType.setPrefWidth(180);
        resourceSubject = new ComboBox<>();
        resourceSubject.getItems().setAll(new SubjectFilter(null, "All Subjects"));
        resourceSubject.setValue(resourceSubject.getItems().get(0));
        resourceSubject.setPrefWidth(180);
        resourceDifficulty = new ComboBox<>();
        resourceDifficulty.getItems().addAll(
                "All Difficulties", "Beginner", "Intermediate", "Advanced");
        resourceDifficulty.setValue("All Difficulties");
        resourceDifficulty.setPrefWidth(180);
        HBox filters = new HBox(12, resourceSearch, resourceSubject, resourceDifficulty, resourceType);
        HBox.setHgrow(resourceSearch, Priority.ALWAYS);
        resourceSearch.textProperty().addListener((observable, oldValue, newValue) -> resourceSearchDelay.playFromStart());
        resourceSubject.setOnAction(event -> loadResources());
        resourceDifficulty.setOnAction(event -> loadResources());
        resourceType.setOnAction(event -> loadResources());
        nodes.add(filters);
        nodes.add(sectionHeading("Resource catalog", "Search is sent to the backend; type filtering is applied to returned resources"));

        resourceList = new VBox(12);
        resourceList.setId("resource-list");
        nodes.add(resourceList);
        loadSubjectOptions();
        return nodes;
    }

    private List<javafx.scene.Node> progressPage() {
        List<javafx.scene.Node> nodes = new ArrayList<>();
        nodes.add(pageIntro("Small consistent steps add up",
            "Task and resource progress is loaded from the authenticated backend endpoints."));

        dashboardMetricValues.clear();
        HBox stats = new HBox(16,
            dynamicStatCard("progressCompletedTasks", "COMPLETED TASKS", "Loading…",
                    "GET /api/tasks/completed/count", "blue", "✓"),
            dynamicStatCard("progressPendingTasks", "PENDING TASKS", "Loading…",
                    "GET /api/tasks/pending/count", "mint", "◷"),
            dynamicStatCard("progressCompletedResources", "COMPLETED RESOURCES", "Loading…",
                    "GET /api/resource-progress/completed/count", "violet", "◇"));
        for (javafx.scene.Node node : stats.getChildren()) {
            HBox.setHgrow(node, Priority.ALWAYS);
        }
        nodes.add(stats);

        VBox plan = card();
        plan.setSpacing(14);
        plan.getChildren().add(cardHeading("Your study tasks", "GET /api/tasks · status updates use PUT /api/tasks/{taskId}/status"));
        progressTaskList = new VBox(12);
        plan.getChildren().add(progressTaskList);
        nodes.add(plan);

        VBox goals = card();
        goals.setSpacing(14);
        goals.getChildren().add(cardHeading("Resource progress", "GET /api/resource-progress"));
        progressResourceList = new VBox(10);
        goals.getChildren().add(progressResourceList);
        nodes.add(goals);
        return nodes;
    }

    private void renderResourceList() {
        if (pageContent == null || !currentPage.equals("Resources") || resourceList == null) {
            return;
        }
        resourceList.getChildren().clear();
        Label loading = new Label("Loading resources from the backend...");
        loading.getStyleClass().add("body-muted");
        resourceList.getChildren().add(loading);
    }

    private void renderResources(List<LearningResourceDto> resources) {
        if (resourceList == null || !currentPage.equals("Resources")) {
            return;
        }
        String selectedType = resourceType.getValue();
        List<LearningResourceDto> filtered = resources.stream()
                .filter(resource -> selectedType == null || selectedType.equals("All types")
                        || displayResourceType(resource.resourceType()).equalsIgnoreCase(selectedType))
                .toList();
        resourceList.getChildren().clear();
        if (filtered.isEmpty()) {
            Label empty = new Label("The backend returned no matching learning resources.");
            empty.getStyleClass().add("body-muted");
            resourceList.getChildren().add(empty);
            return;
        }
        for (LearningResourceDto resource : filtered) {
            HBox row = new HBox(16);
            row.setAlignment(Pos.CENTER_LEFT);
            Label icon = new Label(resource.verified() ? "✓" : "▤");
            icon.getStyleClass().addAll("resource-icon", resource.verified() ? "mint" : "blue");
            VBox details = new VBox(6,
                new Label(resource.resourceTitle()),
                new Label(resource.description() == null ? "" : resource.description()),
                new Label(resource.resourceType() + "  ·  " + difficultyLabel(resource.difficulty())
                        + "  ·  " + subjectLabel(resource.subjectId())));
            details.getChildren().get(0).getStyleClass().add("body-strong");
            details.getChildren().get(1).getStyleClass().add("body-muted");
            ((Label) details.getChildren().get(1)).setWrapText(true);
            details.getChildren().get(2).getStyleClass().add("resource-meta");
            HBox.setHgrow(details, Priority.ALWAYS);
            VBox info = new VBox(6, chip(resource.verified() ? "VERIFIED" : "RESOURCE", "chip-neutral"),
                    new Label(resource.skillId() == null ? "Skill not assigned" : "Skill #" + resource.skillId()));
            info.setAlignment(Pos.CENTER_RIGHT);
            info.getChildren().get(1).getStyleClass().add("body-muted");
            Button bookmark = textButton(bookmarkedResourceIds.contains(resource.resourceId()) ? "Saved" : "Bookmark");
            bookmark.setOnAction(event -> toggleBookmark(resource.resourceId()));
            Button markComplete = textButton(resourceStatuses.getOrDefault(resource.resourceId(), "").equals("COMPLETED")
                    ? "Completed ✓" : "Mark complete");
            markComplete.setOnAction(event -> updateResourceStatus(resource.resourceId(), "COMPLETED"));
            Button open = primaryButton("Open");
            open.setDisable(resource.resourceUrl() == null || resource.resourceUrl().isBlank());
            open.setOnAction(event -> getHostServices().showDocument(resource.resourceUrl()));
            VBox actions = new VBox(3, bookmark, markComplete, open);
            actions.setAlignment(Pos.CENTER_RIGHT);
            row.getChildren().addAll(icon, details, info, actions);
            row.getStyleClass().add("resource-row");
            resourceList.getChildren().add(row);
        }
    }

    private void loadDashboardData() {
        updateMetric("completedTasks", studyTasksApi.getCompletedCount(), "Dashboard");
        updateMetric("pendingTasks", studyTasksApi.getPendingCount(), "Dashboard");
        updateMetric("completedResources", resourceProgressApi.getCompletedCount(), "Dashboard");
        bookmarksApi.getBookmarks().whenComplete((bookmarks, error) -> Platform.runLater(() -> {
            if (!currentPage.equals("Dashboard")) {
                return;
            }
            if (error != null) {
                updateMetricValue("bookmarks", "—");
                showNotice("Bookmark count unavailable. " + errorMessage(error), true);
                return;
            }
            updateMetricValue("bookmarks", Integer.toString(bookmarks.size()));
        }));
        resourceProgressApi.getProgress().whenComplete((progress, error) -> Platform.runLater(() -> {
            if (!currentPage.equals("Dashboard") || progressRingLabel == null || progressDetailLabel == null) {
                return;
            }
            if (error != null) {
                progressRingLabel.setText("—");
                progressDetailLabel.setText("Progress requires an authenticated student profile.");
                showNotice("Resource progress unavailable. " + errorMessage(error), true);
                return;
            }
            long completed = progress.stream()
                    .filter(item -> "COMPLETED".equalsIgnoreCase(item.completionStatus()))
                    .count();
            if (progress.isEmpty()) {
                progressRingLabel.setText("0%");
                progressDetailLabel.setText("No resource progress has been recorded yet.");
            } else {
                progressRingLabel.setText(Math.round(completed * 100.0 / progress.size()) + "%");
                progressDetailLabel.setText(completed + " of " + progress.size() + " tracked resources completed.");
            }
        }));
        loadTodayTasks();
    }

    private void updateMetric(String key, CompletableFuture<Integer> future, String page) {
        future.whenComplete((value, error) -> Platform.runLater(() -> {
            if (!currentPage.equals(page)) {
                return;
            }
            if (error != null) {
                updateMetricValue(key, "—");
                showNotice("A dashboard metric could not be loaded. " + errorMessage(error), true);
                return;
            }
            updateMetricValue(key, Integer.toString(value));
        }));
    }

    private void updateMetricValue(String key, String value) {
        Label label = dashboardMetricValues.get(key);
        if (label != null) {
            label.setText(value);
        }
    }

    private void loadTodayTasks() {
        studyScheduleApi.getToday().whenComplete((tasks, error) -> Platform.runLater(() -> {
            if (!currentPage.equals("Dashboard") || todayTaskList == null) {
                return;
            }
            if (error != null) {
                todaySummaryLabel.setText("Today's schedule requires a configured student profile.");
                todayTaskList.getChildren().setAll(unavailableCard(errorMessage(error), ""));
                showNotice("Today's schedule could not be loaded. " + errorMessage(error), true);
                return;
            }
            todaySummaryLabel.setText(tasks.size() + (tasks.size() == 1 ? " scheduled task" : " scheduled tasks"));
            populateTasks(todayTaskList, tasks, false);
        }));
    }

    private void loadRoadmapTasks() {
        studyScheduleApi.getUpcoming().whenComplete((tasks, error) -> Platform.runLater(() -> {
            if (!currentPage.equals("My roadmap") || roadmapTaskList == null) {
                return;
            }
            if (error != null) {
                roadmapTaskList.getChildren().setAll(unavailableCard(errorMessage(error), ""));
                showNotice("Upcoming roadmap tasks could not be loaded. " + errorMessage(error), true);
                return;
            }
            populateTasks(roadmapTaskList, tasks, true);
            if (tasks.isEmpty()) {
                showNotice("No upcoming tasks were returned. A real authenticated profile and active roadmap are required.", false);
            }
        }));
    }

    private void loadProgressData() {
        updateMetric("progressCompletedTasks", studyTasksApi.getCompletedCount(), "Study progress");
        updateMetric("progressPendingTasks", studyTasksApi.getPendingCount(), "Study progress");
        updateMetric("progressCompletedResources", resourceProgressApi.getCompletedCount(), "Study progress");
        studyTasksApi.getTasks().whenComplete((tasks, error) -> Platform.runLater(() -> {
            if (!currentPage.equals("Study progress") || progressTaskList == null) {
                return;
            }
            if (error != null) {
                progressTaskList.getChildren().setAll(unavailableCard(errorMessage(error), ""));
                showNotice("Study tasks could not be loaded. " + errorMessage(error), true);
                return;
            }
            populateTasks(progressTaskList, tasks, true);
        }));
        resourceProgressApi.getProgress().whenComplete((progress, error) -> Platform.runLater(() -> {
            if (!currentPage.equals("Study progress") || progressResourceList == null) {
                return;
            }
            if (error != null) {
                progressResourceList.getChildren().setAll(unavailableCard(errorMessage(error), ""));
                showNotice("Resource progress could not be loaded. " + errorMessage(error), true);
                return;
            }
            populateResourceProgress(progressResourceList, progress);
        }));
    }

    private void loadResources() {
        if (!currentPage.equals("Resources") || resourceList == null) {
            return;
        }
        renderResourceList();
        clearNotice();
        String query = resourceSearch == null ? "" : resourceSearch.getText().trim();
        Integer subjectId = resourceSubject == null || resourceSubject.getValue() == null
                ? null
                : resourceSubject.getValue().subjectId();
        String difficulty = switch (resourceDifficulty == null ? "All Difficulties" : resourceDifficulty.getValue()) {
            case "Beginner" -> "BEGINNER";
            case "Intermediate" -> "INTERMEDIATE";
            case "Advanced" -> "ADVANCED";
            default -> null;
        };
        learningResourcesApi.getResources(subjectId, null, difficulty, query)
                .whenComplete((resources, error) -> Platform.runLater(() -> {
                    if (!currentPage.equals("Resources")) {
                        return;
                    }
                    if (error != null) {
                        resourceList.getChildren().setAll(unavailableCard(
                                "Learning resources could not be loaded.", errorMessage(error)));
                        showNotice(errorMessage(error), true);
                        return;
                    }
                    renderResources(resources);
                    clearNotice();
                    loadResourceProgressState(resources);
                }));
    }

    private void loadSubjectOptions() {
        learningResourcesApi.getResources(null, null, null, null)
                .whenComplete((resources, error) -> Platform.runLater(() -> {
                    if (error != null || !currentPage.equals("Resources") || resourceSubject == null) {
                        return;
                    }
                    Integer selectedSubjectId = resourceSubject.getValue() == null
                            ? null
                            : resourceSubject.getValue().subjectId();
                    List<SubjectFilter> options = new ArrayList<>();
                    options.add(new SubjectFilter(null, "All Subjects"));
                    options.addAll(resources.stream()
                            .map(LearningResourceDto::subjectId)
                            .filter(subjectId -> subjectId != null)
                            .distinct()
                            .sorted()
                            .map(subjectId -> new SubjectFilter(subjectId, "Subject #" + subjectId))
                            .toList());
                    resourceSubject.getItems().setAll(options);
                    resourceSubject.setValue(options.stream()
                            .filter(option -> java.util.Objects.equals(option.subjectId(), selectedSubjectId))
                            .findFirst()
                            .orElse(options.get(0)));
                }));
    }

    private void loadResourceProgressState(List<LearningResourceDto> resources) {
        bookmarksApi.getBookmarks().whenComplete((bookmarks, error) -> Platform.runLater(() -> {
            if (!currentPage.equals("Resources")) {
                return;
            }
            if (error != null) {
                showNotice("Resources loaded, but bookmark state needs an authenticated profile. "
                        + errorMessage(error), true);
            } else {
                bookmarkedResourceIds = bookmarks.stream()
                        .filter(StudentResourceProgressDto::bookmarked)
                        .map(StudentResourceProgressDto::resourceId)
                        .collect(java.util.stream.Collectors.toUnmodifiableSet());
            }
            renderResources(resources);
        }));
        resourceProgressApi.getProgress().whenComplete((progress, error) -> Platform.runLater(() -> {
            if (!currentPage.equals("Resources")) {
                return;
            }
            if (error != null) {
                showNotice("Resources loaded, but progress state needs an authenticated profile. "
                        + errorMessage(error), true);
            } else {
                Map<Integer, String> statuses = new HashMap<>();
                progress.forEach(item -> statuses.put(item.resourceId(), item.completionStatus()));
                resourceStatuses = Map.copyOf(statuses);
            }
            renderResources(resources);
        }));
    }

    private void toggleBookmark(int resourceId) {
        CompletableFuture<Void> request = bookmarkedResourceIds.contains(resourceId)
                ? bookmarksApi.removeBookmark(resourceId)
                : bookmarksApi.addBookmark(resourceId);
        request.whenComplete((ignored, error) -> Platform.runLater(() -> {
            if (!currentPage.equals("Resources")) {
                return;
            }
            if (error != null) {
                showNotice("Bookmark update failed. " + errorMessage(error), true);
                return;
            }
            showNotice("Bookmark updated.", false);
            bookmarksApi.getBookmarks().whenComplete((bookmarks, refreshError) -> Platform.runLater(() -> {
                if (!currentPage.equals("Resources")) {
                    return;
                }
                if (refreshError != null) {
                    showNotice("Bookmark was updated, but the refreshed list could not be loaded. "
                            + errorMessage(refreshError), true);
                    return;
                }
                bookmarkedResourceIds = bookmarks.stream()
                        .filter(StudentResourceProgressDto::bookmarked)
                        .map(StudentResourceProgressDto::resourceId)
                        .collect(java.util.stream.Collectors.toUnmodifiableSet());
                loadResources();
            }));
        }));
    }

    private void updateResourceStatus(int resourceId, String status) {
        resourceProgressApi.setCompletionStatus(resourceId, status)
                .whenComplete((ignored, error) -> Platform.runLater(() -> {
                    if (!currentPage.equals("Resources")) {
                        return;
                    }
                    if (error != null) {
                        showNotice("Resource status update failed. " + errorMessage(error), true);
                        return;
                    }
                    showNotice("Resource status saved.", false);
                    loadResources();
                }));
    }

    private void generateSchedule() {
        studyScheduleApi.generate().whenComplete((created, error) -> Platform.runLater(() -> {
            if (!currentPage.equals("My roadmap")) {
                return;
            }
            if (error != null) {
                showNotice("Schedule generation failed. " + errorMessage(error), true);
                return;
            }
            showNotice("Backend created " + created + " study task(s).", false);
            loadRoadmapTasks();
        }));
    }

    private void updateTaskStatus(StudyTaskDto task) {
        studyTasksApi.updateStatus(task.taskId(), "COMPLETED")
                .whenComplete((ignored, error) -> Platform.runLater(() -> {
                    if (error != null) {
                        showNotice("Task status update failed. " + errorMessage(error), true);
                        return;
                    }
                    showNotice("Task marked completed in the backend.", false);
                    if (currentPage.equals("Study progress")) {
                        loadProgressData();
                    } else if (currentPage.equals("My roadmap")) {
                        loadRoadmapTasks();
                    } else if (currentPage.equals("Dashboard")) {
                        loadDashboardData();
                    }
                }));
    }

    private void populateTasks(VBox container, List<StudyTaskDto> tasks, boolean allowUpdates) {
        container.getChildren().clear();
        if (tasks.isEmpty()) {
            Label empty = new Label("No tasks are currently available from the backend.");
            empty.getStyleClass().add("body-muted");
            container.getChildren().add(empty);
            return;
        }
        int index = 0;
        for (StudyTaskDto task : tasks) {
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            String dateTime = (task.scheduledDate() == null ? "" : task.scheduledDate() + "  ")
                    + (task.startTime() == null ? "Time TBD" : task.startTime().substring(0, Math.min(5, task.startTime().length())));
            Label time = new Label(dateTime);
            time.getStyleClass().add("task-time");
            VBox details = new VBox(4,
                    new Label(task.taskTitle()),
                    new Label(task.description() == null ? "" : task.description()));
            details.getChildren().get(0).getStyleClass().add("body-strong");
            details.getChildren().get(1).getStyleClass().add("body-muted");
            HBox.setHgrow(details, Priority.ALWAYS);
            Label status = chip(task.status() == null ? "UNKNOWN" : task.status(), "chip-neutral");
            row.getChildren().addAll(taskMarker(index++), time, details, status);
            if (allowUpdates && task.status() != null && !task.status().equalsIgnoreCase("COMPLETED")) {
                Button complete = textButton("Mark complete");
                complete.setOnAction(event -> updateTaskStatus(task));
                row.getChildren().add(complete);
            }
            row.getStyleClass().add("subject-row");
            container.getChildren().add(row);
        }
    }

    private void populateResourceProgress(VBox container, List<StudentResourceProgressDto> progress) {
        container.getChildren().clear();
        if (progress.isEmpty()) {
            Label empty = new Label("No resource progress has been recorded.");
            empty.getStyleClass().add("body-muted");
            container.getChildren().add(empty);
            return;
        }
        for (StudentResourceProgressDto item : progress) {
            HBox row = new HBox(12,
                    new Label("Resource #" + item.resourceId()),
                    chip(item.completionStatus() == null ? "UNKNOWN" : item.completionStatus(), "chip-neutral"),
                    chip(item.bookmarked() ? "BOOKMARKED" : "NOT BOOKMARKED", item.bookmarked() ? "chip-mint" : "chip-neutral"));
            row.setAlignment(Pos.CENTER_LEFT);
            container.getChildren().add(row);
        }
    }

    private VBox dynamicStatCard(
            String key, String title, String value, String note, String colorClass, String icon) {
        VBox card = statCard(title, value, note, colorClass, icon);
        Label valueLabel = (Label) card.getChildren().get(1);
        dashboardMetricValues.put(key, valueLabel);
        return card;
    }

    private VBox unavailableCard(String title, String detail) {
        VBox unavailable = card();
        Label heading = new Label(title);
        heading.getStyleClass().add("body-strong");
        Label message = new Label(detail);
        message.getStyleClass().add("body-muted");
        message.setWrapText(true);
        unavailable.getChildren().addAll(heading, message);
        return unavailable;
    }

    private String displayResourceType(String value) {
        if (value == null) {
            return "Other";
        }
        return switch (value.trim().toUpperCase(Locale.ROOT)) {
            case "COURSE" -> "Course";
            case "VIDEO" -> "Video";
            case "BOOK", "DOC", "DOCUMENTATION" -> "Documentation";
            case "PRACTICE", "EXERCISE" -> "Practice";
            default -> "Other";
        };
    }

    private String difficultyLabel(String difficulty) {
        return difficulty == null || difficulty.isBlank() ? "Difficulty not set" : difficulty;
    }

    private String subjectLabel(Integer subjectId) {
        return subjectId == null ? "No subject" : "Subject #" + subjectId;
    }

    private VBox statCard(String title, String value, String note, String colorClass, String icon) {
        VBox card = card();
        HBox top = new HBox(8, new Label(title), skillGlyph(icon, colorClass));
        top.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(top.getChildren().get(0), Priority.ALWAYS);
        top.getChildren().get(0).getStyleClass().add("stat-label");
        Label number = new Label(value);
        number.getStyleClass().add("stat-value");
        Label helper = new Label(note);
        helper.getStyleClass().add("stat-note");
        card.getChildren().addAll(top, number, helper);
        card.setSpacing(12);
        return card;
    }

    private VBox goalRow(String title, double value, String detail) {
        VBox row = new VBox(8);
        HBox labels = new HBox(new Label(title), new Region(), new Label(detail));
        labels.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(labels.getChildren().get(1), Priority.ALWAYS);
        labels.getChildren().get(0).getStyleClass().add("body-strong");
        labels.getChildren().get(2).getStyleClass().add("body-muted");
        row.getChildren().addAll(labels, progressBar(value, "mint"));
        return row;
    }

    private HBox sectionHeading(String title, String subtitle) {
        Label heading = new Label(title);
        heading.getStyleClass().add("section-title");
        Label helper = new Label(subtitle);
        helper.getStyleClass().add("body-muted");
        VBox text = new VBox(4, heading, helper);
        HBox row = new HBox(text);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private VBox cardHeading(String title, String subtitle) {
        Label heading = new Label(title);
        heading.getStyleClass().add("card-title");
        Label helper = new Label(subtitle);
        helper.getStyleClass().add("body-muted");
        return new VBox(4, heading, helper);
    }

    private VBox pageIntro(String title, String subtitle) {
        Label heading = new Label(title);
        heading.getStyleClass().add("welcome-title");
        Label helper = new Label(subtitle);
        helper.getStyleClass().add("welcome-subtitle");
        return new VBox(5, heading, helper);
    }

    private VBox card() {
        VBox card = new VBox(12);
        card.getStyleClass().add("surface-card");
        return card;
    }

    private ProgressBar progressBar(double value, String colorClass) {
        ProgressBar bar = new ProgressBar(value / 100.0);
        bar.getStyleClass().addAll("progress-bar", "progress-" + colorClass);
        bar.setMaxWidth(Double.MAX_VALUE);
        return bar;
    }

    private Label chip(String text, String colorClass) {
        Label chip = new Label(text);
        chip.getStyleClass().addAll("chip", colorClass);
        return chip;
    }

    private Label skillGlyph(String text, String colorClass) {
        Label glyph = new Label(text);
        glyph.getStyleClass().addAll("skill-glyph", colorClass);
        return glyph;
    }

    private Label taskMarker(int index) {
        Label marker = new Label("•");
        marker.getStyleClass().addAll("task-marker", "marker-" + (index % 3));
        return marker;
    }

    private Button primaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("primary-button");
        return button;
    }

    private Button textButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("text-button");
        return button;
    }

    private void setEqualColumnWidths(GridPane grid, int count) {
        for (int i = 0; i < count; i++) {
            ColumnConstraints constraints = new ColumnConstraints();
            constraints.setPercentWidth(100.0 / count);
            constraints.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(constraints);
        }
    }

    private List<SubjectData> subjectsForBranch() {
        String branch = branchSelector == null ? BRANCHES[0] : branchSelector.getValue();
        if (branch == null || branch.equals(BRANCHES[0])) {
            return List.of(
                new SubjectData("CS", "Data Structures & Algorithms", "Core subject  ·  4 credits", 76, "IN PROGRESS", "blue",
                    List.of(new Milestone("Arrays, lists & complexity", "FOUNDATIONS", true),
                        new Milestone("Trees and graph traversal", "ALGORITHMS", true),
                        new Milestone("Dynamic programming practice", "PROBLEM SOLVING", false))),
                new SubjectData("DB", "Database Systems", "Core subject  ·  3 credits", 54, "IN PROGRESS", "mint",
                    List.of(new Milestone("Relational model and SQL", "SQL", true),
                        new Milestone("Normalization and indexing", "DATABASES", false),
                        new Milestone("Transactions and concurrency", "SYSTEMS", false))),
                new SubjectData("CN", "Computer Networks", "Core subject  ·  3 credits", 42, "UP NEXT", "violet",
                    List.of(new Milestone("Network layers and protocols", "NETWORKING", true),
                        new Milestone("Routing and addressing", "NETWORKING", false),
                        new Milestone("Transport and application layer", "PROTOCOLS", false))),
                new SubjectData("OS", "Operating Systems", "Core subject  ·  4 credits", 31, "UP NEXT", "amber",
                    List.of(new Milestone("Processes and threads", "SYSTEMS", true),
                        new Milestone("Memory management", "SYSTEMS", false),
                        new Milestone("File systems and scheduling", "SYSTEMS", false)))
            );
        }
        if (branch.equals(BRANCHES[1])) {
            return List.of(
                new SubjectData("DSP", "Digital Signal Processing", "Core subject  ·  4 credits", 71, "IN PROGRESS", "blue",
                    List.of(new Milestone("Discrete-time signals", "SIGNALS", true), new Milestone("Digital filters", "DSP", true), new Milestone("Spectral analysis", "DSP", false))),
                new SubjectData("EM", "Embedded Systems", "Core subject  ·  3 credits", 58, "IN PROGRESS", "mint",
                    List.of(new Milestone("Microcontroller architecture", "EMBEDDED", true), new Milestone("Peripheral interfaces", "HARDWARE", false), new Milestone("Real-time systems", "EMBEDDED", false))),
                new SubjectData("CM", "Communication Systems", "Core subject  ·  3 credits", 43, "UP NEXT", "violet",
                    List.of(new Milestone("Analog modulation", "COMMUNICATIONS", true), new Milestone("Digital modulation", "SIGNALS", false), new Milestone("Error control coding", "COMMUNICATIONS", false))),
                new SubjectData("VLSI", "VLSI Design", "Core subject  ·  4 credits", 32, "UP NEXT", "amber",
                    List.of(new Milestone("CMOS fundamentals", "VLSI", true), new Milestone("Combinational design", "DIGITAL", false), new Milestone("Physical design flow", "VLSI", false)))
            );
        }
        if (branch.equals(BRANCHES[2])) {
            return List.of(
                new SubjectData("TD", "Thermodynamics", "Core subject  ·  4 credits", 72, "IN PROGRESS", "blue",
                    List.of(new Milestone("First-law applications", "ENERGY", true), new Milestone("Second-law analysis", "THERMAL", true), new Milestone("Power cycles", "THERMAL", false))),
                new SubjectData("FM", "Fluid Mechanics", "Core subject  ·  3 credits", 56, "IN PROGRESS", "mint",
                    List.of(new Milestone("Fluid statics", "FLUIDS", true), new Milestone("Control-volume analysis", "FLUIDS", false), new Milestone("Pipe flow and losses", "FLUIDS", false))),
                new SubjectData("MD", "Machine Design", "Core subject  ·  3 credits", 44, "UP NEXT", "violet",
                    List.of(new Milestone("Failure theories", "DESIGN", true), new Milestone("Shaft and gear design", "DESIGN", false), new Milestone("Design project", "CAD", false))),
                new SubjectData("MFG", "Manufacturing Processes", "Core subject  ·  4 credits", 33, "UP NEXT", "amber",
                    List.of(new Milestone("Casting and forming", "MANUFACTURING", true), new Milestone("Machining processes", "MANUFACTURING", false), new Milestone("Quality systems", "QUALITY", false)))
            );
        }
        return List.of(
            new SubjectData("SA", "Structural Analysis", "Core subject  ·  4 credits", 73, "IN PROGRESS", "blue",
                List.of(new Milestone("Indeterminate structures", "STRUCTURES", true), new Milestone("Influence lines", "ANALYSIS", true), new Milestone("Matrix methods", "STRUCTURES", false))),
            new SubjectData("GT", "Geotechnical Engineering", "Core subject  ·  3 credits", 55, "IN PROGRESS", "mint",
                List.of(new Milestone("Soil classification", "GEOTECH", true), new Milestone("Shear strength", "SOILS", false), new Milestone("Foundation design", "GEOTECH", false))),
            new SubjectData("TE", "Transportation Engineering", "Core subject  ·  3 credits", 43, "UP NEXT", "violet",
                List.of(new Milestone("Highway geometric design", "TRANSPORT", true), new Milestone("Pavement materials", "MATERIALS", false), new Milestone("Traffic engineering", "TRANSPORT", false))),
            new SubjectData("ENV", "Environmental Engineering", "Core subject  ·  4 credits", 34, "UP NEXT", "amber",
                List.of(new Milestone("Water quality", "ENVIRONMENT", true), new Milestone("Treatment processes", "WATER", false), new Milestone("Waste management", "ENVIRONMENT", false)))
        );
    }

    private List<SkillData> skillsForBranch() {
        String branch = branchSelector == null ? BRANCHES[0] : branchSelector.getValue();
        if (branch == null || branch.equals(BRANCHES[0])) {
            return List.of(
                new SkillData("Problem solving", "Break down complex challenges into clear steps.", "Core", 82, "blue", "◇"),
                new SkillData("Java programming", "Build object-oriented applications with confidence.", "In progress", 74, "mint", "{ }"),
                new SkillData("SQL & data modeling", "Design relational data and query it effectively.", "In progress", 61, "violet", "▤"),
                new SkillData("Algorithms", "Choose efficient approaches and analyze complexity.", "Developing", 48, "amber", "↗"),
                new SkillData("Version control", "Collaborate on projects with Git workflows.", "Core", 88, "blue", "⑂"),
                new SkillData("Technical communication", "Explain engineering decisions with clarity.", "Growing", 57, "mint", "✦")
            );
        }
        String[] names = branch.equals(BRANCHES[1])
            ? new String[] {"Signal analysis", "Embedded C", "Circuit design", "PCB prototyping", "Digital systems", "Technical communication"}
            : branch.equals(BRANCHES[2])
                ? new String[] {"CAD modeling", "Thermal analysis", "Manufacturing", "Materials selection", "Design thinking", "Technical communication"}
                : new String[] {"Structural analysis", "CAD drafting", "Surveying", "Geotechnical methods", "Sustainable design", "Technical communication"};
        String[] icons = {"◇", "{ }", "▤", "↗", "⑂", "✦"};
        String[] colors = {"blue", "mint", "violet", "amber", "blue", "mint"};
        List<SkillData> skills = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            skills.add(new SkillData(names[i], "Develop practical capability through guided coursework and project work.",
                i < 2 ? "Core" : "In progress", 82 - i * 7, colors[i], icons[i]));
        }
        return skills;
    }

    private List<ResourceData> resources() {
        return List.of(
            new ResourceData("Algorithms, Part I", "Structured video course covering core algorithms and data structures.",
                "Data Structures", "Problem solving", "Course", "8h 30m", "▶", "blue",
                "https://www.coursera.org/learn/algorithms-part1"),
            new ResourceData("Java Documentation", "Official guides and API documentation for the Java platform.",
                "Programming", "Java programming", "Documentation", "Self-paced", "▤", "mint",
                "https://dev.java/learn/"),
            new ResourceData("SQLBolt: Learn SQL", "Interactive lessons and exercises for practical SQL fundamentals.",
                "Database Systems", "SQL & data modeling", "Practice", "2h 15m", "⌘", "violet",
                "https://sqlbolt.com/"),
            new ResourceData("Computer Networks", "A visual introduction to how the internet and network protocols work.",
                "Computer Networks", "Networking", "Video", "24 min", "▶", "amber",
                "https://www.khanacademy.org/computing/computer-science/internet-intro"),
            new ResourceData("Operating Systems: Three Easy Pieces", "A free online book about virtualization, concurrency, and persistence.",
                "Operating Systems", "Systems thinking", "Documentation", "Self-paced", "▤", "blue",
                "https://pages.cs.wisc.edu/~remzi/OSTEP/"),
            new ResourceData("Data Structures Practice", "Practice coding interview patterns with guided explanations.",
                "Data Structures", "Algorithms", "Practice", "1h 45m", "⌘", "mint",
                "https://leetcode.com/explore/learn/")
        );
    }

    private record SubjectData(String code, String name, String subtitle, int progress,
                               String status, String colorClass, List<Milestone> milestones) {}

    private record Milestone(String name, String skill, boolean complete) {}

    private record SkillData(String name, String description, String level, int progress,
                             String colorClass, String icon) {}

    private record SubjectFilter(Integer subjectId, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record ResourceData(String title, String description, String subject, String skill,
                                String type, String duration, String icon, String colorClass, String url) {}

    private static final class StudyTask {
        private final String title;
        private final String subject;
        private final String time;
        private final String duration;
        private boolean complete;

        private StudyTask(String title, String subject, String time, String duration, boolean complete) {
            this.title = title;
            this.subject = subject;
            this.time = time;
            this.duration = duration;
            this.complete = complete;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
