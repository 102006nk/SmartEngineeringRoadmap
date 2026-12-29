package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.AiApiService;
import com.smartengineering.desktop.service.StudyTaskApiService;
import com.smartengineering.desktop.service.StudyTaskApiService.StudyTask;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class StudyTasksView {

    private static final List<String> STATUSES = List.of(
            "PENDING",
            "IN_PROGRESS",
            "COMPLETED"
    );

    private final StudyTaskApiService apiService;
    private final AiApiService aiApi;
    private final Runnable onTasksChanged;
    private final BorderPane root = new BorderPane();
    private final TableView<StudyTask> taskTable = new TableView<>();
    private final Button refreshButton = new Button("Refresh");
    private final Button generateButton = new Button("+ Generate Tasks");
    private final Label statusLabel = new Label("Loading study tasks...");
    private final Label totalValue = new Label("0");
    private final Label completedValue = new Label("0");
    private final Label pendingValue = new Label("0");
    private final Label progressValue = new Label("0%");
    private final ProgressIndicator progressIndicator = new ProgressIndicator(0);
    private boolean requestInProgress;
    private boolean generating;

    public StudyTasksView(AuthSession session, Runnable onTasksChanged) {
        apiService = new StudyTaskApiService(
                Objects.requireNonNull(session, "session")
        );
        aiApi = new AiApiService(session);
        this.onTasksChanged = Objects.requireNonNull(
                onTasksChanged,
                "onTasksChanged"
        );
        root.getStyleClass().addAll("screen-root", "study-tasks-view");
        buildView();
        loadTasks();
    }

    public Parent getView() {
        return root;
    }

    private void buildView() {
        VBox content = new VBox(18);
        content.setPadding(new Insets(26, 30, 30, 30));
        content.getStyleClass().addAll("page-content", "study-tasks-content");

        Label heading = new Label("Study Tasks");
        heading.getStyleClass().add("page-title");
        Label description = new Label(
                "Manage your active roadmap tasks, schedule pending tasks, " +
                        "and track completion status."
        );
        description.setWrapText(true);
        description.getStyleClass().add("page-subtitle");

        VBox headingBlock = new VBox(5, heading, description);
        VBox.setVgrow(headingBlock, Priority.ALWAYS);
        generateButton.getStyleClass().addAll(
                "primary-button",
                "study-task-generate-button"
        );
        generateButton.setOnAction(event -> generateTasks());
        HBox pageHeader = new HBox(18, headingBlock, generateButton);
        pageHeader.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(headingBlock, Priority.ALWAYS);

        HBox summaryCards = createSummaryCards();
        configureTable();

        Label tableHeading = new Label("Your tasks");
        tableHeading.getStyleClass().add("study-task-table-heading");
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().addAll(
                "body-muted",
                "study-task-message"
        );
        refreshButton.getStyleClass().addAll(
                "secondary-button",
                "study-task-refresh-button"
        );
        refreshButton.setOnAction(event -> loadTasks());
        Button aiStudyPlanButton = new Button("AI Study Plan");
        aiStudyPlanButton.getStyleClass().add("secondary-button");
        aiStudyPlanButton.setOnAction(event ->
                AiFeatureDialogs.showStudyPlanDialog(root, aiApi));
        HBox tableHeader = new HBox(
                12,
                tableHeading,
                statusLabel,
                aiStudyPlanButton,
                refreshButton
        );
        tableHeader.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);

        VBox tablePanel = new VBox(12, tableHeader, taskTable);
        tablePanel.setPadding(new Insets(18));
        tablePanel.getStyleClass().add("study-task-table-panel");
        VBox.setVgrow(taskTable, Priority.ALWAYS);

        content.getChildren().addAll(pageHeader, summaryCards, tablePanel);
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("study-tasks-scroll");
        root.setCenter(scrollPane);
    }

    private HBox createSummaryCards() {
        HBox cards = new HBox(12);
        cards.getStyleClass().add("study-task-summary-grid");
        cards.getChildren().addAll(
                createStatCard("Total Tasks", totalValue, "▤", "blue"),
                createStatCard("Completed", completedValue, "✓", "green"),
                createStatCard("Pending", pendingValue, "◷", "amber"),
                createProgressCard()
        );
        return cards;
    }

    private HBox createStatCard(
            String title,
            Label value,
            String icon,
            String accent) {
        Label iconLabel = new Label(icon);
        iconLabel.getStyleClass().add("study-task-stat-icon");
        VBox text = new VBox(4);
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("study-task-stat-title");
        value.getStyleClass().add("study-task-stat-value");
        text.getChildren().addAll(titleLabel, value);

        HBox card = new HBox(12, iconLabel, text);
        configureStatCard(card, accent);
        card.setAlignment(Pos.CENTER_LEFT);
        return card;
    }

    private HBox createProgressCard() {
        Label title = new Label("Progress");
        title.getStyleClass().add("study-task-stat-title");
        progressValue.getStyleClass().add("study-task-progress-value");
        progressIndicator.setMaxSize(42, 42);
        progressIndicator.getStyleClass().add("study-task-progress-ring");
        StackPane ring = new StackPane(progressIndicator, progressValue);
        ring.setMinSize(48, 48);
        ring.setPrefSize(48, 48);

        VBox text = new VBox(4, title);
        HBox card = new HBox(10, text, ring);
        card.setAlignment(Pos.CENTER);
        HBox.setHgrow(text, Priority.ALWAYS);
        configureStatCard(card, "neutral");
        return card;
    }

    private void configureStatCard(HBox card, String accent) {
        card.getStyleClass().addAll(
                "study-task-stat-card",
                "study-task-stat-" + accent
        );
        card.setMinWidth(128);
        card.setPrefWidth(168);
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
    }

    private void configureTable() {
        taskTable.getStyleClass().add("study-task-table");
        taskTable.setPlaceholder(emptyState(
                "No study tasks yet. Generate tasks from your active roadmap."
        ));

        TableColumn<StudyTask, String> title = new TableColumn<>("Task");
        title.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().taskTitle())
        );
        title.setPrefWidth(165);

        TableColumn<StudyTask, String> description =
                new TableColumn<>("Description");
        description.setCellValueFactory(cell -> new SimpleStringProperty(
                displayOr(cell.getValue().description(), "—")
        ));
        description.setCellFactory(column -> new TableCell<>() {
            private final Label descriptionLabel = new Label();

            {
                descriptionLabel.getStyleClass().add("study-task-description");
                descriptionLabel.setMaxWidth(Double.MAX_VALUE);
                descriptionLabel.setTextOverrun(
                        javafx.scene.control.OverrunStyle.ELLIPSIS
                );
            }

            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setGraphic(null);
                    setTooltip(null);
                    return;
                }
                descriptionLabel.setText(value);
                setGraphic(descriptionLabel);
                setTooltip(new Tooltip(value));
            }
        });
        description.setPrefWidth(250);

        TableColumn<StudyTask, String> due = new TableColumn<>("Due Date");
        due.setCellValueFactory(cell -> new SimpleStringProperty(
                StudyTasksSupport.formatDueDate(cell.getValue())
        ));
        due.setPrefWidth(145);

        TableColumn<StudyTask, String> status = new TableColumn<>("Status");
        status.setCellValueFactory(cell -> new SimpleStringProperty(
                StudyTasksSupport.displayStatus(cell.getValue().status())
        ));
        status.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                getStyleClass().removeIf(
                        style -> style.startsWith("study-task-status-")
                );
                if (empty || value == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                StudyTask task = getTableRow().getItem();
                setText(value);
                getStyleClass().add(
                        StudyTasksSupport.statusStyleClass(
                                task == null ? null : task.status()
                        )
                );
            }
        });
        status.setPrefWidth(125);

        TableColumn<StudyTask, Void> actions = new TableColumn<>("Action");
        actions.setCellFactory(column -> new TableCell<>() {
            private final MenuButton menu = new MenuButton("⋯");

            {
                menu.getStyleClass().add("study-task-action-menu");
            }

            @Override
            protected void updateItem(Void value, boolean empty) {
                super.updateItem(value, empty);
                StudyTask task = empty ? null : getTableRow().getItem();
                menu.getItems().setAll(actionItems(task));
                menu.setDisable(requestInProgress || menu.getItems().isEmpty());
                setGraphic(task == null || menu.getItems().isEmpty()
                        ? null
                        : menu);
            }

            private List<MenuItem> actionItems(StudyTask task) {
                if (task == null) {
                    return List.of();
                }
                List<MenuItem> items = new ArrayList<>();
                String currentStatus = StudyTasksSupport.normalizedStatus(
                        task.status()
                );
                if ("PENDING".equals(currentStatus)) {
                    MenuItem schedule = new MenuItem("Schedule...");
                    schedule.setOnAction(event -> showScheduleDialog(task));
                    items.add(schedule);
                }
                if ("PENDING".equals(currentStatus)
                        || "IN_PROGRESS".equals(currentStatus)) {
                    for (String nextStatus : STATUSES) {
                        if (!nextStatus.equals(currentStatus)) {
                            MenuItem update = new MenuItem(
                                    "Mark " +
                                            StudyTasksSupport.displayStatus(
                                                    nextStatus
                                            ).toLowerCase()
                            );
                            update.setOnAction(event ->
                                    updateStatus(task, nextStatus)
                            );
                            items.add(update);
                        }
                    }
                }
                return items;
            }
        });
        actions.setPrefWidth(82);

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

    private Label emptyState(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("study-task-empty-state");
        return label;
    }

    private void loadTasks() {
        if (requestInProgress) {
            return;
        }
        setBusy(true);
        showStatusMessage("Loading study tasks...", false);
        apiService.getTasks().whenComplete((tasks, error) ->
                Platform.runLater(() -> {
                    setBusy(false);
                    if (error != null) {
                        taskTable.getItems().clear();
                        updateSummary(List.of());
                        taskTable.setPlaceholder(emptyState(
                                "Tasks could not be loaded. Select Refresh to try again."
                        ));
                        showStatusMessage(
                                "Could not load study tasks. " + message(error),
                                true
                        );
                        return;
                    }
                    taskTable.setPlaceholder(emptyState(
                            "No study tasks yet. Generate tasks from your active roadmap."
                    ));
                    List<StudyTask> uniqueTasks =
                            StudyTasksSupport.uniqueTasks(tasks);
                    taskTable.getItems().setAll(uniqueTasks);
                    updateSummary(uniqueTasks);
                    showStatusMessage(uniqueTasks.isEmpty()
                            ? "No study tasks are available yet."
                            : uniqueTasks.size() + " task(s) loaded.",
                            false);
                })
        );
    }

    private void generateTasks() {
        if (requestInProgress) {
            return;
        }
        generating = true;
        setBusy(true);
        showStatusMessage("Generating study tasks from your roadmap...", false);
        apiService.generateTasks().thenCompose(
                generated -> apiService.getTasks()
                        .thenApply(tasks -> new GeneratedTasks(generated, tasks))
        ).whenComplete((result, error) -> Platform.runLater(() -> {
            generating = false;
            setBusy(false);
            if (error != null) {
                showStatusMessage(
                        "Could not generate study tasks. " + message(error),
                        true
                );
                return;
            }
            List<StudyTask> uniqueTasks =
                    StudyTasksSupport.uniqueTasks(result.tasks());
            taskTable.getItems().setAll(uniqueTasks);
            updateSummary(uniqueTasks);
            showStatusMessage(
                    result.generated() + " task(s) generated; " +
                            uniqueTasks.size() + " total task(s).",
                    false
            );
            onTasksChanged.run();
        }));
    }

    private void updateStatus(StudyTask task, String status) {
        if (requestInProgress) {
            return;
        }
        setBusy(true);
        showStatusMessage("Updating task status...", false);
        apiService.updateStatus(task.taskId(), status)
                .whenComplete((ignored, error) -> Platform.runLater(() -> {
                    setBusy(false);
                    if (error != null) {
                        showStatusMessage(
                                "Could not update task status. " + message(error),
                                true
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
                : task.startTime().toString());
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
                start = LocalTime.parse(time.getText().trim());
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

    private void updateSummary(List<StudyTask> tasks) {
        StudyTasksSupport.Summary summary =
                StudyTasksSupport.calculateSummary(tasks);
        totalValue.setText(Integer.toString(summary.total()));
        completedValue.setText(Integer.toString(summary.completed()));
        pendingValue.setText(Integer.toString(summary.pending()));
        progressValue.setText(summary.progressPercent() + "%");
        progressIndicator.setProgress(summary.progressPercent() / 100.0);
    }

    private void setBusy(boolean busy) {
        requestInProgress = busy;
        refreshButton.setDisable(busy);
        generateButton.setDisable(busy);
        generateButton.setText(generating
                ? "Generating..."
                : "+ Generate Tasks");
        taskTable.refresh();
    }

    private void showStatusMessage(String message, boolean error) {
        statusLabel.setText(message);
        statusLabel.getStyleClass().remove("study-task-message-error");
        if (error) {
            statusLabel.getStyleClass().add("study-task-message-error");
        }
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
