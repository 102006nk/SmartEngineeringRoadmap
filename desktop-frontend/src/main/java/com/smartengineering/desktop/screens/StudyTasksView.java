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
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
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
        VBox content = new VBox(17);
        content.setPadding(new Insets(22, 24, 24, 24));
        content.getStyleClass().addAll("page-content", "study-tasks-content");

        Label heading = new Label("Study Tasks");
        heading.getStyleClass().add("page-title");
        Label description = new Label(
                "Manage your active roadmap tasks, schedule pending tasks, " +
                        "and track completion status."
        );
        description.setWrapText(true);
        description.getStyleClass().add("page-subtitle");

        Label headingIcon = new Label("☑");
        headingIcon.getStyleClass().add("study-task-heading-icon");
        VBox headingBlock = new VBox(4, heading, description);
        HBox headingRow = new HBox(14, headingIcon, headingBlock);
        headingRow.setAlignment(Pos.CENTER_LEFT);
        VBox.setVgrow(headingBlock, Priority.ALWAYS);
        generateButton.getStyleClass().addAll(
                "primary-button",
                "study-task-generate-button"
        );
        generateButton.setText("+ Add Task");
        generateButton.setTooltip(new Tooltip(
                "Generate tasks from your active learning roadmap"
        ));
        generateButton.setOnAction(event -> generateTasks());

        FlowPane summaryCards = createSummaryCards();
        configureTable();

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
        Button yourTasksButton = new Button("▤  Your Tasks");
        yourTasksButton.getStyleClass().addAll(
                "study-task-toolbar-button",
                "study-task-toolbar-selected"
        );
        yourTasksButton.setOnAction(event -> loadTasks());
        Button aiStudyPlanButton = new Button("AI Study Plan");
        aiStudyPlanButton.getStyleClass().addAll(
                "secondary-button",
                "study-task-toolbar-button"
        );
        aiStudyPlanButton.setOnAction(event ->
                AiFeatureDialogs.showStudyPlanDialog(root, aiApi));
        HBox toolbar = new HBox(
                9,
                yourTasksButton,
                aiStudyPlanButton,
                refreshButton,
                createSpacer(),
                generateButton
        );
        toolbar.setAlignment(Pos.CENTER_LEFT);

        VBox tablePanel = new VBox(9, statusLabel, taskTable);
        tablePanel.setPadding(new Insets(14, 14, 12, 14));
        tablePanel.getStyleClass().add("study-task-table-panel");
        VBox.setVgrow(taskTable, Priority.ALWAYS);

        content.getChildren().addAll(
                headingRow,
                summaryCards,
                toolbar,
                tablePanel
        );
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("study-tasks-scroll");
        Region topWave = new Region();
        topWave.getStyleClass().add("study-task-wave-top");
        topWave.setMouseTransparent(true);
        Region bottomWave = new Region();
        bottomWave.getStyleClass().add("study-task-wave-bottom");
        bottomWave.setMouseTransparent(true);
        StackPane backdrop = new StackPane(topWave, bottomWave, scrollPane);
        StackPane.setAlignment(topWave, Pos.TOP_RIGHT);
        StackPane.setAlignment(bottomWave, Pos.BOTTOM_LEFT);
        root.setCenter(backdrop);
    }

    private FlowPane createSummaryCards() {
        FlowPane cards = new FlowPane();
        cards.setHgap(12);
        cards.setVgap(12);
        cards.getStyleClass().add("study-task-summary-grid");
        cards.getChildren().addAll(
                createStatCard("Total Tasks", totalValue, "▧", "blue"),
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
        iconLabel.getStyleClass().addAll(
                "study-task-stat-icon",
                "study-task-stat-icon-" + accent
        );
        VBox text = new VBox(4);
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("study-task-stat-title");
        value.getStyleClass().add("study-task-stat-value");
        text.getChildren().addAll(titleLabel, value);

        HBox card = new HBox(12, iconLabel, text);
        configureStatCard(card, accent);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPrefWidth(174);
        return card;
    }

    private HBox createProgressCard() {
        Label title = new Label("Progress");
        title.getStyleClass().add("study-task-stat-title");
        progressValue.getStyleClass().add("study-task-stat-value");
        Label icon = new Label("▥");
        icon.getStyleClass().addAll(
                "study-task-stat-icon",
                "study-task-stat-icon-purple"
        );
        VBox text = new VBox(4, title, progressValue);
        HBox card = new HBox(12, icon, text);
        card.setAlignment(Pos.CENTER_LEFT);
        configureStatCard(card, "neutral");
        card.setPrefWidth(174);
        return card;
    }

    private void configureStatCard(HBox card, String accent) {
        card.getStyleClass().addAll(
                "study-task-stat-card",
                "study-task-stat-" + accent
        );
        card.setMinWidth(150);
        card.setMaxWidth(Double.MAX_VALUE);
    }

    private Region createSpacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    private void configureTable() {
        taskTable.getStyleClass().add("study-task-table");
        taskTable.setFixedCellSize(54);
        taskTable.setPlaceholder(emptyState(
                "No study tasks yet. Generate tasks from your active roadmap."
        ));

        TableColumn<StudyTask, String> title = new TableColumn<>("Task");
        title.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().taskTitle())
        );
        title.setCellFactory(column -> new TableCell<>() {
            private final Label icon = new Label("▤");
            private final Label taskTitle = new Label();
            private final HBox row = new HBox(10, icon, taskTitle);

            {
                icon.getStyleClass().add("study-task-row-icon");
                taskTitle.getStyleClass().add("study-task-row-title");
                taskTitle.setMaxWidth(Double.MAX_VALUE);
                taskTitle.setTextOverrun(
                        javafx.scene.control.OverrunStyle.ELLIPSIS
                );
                HBox.setHgrow(taskTitle, Priority.ALWAYS);
                row.setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setGraphic(null);
                    setTooltip(null);
                    return;
                }
                taskTitle.setText(value);
                setGraphic(row);
                setTooltip(new Tooltip(value));
            }
        });
        title.setPrefWidth(178);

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
        due.setCellFactory(column -> new TableCell<>() {
            private final Label icon = new Label("▦");
            private final Label dueDate = new Label();
            private final HBox row = new HBox(7, icon, dueDate);

            {
                icon.getStyleClass().add("study-task-calendar-icon");
                dueDate.getStyleClass().add("study-task-due-date");
                row.setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setGraphic(null);
                    return;
                }
                dueDate.setText(value);
                setGraphic(row);
            }
        });
        due.setPrefWidth(158);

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
            private final MenuButton menu = new MenuButton("⌄");
            private final Button startButton = new Button("▶");
            private final HBox controls = new HBox(5, startButton, menu);

            {
                menu.getStyleClass().add("study-task-action-menu");
                startButton.getStyleClass().add("study-task-play-button");
                controls.setAlignment(Pos.CENTER_RIGHT);
                startButton.setOnAction(event -> {
                    StudyTask task = getTableRow().getItem();
                    if (task != null) {
                        updateStatus(task, "IN_PROGRESS");
                    }
                });
            }

            @Override
            protected void updateItem(Void value, boolean empty) {
                super.updateItem(value, empty);
                StudyTask task = empty ? null : getTableRow().getItem();
                menu.getItems().setAll(actionItems(task));
                menu.setDisable(requestInProgress || menu.getItems().isEmpty());
                boolean canStart = task != null
                        && "PENDING".equals(
                                StudyTasksSupport.normalizedStatus(task.status())
                        );
                startButton.setDisable(requestInProgress || !canStart);
                startButton.setTooltip(new Tooltip(canStart
                        ? "Start this task"
                        : "Task is not pending"));
                setGraphic(task == null ? null : controls);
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
        actions.setPrefWidth(96);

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
    }

    private void setBusy(boolean busy) {
        requestInProgress = busy;
        refreshButton.setDisable(busy);
        generateButton.setDisable(busy);
        generateButton.setText(generating ? "Generating..." : "+ Add Task");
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
