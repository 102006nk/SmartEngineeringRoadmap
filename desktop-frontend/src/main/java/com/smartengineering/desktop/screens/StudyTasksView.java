package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.StudyTaskApiService;
import com.smartengineering.desktop.service.StudyTaskApiService.StudyTask;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.event.ActionEvent;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;

public class StudyTasksView {

    private static final List<String> STATUSES = List.of(
            "PENDING",
            "IN_PROGRESS",
            "COMPLETED"
    );
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private final StudyTaskApiService apiService;
    private final Runnable onTasksChanged;
    private final BorderPane root = new BorderPane();
    private final TableView<StudyTask> taskTable = new TableView<>();
    private final Button refreshButton = new Button("Refresh");
    private final Button generateButton = new Button("Generate tasks");
    private final Label statusLabel = new Label("Loading study tasks...");
    private boolean requestInProgress;

    public StudyTasksView(AuthSession session, Runnable onTasksChanged) {
        apiService = new StudyTaskApiService(
                Objects.requireNonNull(session, "session")
        );
        this.onTasksChanged = Objects.requireNonNull(
                onTasksChanged,
                "onTasksChanged"
        );
        root.getStyleClass().add("screen-root");
        buildView();
        loadTasks();
    }

    public Parent getView() {
        return root;
    }

    private void buildView() {
        VBox content = new VBox(18);
        content.setPadding(new Insets(32));
        content.getStyleClass().add("page-content");

        Label heading = new Label("Study Tasks");
        heading.getStyleClass().add("page-title");
        Label description = new Label(
                "Generate tasks from your active roadmap, schedule pending " +
                        "tasks, and update completion status."
        );
        description.setWrapText(true);
        description.getStyleClass().add("page-subtitle");

        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("body-muted");
        refreshButton.getStyleClass().add("secondary-button");
        generateButton.getStyleClass().add("primary-button");
        HBox controls = new HBox(
                12,
                statusLabel,
                refreshButton,
                generateButton
        );
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        refreshButton.setOnAction(event -> loadTasks());
        generateButton.setOnAction(event -> generateTasks());

        configureTable();
        taskTable.setPlaceholder(
                new Label("No study tasks yet. Generate tasks from your active roadmap.")
        );
        VBox.setVgrow(taskTable, Priority.ALWAYS);

        content.getChildren().addAll(heading, description, controls, taskTable);
        root.setCenter(content);
    }

