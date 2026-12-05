package com.roadmap.ui.roadmap;

import com.roadmap.api.ReferenceApiClient;
import com.roadmap.api.RoadmapApiClient;
import com.roadmap.api.RoadmapDto;
import com.roadmap.api.RoadmapItemDto;
import com.roadmap.api.StudentProfileApiClient;
import com.roadmap.api.StudentProfileDto;
import com.roadmap.api.StudyScheduleApiClient;
import com.roadmap.api.SubjectOption;
import com.roadmap.ui.MainApp;
import com.roadmap.ui.resources.ResourcesView;
import com.roadmap.ui.schedule.StudyScheduleView;

import java.util.HashSet;
import java.util.Set;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class RoadmapView {
    private final RoadmapDto roadmap;
    private final RoadmapApiClient roadmapApiClient = new RoadmapApiClient();
    private final ReferenceApiClient referenceApiClient = new ReferenceApiClient();
    private final StudentProfileApiClient profileApiClient = new StudentProfileApiClient();
    private final StudyScheduleApiClient studyScheduleApiClient = new StudyScheduleApiClient();
    private final VBox root = new VBox(18);
    private final VBox itemContainer = new VBox(15);
    private final Label message = new Label();
    private final Set<Integer> pendingItemIds = new HashSet<>();
    private final Set<Integer> configuredItemIds = new HashSet<>();
    private Button generateScheduleButton;
    private boolean subjectsAvailable;

    public RoadmapView(RoadmapDto roadmap) {
        this.roadmap = roadmap;
        buildUI();
        loadItems();
    }

    private void buildUI() {
        root.setPadding(new Insets(30));
        root.setStyle("-fx-background-color: " + MainApp.BG + ";");

        Button backButton = new Button("← Back to Careers");
        MainApp.styleButton(backButton, false);
        backButton.setOnAction(event -> MainApp.showCareer());

        Label title = new Label(roadmap.roadmapTitle());
        MainApp.styleTitle(title);
        Label subtitle = new Label(roadmap.description());
        MainApp.styleLabel(subtitle);

        generateScheduleButton = new Button("Generate Study Schedule");
        MainApp.styleButton(generateScheduleButton, true);
        generateScheduleButton.setDisable(true);
        generateScheduleButton.setOnAction(event -> {
            try {
                int created = studyScheduleApiClient.generate();
                message.setText(created + " study task(s) created.");
                MainApp.setScene(MainApp.createScene(
                        new StudyScheduleView().getView(), 1000, 750));
            } catch (Exception e) {
                message.setText("Schedule generation failed: " + e.getMessage());
            }
        });
        MainApp.styleMessage(message);

        VBox header = new VBox(10, backButton, title, subtitle, generateScheduleButton, message);
        header.setPadding(new Insets(25));
        MainApp.styleRegion(header);
        root.getChildren().addAll(header, itemContainer);
    }

    private void loadItems() {
        try {
            StudentProfileDto profile = profileApiClient.getProfile();
            if (profile == null) {
                message.setText("Complete your student profile before configuring roadmap items.");
                generateScheduleButton.setDisable(true);
                return;
            }
            var subjects = referenceApiClient.getSubjects(profile.branchId(), profile.semesterId());
            var items = roadmapApiClient.getItems(roadmap.roadmapId());
            subjectsAvailable = !subjects.isEmpty();
            pendingItemIds.clear();
            configuredItemIds.clear();
            for (RoadmapItemDto item : items) {
                if ("PENDING".equalsIgnoreCase(item.status())) {
                    pendingItemIds.add(item.itemId());
                    if (isConfigured(item)) {
                        configuredItemIds.add(item.itemId());
                    }
                }
            }
            itemContainer.getChildren().clear();
            if (items.isEmpty()) {
                itemContainer.getChildren().add(new Label("No roadmap items were returned."));
                message.setText("This roadmap has no items to schedule.");
                updateScheduleButton();
                return;
            }
            for (RoadmapItemDto item : items) {
                itemContainer.getChildren().add(createItemCard(item, subjects));
            }
            if (pendingItemIds.isEmpty()) {
                message.setText("There are no pending roadmap items to schedule.");
            } else if (!subjectsAvailable) {
                message.setText("No subjects are configured for your profile branch and semester. "
                        + "Add subjects to the database before scheduling.");
            } else if (!configuredItemIds.containsAll(pendingItemIds)) {
                message.setText("Choose a subject and duration for every pending roadmap item "
                        + "before generating the schedule.");
            }
            updateScheduleButton();
        } catch (Exception e) {
            message.setText("Roadmap could not be loaded: " + e.getMessage());
            generateScheduleButton.setDisable(true);
        }
    }

    private VBox createItemCard(RoadmapItemDto item, java.util.List<SubjectOption> subjects) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(20));
        MainApp.styleRegion(card);

        Label title = new Label(item.sequenceOrder() + ". " + item.itemTitle());
        title.setStyle("-fx-text-fill: #F1F5F9; -fx-font-size: 17px; -fx-font-weight: bold;");
        Label description = new Label(item.itemDescription());
        description.setWrapText(true);
        MainApp.styleLabel(description);
        Label targetDate = new Label("Target date: "
                + (item.targetDate() == null ? "Not set" : item.targetDate()));
        MainApp.styleLabel(targetDate);

        ComboBox<SubjectOption> subjectCombo = new ComboBox<>();
        subjectCombo.getItems().setAll(subjects);
        subjectCombo.setPromptText("Select a subject from your branch and semester");
        subjectCombo.setDisable(subjects.isEmpty());
        subjects.stream()
                .filter(subject -> java.util.Objects.equals(subject.subjectId(), item.subjectId()))
                .findFirst()
                .ifPresent(subjectCombo::setValue);
        styleCombo(subjectCombo);

        TextField estimatedMinutes = new TextField(
                item.estimatedMinutes() == null ? "" : item.estimatedMinutes().toString());
        estimatedMinutes.setPromptText("Estimated study time in minutes");
        MainApp.styleField(estimatedMinutes);

        Button saveConfiguration = new Button("Save subject and duration");
        MainApp.styleButton(saveConfiguration, false);
        saveConfiguration.setDisable(subjects.isEmpty());
        saveConfiguration.setOnAction(event -> {
            if (subjectCombo.getValue() == null) {
                message.setText("Select the matching branch/semester subject.");
                return;
            }
            try {
                int minutes = Integer.parseInt(estimatedMinutes.getText().trim());
                roadmapApiClient.configureItem(
                        item.itemId(), subjectCombo.getValue().subjectId(), minutes);
                configuredItemIds.add(item.itemId());
                updateScheduleButton();
                message.setText("Roadmap item configuration saved.");
            } catch (NumberFormatException e) {
                message.setText("Enter the estimated duration in whole minutes.");
            } catch (Exception e) {
                message.setText("Roadmap item update failed: " + e.getMessage());
            }
        });

        ComboBox<String> statusCombo = new ComboBox<>();
        statusCombo.getItems().addAll("PENDING", "IN_PROGRESS", "COMPLETED");
        statusCombo.setValue(item.status());
        styleCombo(statusCombo);
        statusCombo.setOnAction(event -> {
            try {
                roadmapApiClient.updateItemStatus(item.itemId(), statusCombo.getValue());
                if ("PENDING".equals(statusCombo.getValue())) {
                    pendingItemIds.add(item.itemId());
                    if (isConfigured(item)) {
                        configuredItemIds.add(item.itemId());
                    }
                } else {
                    pendingItemIds.remove(item.itemId());
                }
                updateScheduleButton();
                message.setText("Roadmap status updated.");
            } catch (Exception e) {
                message.setText("Status update failed: " + e.getMessage());
                statusCombo.setValue(item.status());
            }
        });

        Button resourcesButton = new Button("Find related learning resources");
        MainApp.styleButton(resourcesButton, false);
        resourcesButton.setOnAction(event -> MainApp.setScene(MainApp.createScene(
                new ResourcesView(item.skillId(), item.subjectId()).getView(), 1000, 750)));

        card.getChildren().addAll(
                title, description, targetDate, subjectCombo, estimatedMinutes,
                saveConfiguration, statusCombo, resourcesButton);
        return card;
    }

    private void styleCombo(ComboBox<?> combo) {
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setMinHeight(45);
        combo.setStyle("-fx-background-color: #1E293B; -fx-background-radius: 10;"
                + "-fx-border-color: #334155; -fx-border-radius: 10; -fx-padding: 5;");
    }

    private boolean isConfigured(RoadmapItemDto item) {
        return item.subjectId() != null
                && item.estimatedMinutes() != null
                && item.estimatedMinutes() > 0;
    }

    private void updateScheduleButton() {
        generateScheduleButton.setDisable(!subjectsAvailable
                || pendingItemIds.isEmpty()
                || !configuredItemIds.containsAll(pendingItemIds));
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
