package com.roadmap.ui.schedule;

import com.roadmap.api.StudyScheduleApiClient;
import com.roadmap.model.StudyTask;
import com.roadmap.ui.MainApp;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

public class StudyScheduleView {
    private final StudyScheduleApiClient scheduleApiClient = new StudyScheduleApiClient();
    private final VBox root = new VBox(16);
    private final VBox taskList = new VBox(12);
    private final ComboBox<String> rangeCombo = new ComboBox<>();
    private final Label message = new Label();

    public StudyScheduleView() {
        buildUI();
        loadTasks();
    }

    private void buildUI() {
        root.setPadding(new Insets(28));
        root.setStyle("-fx-background-color: " + MainApp.BG + ";");
        Button back = new Button("← Dashboard");
        MainApp.styleButton(back, false);
        back.setOnAction(event -> MainApp.showDashboard());

        Label title = new Label("Study Schedule");
        MainApp.styleTitle(title);
        Label subtitle = new Label("Generated from your active roadmap and daily study availability.");
        MainApp.styleLabel(subtitle);

        Button generate = new Button("Generate / Complete Schedule");
        MainApp.styleButton(generate, true);
        generate.setOnAction(event -> {
            try {
                int created = scheduleApiClient.generate();
                message.setText(created + " new task(s) scheduled.");
                loadTasks();
            } catch (Exception e) {
                message.setText("Schedule generation failed: " + e.getMessage());
            }
        });

        rangeCombo.getItems().setAll("Upcoming", "Today", "All tasks");
        rangeCombo.setValue("Upcoming");
        rangeCombo.setOnAction(event -> loadTasks());
        MainApp.styleMessage(message);
        VBox header = new VBox(10, back, title, subtitle, generate, rangeCombo, message);
        header.setPadding(new Insets(22));
        MainApp.styleRegion(header);
        root.getChildren().addAll(header, taskList);
    }

    private void loadTasks() {
        try {
            var tasks = switch (rangeCombo.getValue() == null ? "Upcoming" : rangeCombo.getValue()) {
                case "Today" -> scheduleApiClient.getToday();
                case "All tasks" -> scheduleApiClient.getAll();
                default -> scheduleApiClient.getUpcoming();
            };
            taskList.getChildren().clear();
            if (tasks.isEmpty()) {
                taskList.getChildren().add(new Label("No study tasks are scheduled."));
                return;
            }
            tasks.forEach(task -> taskList.getChildren().add(taskCard(task)));
            message.setText("");
        } catch (Exception e) {
            taskList.getChildren().clear();
            message.setText("Schedule could not be loaded: " + e.getMessage());
        }
    }

    private VBox taskCard(StudyTask task) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(18));
        MainApp.styleRegion(card);
        Label title = new Label(task.getTaskTitle());
        title.setStyle("-fx-text-fill: #F1F5F9; -fx-font-size: 17px; -fx-font-weight: bold;");
        Label detail = new Label(task.getScheduledDate() + " · "
                + (task.getStartTime() == null ? "Time not set" : task.getStartTime())
                + "–" + (task.getEndTime() == null ? "Time not set" : task.getEndTime())
                + " · " + task.getEstimatedMinutes() + " minutes · " + task.getPriority());
        MainApp.styleLabel(detail);
        Label description = new Label(task.getDescription() == null ? "" : task.getDescription());
        description.setWrapText(true);
        MainApp.styleLabel(description);

        ComboBox<String> status = new ComboBox<>();
        status.getItems().setAll("PENDING", "IN_PROGRESS", "COMPLETED");
        status.setValue(task.getStatus());
        status.setMaxWidth(Double.MAX_VALUE);
        status.setOnAction(event -> {
            try {
                scheduleApiClient.updateStatus(task.getTaskId(), status.getValue());
                message.setText("Task status updated.");
            } catch (Exception e) {
                message.setText("Task update failed: " + e.getMessage());
                status.setValue(task.getStatus());
            }
        });
        card.getChildren().addAll(title, detail, description, status);
        return card;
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