    private void configureTable() {
        TableColumn<StudyTask, String> title = new TableColumn<>("Task");
        title.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().taskTitle())
        );
        title.setPrefWidth(200);

        TableColumn<StudyTask, String> description =
                new TableColumn<>("Description");
        description.setCellValueFactory(cell -> new SimpleStringProperty(
                displayOr(cell.getValue().description(), "—")
        ));
        description.setPrefWidth(280);

        TableColumn<StudyTask, String> due = new TableColumn<>("Scheduled");
        due.setCellValueFactory(cell -> {
            StudyTask task = cell.getValue();
            if (task.scheduledDate() == null) {
                return new SimpleStringProperty("Not scheduled");
            }
            String value = task.scheduledDate().toString();
            if (task.startTime() != null) {
                value += " " + TIME_FORMAT.format(task.startTime());
            }
            return new SimpleStringProperty(value);
        });
        due.setPrefWidth(145);

        TableColumn<StudyTask, String> status = new TableColumn<>("Status");
        status.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().status())
        );
        status.setCellFactory(column -> new TableCell<>() {
            private final ComboBox<String> statusBox = new ComboBox<>();
            private boolean updating;

            {
                statusBox.getItems().setAll(STATUSES);
                statusBox.setMaxWidth(Double.MAX_VALUE);
                statusBox.setOnAction(event -> {
                    if (updating) {
                        return;
                    }
                    StudyTask task = getTableRow().getItem();
                    String updatedStatus = statusBox.getValue();
                    if (task != null && updatedStatus != null
                            && !updatedStatus.equals(task.status())) {
                        updateStatus(task, updatedStatus);
                    }
                });
            }

            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setGraphic(null);
                } else {
                    updating = true;
                    statusBox.setValue(value);
                    statusBox.setDisable(requestInProgress);
                    updating = false;
                    setGraphic(statusBox);
                }
            }
        });
        status.setPrefWidth(145);

        TableColumn<StudyTask, Void> actions = new TableColumn<>("Actions");
        actions.setCellFactory(column -> new TableCell<>() {
            private final Button schedule = new Button("Schedule");
            {
                schedule.setOnAction(event -> {
                    StudyTask task = getTableRow().getItem();
                    if (task != null) {
                        showScheduleDialog(task);
                    }
                });
            }

            @Override
            protected void updateItem(Void value, boolean empty) {
                super.updateItem(value, empty);
                StudyTask task = empty ? null : getTableRow().getItem();
                setGraphic(empty ? null : schedule);
                schedule.setDisable(requestInProgress
                        || task == null
                        || !"PENDING".equals(task.status()));
            }
        });
        actions.setPrefWidth(100);

        taskTable.getColumns().setAll(List.of(
                title,
                description,
                due,
                status,
                actions
        ));
        taskTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );
    }

    private void loadTasks() {
        if (requestInProgress) {
            return;
        }
        setBusy(true);
        statusLabel.setText("Loading study tasks...");
        apiService.getTasks().whenComplete((tasks, error) ->
                Platform.runLater(() -> {
                    setBusy(false);
                    if (error != null) {
                        statusLabel.setText(
                                "Could not load study tasks. " + message(error)
                        );
                        taskTable.getItems().clear();
                        return;
                    }
                    taskTable.getItems().setAll(tasks);
                    statusLabel.setText(tasks.isEmpty()
                            ? "No study tasks are available yet."
                            : tasks.size() + " task(s) loaded.");
                })
        );
    }

    private void generateTasks() {
        if (requestInProgress) {
            return;
        }
        setBusy(true);
        statusLabel.setText("Generating study tasks from your roadmap...");
        apiService.generateTasks().thenCompose(
                generated -> apiService.getTasks()
                        .thenApply(tasks -> new GeneratedTasks(generated, tasks))
        ).whenComplete((result, error) -> Platform.runLater(() -> {
            setBusy(false);
            if (error != null) {
                statusLabel.setText(
                        "Could not generate study tasks. " + message(error)
                );
                return;
            }
            taskTable.getItems().setAll(result.tasks());
            statusLabel.setText(
                    result.generated() + " task(s) generated; " +
                            result.tasks().size() + " total task(s)."
            );
            onTasksChanged.run();
        }));
    }

    private void updateStatus(StudyTask task, String status) {
        if (requestInProgress) {
            return;
        }
        setBusy(true);
        statusLabel.setText("Updating task status...");
        apiService.updateStatus(task.taskId(), status)
                .whenComplete((ignored, error) -> Platform.runLater(() -> {
                    setBusy(false);
                    if (error != null) {
                        statusLabel.setText(
                                "Could not update task status. " + message(error)
                        );
                        return;
                    }
                    onTasksChanged.run();
                    loadTasks();
                }));
    }

    private void showScheduleDialog(StudyTask task) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Schedule study task");
        dialog.setHeaderText(task.taskTitle());
        ButtonType saveType = new ButtonType(
                "Save schedule",
                ButtonBar.ButtonData.OK_DONE
        );
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        DatePicker date = new DatePicker(
                task.scheduledDate() == null
                        ? LocalDate.now()
                        : task.scheduledDate()
        );
        TextField time = new TextField(task.startTime() == null
                ? "09:00"
                : TIME_FORMAT.format(task.startTime()));
        time.setPromptText("09:00");

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(14, 0, 4, 0));
        form.addRow(0, new Label("Date"), date);
        form.addRow(1, new Label("Start time (HH:mm)"), time);
        dialog.getDialogPane().setContent(form);

        Button save = (Button) dialog.getDialogPane().lookupButton(saveType);
        save.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            LocalTime start;
            if (date.getValue() == null
                    || date.getValue().isBefore(LocalDate.now())) {
                showMessage("Choose today or a future date.");
                return;
            }
            try {
                start = LocalTime.parse(time.getText().trim(), TIME_FORMAT);
            } catch (DateTimeParseException exception) {
                showMessage("Enter the start time in HH:mm format.");
                return;
            }

            save.setDisable(true);
            apiService.reschedule(task.taskId(), date.getValue(), start)
                    .whenComplete((ignored, error) -> Platform.runLater(() -> {
                        save.setDisable(false);
                        if (error != null) {
                            showMessage(
                                    "Could not schedule this task. " +
                                            message(error)
                            );
                            return;
                        }
                        dialog.close();
                        onTasksChanged.run();
                        loadTasks();
                    }));
        });
        dialog.show();
    }

    private void setBusy(boolean busy) {
        requestInProgress = busy;
        refreshButton.setDisable(busy);
        generateButton.setDisable(busy);
        taskTable.refresh();
    }

    private void showMessage(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Check study task");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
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

    private String displayOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private record GeneratedTasks(int generated, List<StudyTask> tasks) {
    }
}
