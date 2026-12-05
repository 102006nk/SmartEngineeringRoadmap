package com.roadmap.ui.resources;

import java.util.HashMap;
import java.util.Map;

import com.roadmap.api.LearningResourceApiClient;
import com.roadmap.api.ReferenceApiClient;
import com.roadmap.api.ResourceProgressApiClient;
import com.roadmap.api.SkillOption;
import com.roadmap.api.StudentProfileApiClient;
import com.roadmap.api.StudentProfileDto;
import com.roadmap.api.SubjectOption;
import com.roadmap.model.LearningResource;
import com.roadmap.model.StudentResourceProgress;
import com.roadmap.ui.MainApp;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class ResourcesView {
    private final LearningResourceApiClient resourceApiClient = new LearningResourceApiClient();
    private final ResourceProgressApiClient progressApiClient = new ResourceProgressApiClient();
    private final ReferenceApiClient referenceApiClient = new ReferenceApiClient();
    private final StudentProfileApiClient profileApiClient = new StudentProfileApiClient();
    private final Integer initialSkillId;
    private final Integer initialSubjectId;

    private final VBox root = new VBox(16);
    private final VBox resourceList = new VBox(12);
    private final TextField searchField = new TextField();
    private final ComboBox<SubjectOption> subjectCombo = new ComboBox<>();
    private final ComboBox<SkillOption> skillCombo = new ComboBox<>();
    private final ComboBox<String> difficultyCombo = new ComboBox<>();
    private final ComboBox<String> typeCombo = new ComboBox<>();
    private final Label message = new Label();
    private final Map<Integer, StudentResourceProgress> progressByResource = new HashMap<>();

    public ResourcesView() {
        this(null, null);
    }

    public ResourcesView(Integer skillId, Integer subjectId) {
        this.initialSkillId = skillId;
        this.initialSubjectId = subjectId;
        buildUI();
        loadFilters();
        loadResources();
    }

    private void buildUI() {
        root.setPadding(new Insets(28));
        root.setStyle("-fx-background-color: " + MainApp.BG + ";");

        Button back = new Button("← Dashboard");
        MainApp.styleButton(back, false);
        back.setOnAction(event -> MainApp.showDashboard());
        Label title = new Label("Learning Resources");
        MainApp.styleTitle(title);
        Label subtitle = new Label("Search and filter resources from the shared catalog.");
        MainApp.styleLabel(subtitle);

        searchField.setPromptText("Search by title or description");
        MainApp.styleField(searchField);
        subjectCombo.setPromptText("All subjects");
        skillCombo.setPromptText("All skills");
        difficultyCombo.getItems().setAll("All difficulties", "BEGINNER", "INTERMEDIATE", "ADVANCED");
        difficultyCombo.setValue("All difficulties");
        typeCombo.setPromptText("All resource types");
        styleCombo(subjectCombo);
        styleCombo(skillCombo);
        styleCombo(difficultyCombo);
        styleCombo(typeCombo);

        Button search = new Button("Search");
        MainApp.styleButton(search, true);
        search.setOnAction(event -> loadResources());
        searchField.setOnAction(event -> loadResources());
        HBox filters = new HBox(10, searchField, subjectCombo, skillCombo,
                difficultyCombo, typeCombo, search);
        HBox.setHgrow(searchField, Priority.ALWAYS);

        MainApp.styleMessage(message);
        VBox header = new VBox(10, back, title, subtitle, filters, message);
        header.setPadding(new Insets(22));
        MainApp.styleRegion(header);
        root.getChildren().addAll(header, resourceList);
    }

    private void loadFilters() {
        try {
            subjectCombo.getItems().clear();
            StudentProfileDto profile = profileApiClient.getProfile();
            if (profile != null) {
                var subjects = referenceApiClient.getSubjects(
                        profile.branchId(), profile.semesterId());
                subjectCombo.getItems().setAll(subjects);
                if (initialSubjectId != null) {
                    subjects.stream()
                            .filter(subject -> subject.subjectId() == initialSubjectId)
                            .findFirst()
                            .ifPresent(subjectCombo::setValue);
                }
            }
            skillCombo.getItems().setAll(referenceApiClient.getSkills());
            if (initialSkillId != null) {
                skillCombo.getItems().stream()
                        .filter(skill -> skill.skillId() == initialSkillId)
                        .findFirst()
                        .ifPresent(skillCombo::setValue);
            }
            typeCombo.getItems().setAll(referenceApiClient.getResourceTypes());
            typeCombo.setPromptText("All resource types");
        } catch (Exception e) {
            message.setText("Some filters could not be loaded: " + e.getMessage());
        }
    }

    private void loadResources() {
        try {
            Integer subjectId = subjectCombo.getValue() == null
                    ? initialSubjectId : subjectCombo.getValue().subjectId();
            Integer skillId = skillCombo.getValue() == null
                    ? initialSkillId : skillCombo.getValue().skillId();
            String difficulty = "All difficulties".equals(difficultyCombo.getValue())
                    ? null : difficultyCombo.getValue();
            String type = typeCombo.getValue();
            var resources = resourceApiClient.getResources(
                    subjectId, skillId, difficulty, searchField.getText(), type);
            loadProgress();
            resourceList.getChildren().setAll();
            if (resources.isEmpty()) {
                resourceList.getChildren().add(new Label("No matching resources were found."));
                return;
            }
            resources.forEach(resource -> resourceList.getChildren().add(resourceCard(resource)));
            message.setText("");
        } catch (Exception e) {
            resourceList.getChildren().setAll();
            message.setText("Resources could not be loaded: " + e.getMessage());
        }
    }

    private void loadProgress() {
        progressByResource.clear();
        try {
            progressApiClient.getProgress().forEach(progress ->
                    progressByResource.put(progress.getResourceId(), progress));
        } catch (Exception e) {
            message.setText("Resource catalog loaded; progress needs a completed profile: "
                    + e.getMessage());
        }
    }

    private VBox resourceCard(LearningResource resource) {
        VBox card = new VBox(9);
        card.setPadding(new Insets(18));
        MainApp.styleRegion(card);

        Label title = new Label(resource.getResourceTitle());
        title.setStyle("-fx-text-fill: #F1F5F9; -fx-font-size: 17px; -fx-font-weight: bold;");
        Label details = new Label(String.join(" · ",
                safe(resource.getResourceType()),
                safe(resource.getDifficulty()),
                resource.isVerified() ? "Verified" : "Unverified"));
        MainApp.styleLabel(details);
        Label description = new Label(safe(resource.getDescription()));
        description.setWrapText(true);
        MainApp.styleLabel(description);
        Label url = new Label(safe(resource.getResourceUrl()));
        url.setWrapText(true);
        MainApp.styleLabel(url);

        StudentResourceProgress progress = progressByResource.get(resource.getResourceId());
        Button bookmark = new Button(progress != null && progress.isBookmarked()
                ? "Remove Bookmark" : "Bookmark");
        MainApp.styleButton(bookmark, false);
        bookmark.setOnAction(event -> {
            try {
                progressApiClient.setBookmarked(resource.getResourceId(),
                        progress == null || !progress.isBookmarked());
                loadResources();
            } catch (Exception e) {
                message.setText("Bookmark update failed: " + e.getMessage());
            }
        });

        ComboBox<String> status = new ComboBox<>();
        status.getItems().setAll("NOT_STARTED", "IN_PROGRESS", "COMPLETED");
        status.setValue(progress == null ? "NOT_STARTED" : progress.getCompletionStatus());
        styleCombo(status);
        status.setOnAction(event -> {
            try {
                progressApiClient.setCompletionStatus(resource.getResourceId(), status.getValue());
                loadResources();
            } catch (Exception e) {
                message.setText("Progress update failed: " + e.getMessage());
            }
        });

        card.getChildren().addAll(title, details, description, url, bookmark, status);
        return card;
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "Not specified" : value;
    }

    private void styleCombo(ComboBox<?> combo) {
        combo.setMinHeight(42);
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setStyle("-fx-background-color: #1E293B; -fx-background-radius: 10;"
                + "-fx-border-color: #334155; -fx-border-radius: 10;");
    }

    public Parent getView() {
        ScrollPane scrollPane = new ScrollPane(root);
        scrollPane.setFitToWidth(true);
        scrollPane.setPannable(true);
        scrollPane.setStyle("-fx-background: #0B1120; -fx-background-color: #0B1120;"
                + "-fx-border-color: transparent;");
        return scrollPane;
    }
}
