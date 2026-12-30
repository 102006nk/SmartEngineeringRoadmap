package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.AiApiService;
import com.smartengineering.desktop.service.DashboardApiService;
import com.smartengineering.desktop.service.StudentProfileApiService;
import com.smartengineering.desktop.service.StudentProfileApiService.ProfileRequest;
import com.smartengineering.desktop.service.StudentProfileApiService.ReferenceOption;
import com.smartengineering.desktop.service.StudentProfileApiService.StudentProfile;
import com.smartengineering.desktop.service.StudentProfileApiService.SubjectOption;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class StudentProfileView {

    private final StudentProfileApiService apiService;
    private final DashboardApiService dashboardApi;
    private final AiApiService aiApi;
    private List<SubjectOption> loadedSubjects = List.of();
    private final AuthSession session;
    private final Runnable onProfileSaved;
    private final Runnable onSettings;
    private final Runnable onLogout;
    private final StackPane root = new StackPane();
    private GridPane profileOverviewGrid;
    private VBox profileIdentityCard;
    private VBox profilePersonalCard;
    private final ComboBox<ReferenceOption> branches = new ComboBox<>();
    private final ComboBox<ReferenceOption> semesters = new ComboBox<>();
    private final TextArea interests = new TextArea();
    private final TextArea existingSkills = new TextArea();
    private final TextField careerGoal = new TextField();
    private final TextField dailyStudyHours = new TextField();
    private final VBox subjectList = new VBox(8);
    private final VBox editorSection = new VBox(14);
    private final Label profileBranch = new Label("Not set");
    private final Label profileSemester = new Label("Not set");
    private final Label profileHeaderBranch = new Label("Branch not set");
    private final Label personalBranchValue = new Label("Not set");
    private final Label personalSemesterValue = new Label("Not set");
    private final Label tasksDoneValue = new Label("—");
    private final Label overallProgressValue = new Label("—");
    private final Label coursesValue = new Label("—");
    private final Label studyTasksValue = new Label("—");
    private final Label learningProgressValue = new Label("—");
    private final Label learningStatus = new Label("");
    private final Label profileFeedback = new Label("Loading profile...");
    private final Button editButton = new Button("✎  Edit");
    private final Button overviewRetryButton = new Button("Retry");
    private final Label status = new Label("Loading profile and reference data...");
    private final Button saveButton = new Button("Save profile");
    private final Button retryButton = new Button("Retry");
    private final ProgressIndicator loading = new ProgressIndicator();
    private boolean loadingData;
    private boolean saving;
    private long subjectRequestVersion;
    private boolean editorVisible;
    private boolean hasSavedProfile;

    public StudentProfileView(
            AuthSession session,
            Runnable onProfileSaved,
            Runnable onSettings,
            Runnable onLogout) {
        this.session = Objects.requireNonNull(session, "session");
        apiService = new StudentProfileApiService(
                this.session
        );
        dashboardApi = new DashboardApiService(this.session);
        aiApi = new AiApiService(this.session);
        this.onProfileSaved = Objects.requireNonNull(
                onProfileSaved,
                "onProfileSaved"
        );
        this.onSettings = Objects.requireNonNull(onSettings, "onSettings");
        this.onLogout = Objects.requireNonNull(onLogout, "onLogout");
        root.getStyleClass().addAll("screen-root", "profile-page");
        buildView();
        loadData();
        loadLearningStats();
    }

    public Parent getView() {
        return root;
    }

    private void buildView() {
        VBox pageContent = new VBox(18);
        pageContent.setPadding(new Insets(22, 26, 28, 26));
        pageContent.getStyleClass().add("profile-content");
        pageContent.getChildren().addAll(createPageHeader(), createFeedbackRow());

        VBox identityCard = createIdentityCard();
        VBox personalCard = createPersonalInformationCard();
        GridPane profileOverview = new GridPane();
        profileOverview.setHgap(16);
        profileOverview.setVgap(16);
        profileOverview.getStyleClass().add("profile-overview");
        profileOverview.add(identityCard, 0, 0);
        profileOverview.add(personalCard, 1, 0);
        profileOverviewGrid = profileOverview;
        profileIdentityCard = identityCard;
        profilePersonalCard = personalCard;
        ColumnConstraints left = new ColumnConstraints();
        left.setPercentWidth(38);
        left.setHgrow(Priority.ALWAYS);
        ColumnConstraints right = new ColumnConstraints();
        right.setPercentWidth(62);
        right.setHgrow(Priority.ALWAYS);
        profileOverview.getColumnConstraints().addAll(left, right);

        pageContent.getChildren().addAll(profileOverview, createLearningStats());
        editorSection.setPadding(new Insets(20));
        editorSection.getStyleClass().addAll("surface-card", "profile-editor");
        editorSection.getChildren().add(createEditorForm());
        editorSection.setVisible(false);
        editorSection.setManaged(false);
        pageContent.getChildren().add(editorSection);

        ScrollPane scrollPane = new ScrollPane(pageContent);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("profile-scroll");
        Region waveTop = new Region();
        waveTop.getStyleClass().add("profile-wave-top");
        Region waveBottom = new Region();
        waveBottom.getStyleClass().add("profile-wave-bottom");
        StackPane.setAlignment(waveTop, Pos.TOP_RIGHT);
        StackPane.setAlignment(waveBottom, Pos.BOTTOM_LEFT);
        root.getChildren().addAll(waveTop, waveBottom, scrollPane);
        root.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.widthProperty().addListener(
                        (widthObserver, oldWidth, newWidth) ->
                                applyResponsive(newWidth.doubleValue())
                );
                applyResponsive(newScene.getWidth());
            }
        });
    }

    private HBox createPageHeader() {
        Label heading = new Label("My Profile");
        heading.getStyleClass().add("profile-page-title");
        Label description = new Label("Manage your profile and academic details");
        description.getStyleClass().add("profile-page-subtitle");
        Label headingIcon = new Label("♟");
        headingIcon.getStyleClass().add("profile-heading-icon");
        VBox titleBlock = new VBox(4, heading, description);
        HBox.setHgrow(titleBlock, Priority.ALWAYS);
        HBox titleRow = new HBox(12, headingIcon, titleBlock);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(titleRow, Priority.ALWAYS);

        StackPane avatar = createAvatar(36);
        Label name = new Label(displayOr(session.name(), "Student"));
        name.getStyleClass().add("profile-header-name");
        profileHeaderBranch.getStyleClass().add("profile-header-detail");
        VBox identity = new VBox(2, name, profileHeaderBranch);
        HBox userBadge = new HBox(9, avatar, identity);
        userBadge.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        userBadge.getStyleClass().add("profile-header-identity");
        ContextMenu profileMenu = new ContextMenu();
        MenuItem profileItem = new MenuItem("My Profile");
        MenuItem settingsItem = new MenuItem("Settings");
        settingsItem.setOnAction(event -> onSettings.run());
        MenuItem logoutItem = new MenuItem("Logout");
        logoutItem.setOnAction(event -> onLogout.run());
        profileMenu.getItems().addAll(profileItem, settingsItem, logoutItem);
        userBadge.setOnMouseClicked(event -> profileMenu.show(
                userBadge,
                event.getScreenX(),
                event.getScreenY()
        ));

        Button aiStudyToolsButton = new Button("AI Study Tools");
        aiStudyToolsButton.getStyleClass().add("secondary-button");
        aiStudyToolsButton.setOnAction(event ->
                AiFeatureDialogs.showSubjectStudyToolsDialog(root, aiApi, loadedSubjects));
        Button notification = new Button("🔔");
        notification.getStyleClass().add("profile-notification");
        Label badge = new Label("2");
        badge.getStyleClass().add("profile-notification-badge");
        StackPane notificationStack = new StackPane(notification, badge);
        StackPane.setAlignment(badge, Pos.TOP_RIGHT);
        ContextMenu notificationMenu = new ContextMenu();
        MenuItem profileNotice = new MenuItem("Profile and academic details");
        MenuItem studyNotice = new MenuItem("Study activity summary");
        notificationMenu.getItems().addAll(profileNotice, studyNotice);
        notification.setOnAction(event -> notificationMenu.show(
                notification,
                javafx.geometry.Side.BOTTOM,
                0,
                0
        ));
        HBox header = new HBox(16, titleRow, aiStudyToolsButton,
                notificationStack, userBadge);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        header.getStyleClass().add("profile-page-header");
        return header;
    }

    private HBox createFeedbackRow() {
        profileFeedback.getStyleClass().add("profile-feedback");
        overviewRetryButton.getStyleClass().add("secondary-button");
        overviewRetryButton.setVisible(false);
        overviewRetryButton.setManaged(false);
        overviewRetryButton.setOnAction(event -> loadData());
        HBox row = new HBox(10, profileFeedback, overviewRetryButton);
        row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(profileFeedback, Priority.ALWAYS);
        return row;
    }

    private VBox createIdentityCard() {
        VBox card = new VBox(8);
        card.setAlignment(javafx.geometry.Pos.CENTER);
        card.setPadding(new Insets(20));
        card.setMinWidth(220);
        card.getStyleClass().addAll("surface-card", "profile-identity-card");

        StackPane avatar = createAvatar(92);
        Label name = new Label(displayOr(session.name(), "Student"));
        name.getStyleClass().add("profile-student-name");
        Label branch = new Label("Branch: ");
        branch.getStyleClass().add("profile-identity-detail");
        HBox branchRow = new HBox(4, branch, profileBranch);
        branchRow.setAlignment(javafx.geometry.Pos.CENTER);
        profileBranch.getStyleClass().add("profile-identity-detail");
        Label semester = new Label("Semester: ");
        semester.getStyleClass().add("profile-identity-detail");
        profileSemester.getStyleClass().add("profile-identity-detail");
        HBox semesterRow = new HBox(4, semester, profileSemester);
        semesterRow.setAlignment(javafx.geometry.Pos.CENTER);

        HBox quickStats = new HBox(10,
                createCompactStat("✓", "Tasks Done", tasksDoneValue, "mint"),
                createCompactStat("▥", "Overall Progress", overallProgressValue, "blue")
        );
        quickStats.getStyleClass().add("profile-quick-stats");
        card.getChildren().addAll(avatar, name, branchRow, semesterRow, quickStats);
        return card;
    }

    private VBox createPersonalInformationCard() {
        VBox card = new VBox(14);
        card.setPadding(new Insets(20));
        card.getStyleClass().addAll("surface-card", "profile-information-card");

        Label title = new Label("Personal Information");
        title.getStyleClass().add("card-title");
        editButton.getStyleClass().add("profile-edit-button");
        editButton.setOnAction(event -> toggleEditor());
        HBox heading = new HBox(10, title, editButton);
        heading.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(title, Priority.ALWAYS);

        VBox information = new VBox(0);
        information.getChildren().addAll(
                createInformationRow("✉", "Email", displayOr(session.email(), "Unavailable")),
                createInformationRow("⌖", "Branch", personalBranchValue),
                createInformationRow("▦", "Semester", personalSemesterValue)
        );
        Label educationArt = new Label("🎓");
        educationArt.getStyleClass().add("profile-education-art");
        Label booksArt = new Label("▰  ▰");
        booksArt.getStyleClass().add("profile-books-art");
        VBox art = new VBox(4, educationArt, booksArt);
        art.setAlignment(Pos.CENTER);
        art.getStyleClass().add("profile-education-illustration");
        HBox content = new HBox(18, information, art);
        content.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(information, Priority.ALWAYS);
        card.getChildren().addAll(heading, content);
        return card;
    }

    private HBox createInformationRow(String icon, String label, String value) {
        return createInformationRow(icon, label, new Label(value));
    }

    private HBox createInformationRow(String icon, String label, Label content) {
        Label iconLabel = new Label(icon);
        iconLabel.getStyleClass().add("profile-info-icon");
        Label name = new Label(label);
        name.getStyleClass().add("profile-info-label");
        content.setWrapText(true);
        content.getStyleClass().add("profile-info-value");
        HBox row = new HBox(10, iconLabel, name, content);
        row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        row.getStyleClass().add("profile-info-row");
        HBox.setHgrow(content, Priority.ALWAYS);
        return row;
    }

    private VBox createLearningStats() {
        VBox section = new VBox(12);
        section.getStyleClass().add("profile-learning-section");
        Label title = new Label("Learning Stats");
        title.getStyleClass().add("profile-learning-title");
        HBox cards = new HBox(12,
                createLearningStatCard("▣", "Courses", coursesValue, "blue"),
                createLearningStatCard("✓", "Study Tasks", studyTasksValue, "mint"),
                createLearningStatCard("▥", "Progress", learningProgressValue, "violet")
        );
        cards.getStyleClass().add("profile-learning-stats");
        section.getChildren().addAll(title, cards, learningStatus);
        learningStatus.getStyleClass().add("profile-stat-note");
        return section;
    }

    private HBox createLearningStatCard(
            String iconText,
            String title,
            Label value,
            String accent) {
        HBox card = new HBox(12);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(16));
        card.getStyleClass().addAll(
                "profile-learning-stat-card",
                "profile-stat-" + accent
        );
        Label icon = new Label(iconText);
        icon.getStyleClass().add("profile-learning-stat-icon");
        value.getStyleClass().add("profile-learning-stat-value");
        Label label = new Label(title);
        label.getStyleClass().add("profile-learning-stat-label");
        VBox text = new VBox(3, label, value);
        card.getChildren().addAll(icon, text);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private VBox createCompactStat(
            String iconText,
            String title,
            Label value,
            String accent) {
        VBox card = new VBox(5);
        card.setAlignment(javafx.geometry.Pos.CENTER);
        card.setPadding(new Insets(12, 8, 12, 8));
        card.getStyleClass().addAll("profile-stat-card", "profile-stat-" + accent);
        Label icon = new Label(iconText);
        icon.getStyleClass().add("profile-stat-icon");
        value.getStyleClass().add("profile-stat-value");
        Label label = new Label(title);
        label.setWrapText(true);
        label.getStyleClass().add("profile-stat-label");
        card.getChildren().addAll(icon, value, label);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private StackPane createAvatar(double size) {
        Label avatar = new Label("♟");
        avatar.getStyleClass().add("profile-avatar-symbol");
        StackPane frame = new StackPane(avatar);
        frame.setMinSize(size, size);
        frame.setPrefSize(size, size);
        frame.setMaxSize(size, size);
        frame.getStyleClass().add("profile-avatar");
        return frame;
    }

    private void toggleEditor() {
        editorVisible = !editorVisible;
        editorSection.setVisible(editorVisible);
        editorSection.setManaged(editorVisible);
        editButton.setText(editorVisible ? "✕  Close" : "✎  Edit");
    }

    private VBox createEditorForm() {
        Label editorTitle = new Label("Edit Academic Profile");
        editorTitle.getStyleClass().add("card-title");
        GridPane form = new GridPane();
        form.setHgap(14);
        form.setVgap(12);
        branches.setMaxWidth(Double.MAX_VALUE);
        semesters.setMaxWidth(Double.MAX_VALUE);
        interests.setPromptText("Topics or areas you are interested in");
        existingSkills.setPromptText("Skills you already know");
        interests.setPrefRowCount(2);
        existingSkills.setPrefRowCount(2);
        careerGoal.setPromptText("Career goal");
        dailyStudyHours.setPromptText("e.g. 2.00");
        form.addRow(0, new Label("Branch"), branches);
        form.addRow(1, new Label("Semester"), semesters);
        form.addRow(2, new Label("Interests"), interests);
        form.addRow(3, new Label("Existing skills"), existingSkills);
        form.addRow(4, new Label("Career goal"), careerGoal);
        form.addRow(5, new Label("Daily study hours"), dailyStudyHours);
        GridPane.setHgrow(branches, Priority.ALWAYS);
        GridPane.setHgrow(semesters, Priority.ALWAYS);
        GridPane.setHgrow(interests, Priority.ALWAYS);
        GridPane.setHgrow(existingSkills, Priority.ALWAYS);
        GridPane.setHgrow(careerGoal, Priority.ALWAYS);
        GridPane.setHgrow(dailyStudyHours, Priority.ALWAYS);

        Label subjectsHeading = new Label("Subjects for this selection");
        subjectsHeading.getStyleClass().add("section-title");
        subjectList.getStyleClass().add("subject-list");
        status.getStyleClass().add("body-muted");
        saveButton.getStyleClass().add("primary-button");
        saveButton.setText("Save profile");
        retryButton.getStyleClass().add("secondary-button");
        HBox actions = new HBox(10, saveButton, retryButton, loading, status);
        actions.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(status, Priority.ALWAYS);
        VBox editor = new VBox(12,
                editorTitle,
                form,
                subjectsHeading,
                subjectList,
                actions
        );
        branches.setOnAction(event -> loadSubjects());
        semesters.setOnAction(event -> loadSubjects());
        saveButton.setOnAction(event -> saveProfile());
        retryButton.setOnAction(event -> loadData());
        retryButton.setVisible(false);
        retryButton.setManaged(false);
        loading.setMaxSize(24, 24);
        loading.setVisible(false);
        loading.setManaged(false);
        return editor;
    }

    private void loadData() {
        if (loadingData) {
            return;
        }
        loadingData = true;
        setBusy(true);
        profileFeedback.setText("Loading profile and academic details...");
        profileFeedback.setVisible(true);
        overviewRetryButton.setVisible(false);
        overviewRetryButton.setManaged(false);
        retryButton.setVisible(false);
        retryButton.setManaged(false);
        setStatus("Loading profile and reference data...", false);

        CompletableFuture<List<ReferenceOption>> branchRequest =
                apiService.getBranches();
        CompletableFuture<List<ReferenceOption>> semesterRequest =
                apiService.getSemesters();
        CompletableFuture<StudentProfile> profileRequest =
                apiService.getProfile();

        CompletableFuture.allOf(
                branchRequest,
                semesterRequest,
                profileRequest
        ).whenComplete((ignored, error) -> Platform.runLater(() -> {
            loadingData = false;
            setBusy(false);
            if (error != null) {
                showError("Could not load profile data. " + message(error));
                profileFeedback.setText("Could not load profile data. " + message(error));
                overviewRetryButton.setVisible(true);
                overviewRetryButton.setManaged(true);
                return;
            }

            List<ReferenceOption> branchOptions = branchRequest.join();
            List<ReferenceOption> semesterOptions = semesterRequest.join();
            StudentProfile profile = profileRequest.join();
            hasSavedProfile = profile != null;
            branches.getItems().setAll(branchOptions);
            semesters.getItems().setAll(semesterOptions);
            if (profile != null) {
                selectOption(branches, profile.branchId());
                selectOption(semesters, profile.semesterId());
                interests.setText(textOrEmpty(profile.interests()));
                existingSkills.setText(textOrEmpty(profile.existingSkills()));
                careerGoal.setText(textOrEmpty(profile.careerGoal()));
                dailyStudyHours.setText(
                        profile.dailyStudyHours() == null
                                ? ""
                                : profile.dailyStudyHours().toPlainString()
                );
                updateAcademicSummary(
                        branches.getValue(),
                        semesters.getValue()
                );
            }
            if (branches.getValue() == null && !branchOptions.isEmpty()) {
                branches.setValue(branchOptions.get(0));
            }
            if (semesters.getValue() == null && !semesterOptions.isEmpty()) {
                semesters.setValue(semesterOptions.get(0));
            }
            loadSubjects();
            setStatus(profile == null
                    ? "Complete your profile to generate a personalized roadmap."
                    : "Profile loaded.", false);
            profileFeedback.setText("");
            profileFeedback.setVisible(false);
            profileFeedback.setManaged(false);
            overviewRetryButton.setVisible(false);
            overviewRetryButton.setManaged(false);
        }));
    }

    private void loadSubjects() {
        ReferenceOption branch = branches.getValue();
        ReferenceOption semester = semesters.getValue();
        if (branch == null || semester == null) {
            subjectList.getChildren().setAll(
                    new Label("Select a branch and semester to view subjects.")
            );
            return;
        }

        long requestVersion = ++subjectRequestVersion;
        subjectList.getChildren().setAll(new Label("Loading subjects..."));
        apiService.getSubjects(branch.id(), semester.id())
                .whenComplete((subjects, error) -> Platform.runLater(() -> {
                    if (requestVersion != subjectRequestVersion) {
                        return;
                    }
                    if (error != null) {
                        subjectList.getChildren().setAll(
                                new Label("Could not load subjects. " +
                                        message(error))
                        );
                        return;
                    }
                    if (subjects.isEmpty()) {
                        subjectList.getChildren().setAll(new Label(
                                "No subjects are configured for this selection."
                        ));
                        coursesValue.setText(hasSavedProfile ? "0" : "—");
                        return;
                    }
                    loadedSubjects = subjects;
                    coursesValue.setText(hasSavedProfile
                            ? String.valueOf(subjects.size())
                            : "—");
                    subjectList.getChildren().setAll(
                            subjects.stream().map(this::subjectLabel).toList()
                    );
                }));
    }

    private void updateAcademicSummary(
            ReferenceOption branch,
            ReferenceOption semester) {
        profileBranch.setText(branch == null ? "Not set" : branch.name());
        profileSemester.setText(semester == null ? "Not set" : semester.name());
        profileHeaderBranch.setText(
                branch == null ? "Branch not set" : branch.name()
        );
        personalBranchValue.setText(profileBranch.getText());
        personalSemesterValue.setText(profileSemester.getText());
    }

    private void loadLearningStats() {
        learningStatus.setText("Loading study activity...");
        dashboardApi.getDashboardSummary().whenComplete((summary, error) ->
                Platform.runLater(() -> {
                    if (error != null || summary == null) {
                        tasksDoneValue.setText("—");
                        studyTasksValue.setText("Unavailable");
                        overallProgressValue.setText("—");
                        learningProgressValue.setText("Unavailable");
                        learningStatus.setText(
                                error == null
                                        ? "Study activity is unavailable."
                                        : "Could not load study activity. " + message(error)
                        );
                        return;
                    }

                    int completedTasks = summary.path("completedTasks").asInt(0);
                    int totalTasks = summary.path("totalTasks").asInt(0);
                    String taskCount = completedTasks + " / " + totalTasks;
                    String progress = String.format(
                            java.util.Locale.ROOT,
                            "%.0f%%",
                            summary.path("overallProgress").asDouble(0)
                    );
                    tasksDoneValue.setText(String.valueOf(completedTasks));
                    studyTasksValue.setText(taskCount);
                    overallProgressValue.setText(progress);
                    learningProgressValue.setText(progress);
                    learningStatus.setText("");
                }));
    }

    private Label subjectLabel(SubjectOption subject) {
        String details = subject.toString();
        if (subject.credits() != null) {
            details += " · " + subject.credits() + " credits";
        }
        Label label = new Label(details);
        label.setWrapText(true);
        label.getStyleClass().add("subject-row");
        return label;
    }

    private void saveProfile() {
        if (saving || loadingData) {
            return;
        }
        ReferenceOption branch = branches.getValue();
        ReferenceOption semester = semesters.getValue();
        if (branch == null || semester == null) {
            showError("Select both a branch and a semester.");
            return;
        }

        BigDecimal hours;
        try {
            hours = new BigDecimal(dailyStudyHours.getText().trim());
            if (hours.compareTo(new BigDecimal("0.25")) < 0
                    || hours.compareTo(new BigDecimal("24.00")) > 0
                    || hours.scale() > 2) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException exception) {
            showError("Daily study hours must be between 0.25 and 24.00, " +
                    "with no more than two decimal places.");
            return;
        }

        saving = true;
        setBusy(true);
        setStatus("Saving profile...", false);
        ProfileRequest request = new ProfileRequest(
                branch.id(),
                semester.id(),
                interests.getText(),
                existingSkills.getText(),
                careerGoal.getText(),
                hours
        );
        apiService.saveProfile(request).whenComplete((saved, error) ->
                Platform.runLater(() -> {
                    saving = false;
                    setBusy(false);
                    if (error != null) {
                        showError("Could not save your profile. " + message(error));
                        return;
                    }
                    hasSavedProfile = true;
                    updateAcademicSummary(branch, semester);
                    loadSubjects();
                    setStatus("Profile saved.", false);
                    onProfileSaved.run();
                })
        );
    }

    private void selectOption(
            ComboBox<ReferenceOption> combo,
            int selectedId) {
        combo.getItems().stream()
                .filter(option -> option.id() == selectedId)
                .findFirst()
                .ifPresent(combo::setValue);
    }

    private void setBusy(boolean busy) {
        branches.setDisable(busy);
        semesters.setDisable(busy);
        interests.setDisable(busy);
        existingSkills.setDisable(busy);
        careerGoal.setDisable(busy);
        dailyStudyHours.setDisable(busy);
        saveButton.setDisable(busy);
        loading.setVisible(busy);
        loading.setManaged(busy);
    }

    private void showError(String message) {
        setStatus(message, true);
        retryButton.setVisible(true);
        retryButton.setManaged(true);
    }

    private void setStatus(String message, boolean error) {
        status.setText(message);
        status.setStyle(error
                ? "-fx-text-fill: #DC2626;"
                : "-fx-text-fill: #64748B;");
    }

    private String message(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null
                ? "Check the backend connection and retry."
                : cause.getMessage();
    }

    private String textOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private String displayOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private void applyResponsive(double width) {
        if (profileOverviewGrid == null) {
            return;
        }
        boolean narrow = width < 900;
        ColumnConstraints left = profileOverviewGrid
                .getColumnConstraints().get(0);
        ColumnConstraints right = profileOverviewGrid
                .getColumnConstraints().get(1);
        left.setPercentWidth(narrow ? 100 : 38);
        right.setPercentWidth(narrow ? 0 : 62);
        GridPane.setColumnIndex(profileIdentityCard, 0);
        GridPane.setColumnIndex(profilePersonalCard, narrow ? 0 : 1);
        GridPane.setRowIndex(profileIdentityCard, 0);
        GridPane.setRowIndex(profilePersonalCard, narrow ? 1 : 0);
        GridPane.setColumnSpan(profileIdentityCard, narrow ? 2 : 1);
        GridPane.setColumnSpan(profilePersonalCard, narrow ? 2 : 1);
    }
}
