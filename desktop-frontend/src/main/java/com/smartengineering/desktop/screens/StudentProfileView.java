package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.StudentProfileApiService;
import com.smartengineering.desktop.service.StudentProfileApiService.ProfileRequest;
import com.smartengineering.desktop.service.StudentProfileApiService.ReferenceOption;
import com.smartengineering.desktop.service.StudentProfileApiService.StudentProfile;
import com.smartengineering.desktop.service.StudentProfileApiService.SubjectOption;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class StudentProfileView {

    private final StudentProfileApiService apiService;
    private final Runnable onProfileSaved;
    private final VBox root = new VBox(18);
    private final ComboBox<ReferenceOption> branches = new ComboBox<>();
    private final ComboBox<ReferenceOption> semesters = new ComboBox<>();
    private final TextArea interests = new TextArea();
    private final TextArea existingSkills = new TextArea();
    private final TextField careerGoal = new TextField();
    private final TextField dailyStudyHours = new TextField();
    private final VBox subjectList = new VBox(8);
    private final Label status = new Label("Loading profile and reference data...");
    private final Button saveButton = new Button("Save profile");
    private final Button retryButton = new Button("Retry");
    private final ProgressIndicator loading = new ProgressIndicator();
    private boolean loadingData;
    private boolean saving;
    private long subjectRequestVersion;

    public StudentProfileView(AuthSession session, Runnable onProfileSaved) {
        apiService = new StudentProfileApiService(
                Objects.requireNonNull(session, "session")
        );
        this.onProfileSaved = Objects.requireNonNull(
                onProfileSaved,
                "onProfileSaved"
        );
        root.setPadding(new Insets(32));
        root.getStyleClass().addAll("screen-root", "page-content");
        buildView();
        loadData();
    }

    public Parent getView() {
        return root;
    }

    private void buildView() {
        Label heading = new Label("Student Profile");
        heading.getStyleClass().add("page-title");
        Label description = new Label(
                "Choose your branch and semester, review available subjects, " +
                        "and save the profile used for personalized roadmaps."
        );
        description.setWrapText(true);
        description.getStyleClass().add("page-subtitle");

        GridPane form = new GridPane();
        form.setHgap(14);
        form.setVgap(12);
        form.setPadding(new Insets(20));
        form.getStyleClass().add("surface-card");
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
        retryButton.getStyleClass().add("secondary-button");
        root.getChildren().addAll(
                heading,
                description,
                form,
                subjectsHeading,
                subjectList,
                status,
                loading,
                retryButton,
                saveButton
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
    }

    private void loadData() {
        if (loadingData) {
            return;
        }
        loadingData = true;
        setBusy(true);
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
                return;
            }

            List<ReferenceOption> branchOptions = branchRequest.join();
            List<ReferenceOption> semesterOptions = semesterRequest.join();
            StudentProfile profile = profileRequest.join();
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
                        subjectList.getChildren().setAll(
                                new Label("No subjects are configured for this selection.")
                        );
                        return;
                    }
                    subjectList.getChildren().setAll(
                            subjects.stream().map(this::subjectLabel).toList()
                    );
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
}
