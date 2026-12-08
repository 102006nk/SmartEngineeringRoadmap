package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.model.StudySchedule;
import com.smartengineering.desktop.service.StudyScheduleApiService;
import com.smartengineering.desktop.service.StudyScheduleApiService.ScheduleRequest;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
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
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.event.ActionEvent;

import java.io.IOException;
import java.net.ConnectException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.net.http.HttpTimeoutException;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

public class StudyScheduleView {

    private static final List<String> STATUSES = List.of(
            "PENDING",
            "IN_PROGRESS",
            "COMPLETED"
    );
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private final StudyScheduleApiService apiService;
    private final Runnable onSchedulesChanged;
    private final BorderPane root;
    private final TableView<StudySchedule> scheduleTable;
    private final DatePicker dateFilter;
    private final Button addButton;
    private final Button refreshButton;
    private final Label statusLabel;
    private final Label todayCount;
    private final Label upcomingCount;
    private final Label completedCount;
    private final Label pendingCount;

    private List<StudySchedule> schedules = List.of();
    private long dateFilterRequestVersion;

    public StudyScheduleView(AuthSession session) {
        this(session, () -> {
        });
    }

    public StudyScheduleView(
            AuthSession session,
            Runnable onSchedulesChanged) {
        apiService = new StudyScheduleApiService(session);
        this.onSchedulesChanged = java.util.Objects.requireNonNull(
                onSchedulesChanged,
                "onSchedulesChanged"
        );
        root = new BorderPane();
        root.getStyleClass().add("screen-root");

        scheduleTable = new TableView<>();
        dateFilter = new DatePicker();
        addButton = new Button("Add Schedule");
        refreshButton = new Button("Refresh");
        statusLabel = new Label("Loading study schedules...");
        todayCount = new Label("—");
        upcomingCount = new Label("—");
        completedCount = new Label("—");
        pendingCount = new Label("—");

        buildView();
        loadSchedules("Schedules loaded.");
    }

    public Parent getView() {
        return root;
    }

    private void buildView() {
        VBox content = new VBox(20);
        content.setPadding(new Insets(32));
        content.getStyleClass().add("page-content");

        Label heading = new Label("Study Schedule");
        heading.getStyleClass().add("page-title");

        Label description = new Label(
                "Plan study sessions, manage their status, and keep your " +
                        "learning on track."
        );
        description.setWrapText(true);
        description.getStyleClass().add("page-subtitle");

        GridPane overview = createOverview();

        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("body-muted");
        refreshButton.setOnAction(event -> loadSchedules(
                "Schedules refreshed."
        ));
        addButton.setOnAction(event -> showScheduleForm(null));

        dateFilter.setPromptText("Filter by date");
        dateFilter.setOnAction(event -> renderSchedules());
        Button todayButton = new Button("Today");
        todayButton.getStyleClass().add("secondary-button");
        todayButton.setOnAction(event ->
                dateFilter.setValue(LocalDate.now())
        );
        Button clearFilterButton = new Button("Show all");
        clearFilterButton.getStyleClass().add("secondary-button");
        clearFilterButton.setOnAction(event -> dateFilter.setValue(null));

        HBox controls = new HBox(
                10,
                statusLabel,
                dateFilter,
                todayButton,
                clearFilterButton,
                refreshButton,
                addButton
        );
        controls.setAlignment(Pos.CENTER_LEFT);
        controls.setPadding(new Insets(12));
        controls.getStyleClass().add("control-bar");
        addButton.getStyleClass().add("primary-button");
        refreshButton.getStyleClass().add("secondary-button");
        HBox.setHgrow(statusLabel, Priority.ALWAYS);

        configureTable();
        scheduleTable.setPlaceholder(
                new Label("No study schedules match this view.")
        );
        VBox.setVgrow(scheduleTable, Priority.ALWAYS);

        content.getChildren().addAll(
                heading,
                description,
                overview,
                controls,
                scheduleTable
        );
        root.setCenter(content);
    }

    private GridPane createOverview() {
        GridPane overview = new GridPane();
        overview.setHgap(14);
        overview.setVgap(14);
        overview.add(statCard("Today's sessions", todayCount), 0, 0);
        overview.add(statCard("Upcoming", upcomingCount), 1, 0);
        overview.add(statCard("Completed", completedCount), 2, 0);
        overview.add(statCard("Pending", pendingCount), 3, 0);
        for (int column = 0; column < 4; column++) {
            ColumnConstraints constraints = new ColumnConstraints();
            constraints.setPercentWidth(25);
            constraints.setHgrow(Priority.ALWAYS);
            overview.getColumnConstraints().add(constraints);
        }
        return overview;
    }

    private VBox statCard(String title, Label value) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(18));
        card.getStyleClass().add("surface-card");

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("stat-label");
        value.getStyleClass().add("stat-value");
        card.getChildren().addAll(titleLabel, value);
        return card;
    }

    private void configureTable() {
        TableColumn<StudySchedule, String> titleColumn =
                new TableColumn<>("Subject / task");
        titleColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().title())
        );
        titleColumn.setPrefWidth(160);

        TableColumn<StudySchedule, String> descriptionColumn =
                new TableColumn<>("Description");
        descriptionColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        displayOr(cell.getValue().description(), "—")
                )
        );
        descriptionColumn.setPrefWidth(210);

        TableColumn<StudySchedule, String> dateColumn =
                new TableColumn<>("Date");
        dateColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().studyDate().toString())
        );
        dateColumn.setPrefWidth(100);

        TableColumn<StudySchedule, String> startColumn =
                new TableColumn<>("Start");
        startColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        TIME_FORMAT.format(cell.getValue().startTime())
                )
        );
        startColumn.setPrefWidth(70);

        TableColumn<StudySchedule, String> endColumn =
                new TableColumn<>("End");
        endColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        TIME_FORMAT.format(cell.getValue().endTime())
                )
        );
        endColumn.setPrefWidth(70);

        TableColumn<StudySchedule, String> statusColumn =
                new TableColumn<>("Status");
        statusColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().status())
        );
        statusColumn.setCellFactory(column -> new TableCell<>() {
            private final ComboBox<String> statusBox = new ComboBox<>();

            {
                statusBox.getItems().setAll(STATUSES);
                statusBox.setMaxWidth(Double.MAX_VALUE);
                statusBox.setOnAction(event -> {
                    StudySchedule schedule = getTableRow().getItem();
                    String updatedStatus = statusBox.getValue();
                    if (schedule != null
                            && updatedStatus != null
                            && !updatedStatus.equals(schedule.status())) {
                        updateStatus(schedule, updatedStatus);
                    }
                });
            }

            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                } else {
                    statusBox.setValue(status);
                    statusBox.setDisable(isBusy());
                    setGraphic(statusBox);
                }
            }
        });
        statusColumn.setPrefWidth(135);

        TableColumn<StudySchedule, Void> actionsColumn =
                new TableColumn<>("Actions");
        actionsColumn.setCellFactory(column -> new TableCell<>() {
            private final Button editButton = new Button("Edit");
            private final Button deleteButton = new Button("Delete");
            private final HBox buttons = new HBox(6, editButton, deleteButton);

            {
                editButton.setOnAction(event -> {
                    StudySchedule schedule = getTableRow().getItem();
                    if (schedule != null) {
                        showScheduleForm(schedule);
                    }
                });
                deleteButton.setOnAction(event -> {
                    StudySchedule schedule = getTableRow().getItem();
                    if (schedule != null) {
                        confirmDelete(schedule);
                    }
                });
            }

            @Override
            protected void updateItem(Void value, boolean empty) {
                super.updateItem(value, empty);
                setGraphic(empty ? null : buttons);
                editButton.setDisable(isBusy());
                deleteButton.setDisable(isBusy());
            }
        });
        actionsColumn.setPrefWidth(125);

        scheduleTable.getColumns().setAll(List.of(
                titleColumn,
                descriptionColumn,
                dateColumn,
                startColumn,
                endColumn,
                statusColumn,
                actionsColumn
        ));
        scheduleTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );
    }

    private void loadSchedules(String successMessage) {
        setBusy(true);
        statusLabel.setText("Loading study schedules...");
        setStatusStyle(false);

        apiService.getSchedules().whenComplete((loaded, error) ->
                Platform.runLater(() -> {
                    setBusy(false);
                    if (error != null) {
                        statusLabel.setText(
                                "Could not load schedules. Check the backend " +
                                        "connection and try again. " +
                                        errorMessage(error)
                        );
                        setStatusStyle(true);
                        return;
                    }

                    schedules = loaded;
                    updateOverview();
                    renderSchedules();
                    if (dateFilter.getValue() == null) {
                        statusLabel.setText(
                                successMessage + " " + schedules.size() +
                                        " total schedule(s)."
                        );
                        setStatusStyle(false);
                    }
                })
        );
    }

    private void updateOverview() {
        LocalDate today = LocalDate.now();
        todayCount.setText(String.valueOf(schedules.stream()
                .filter(schedule -> schedule.studyDate().equals(today))
                .count()));
        upcomingCount.setText(String.valueOf(schedules.stream()
                .filter(schedule -> schedule.studyDate().isAfter(today))
                .count()));
        completedCount.setText(String.valueOf(schedules.stream()
                .filter(schedule -> "COMPLETED".equals(schedule.status()))
                .count()));
        pendingCount.setText(String.valueOf(schedules.stream()
                .filter(schedule -> "PENDING".equals(schedule.status()))
                .count()));
    }

    private void renderSchedules() {
        long requestVersion = ++dateFilterRequestVersion;
        LocalDate selectedDate = dateFilter.getValue();
        if (selectedDate == null) {
            scheduleTable.getItems().setAll(schedules);
            return;
        }
        statusLabel.setText("Loading schedules for " + selectedDate + "...");
        setStatusStyle(false);
        apiService.getSchedulesForDate(selectedDate)
                .whenComplete((filteredSchedules, error) ->
                        Platform.runLater(() -> {
                            if (requestVersion != dateFilterRequestVersion) {
                                return;
                            }
                            if (error != null) {
                                statusLabel.setText(
                                        "Could not filter schedules for " +
                                                selectedDate + ". " +
                                                errorMessage(error)
                                );
                                setStatusStyle(true);
                                return;
                            }

                            scheduleTable.getItems().setAll(filteredSchedules);
                            statusLabel.setText(
                                    "Schedules for " + selectedDate + ": " +
                                            filteredSchedules.size()
                            );
                            setStatusStyle(false);
                        })
                );
    }

    private void showScheduleForm(StudySchedule existing) {
        boolean editing = existing != null;
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Edit study schedule" : "Add study schedule");
        dialog.setHeaderText(editing
                ? "Update the study session details."
                : "Enter the details for your study session.");

        ButtonType saveButtonType = new ButtonType(
                editing ? "Save Changes" : "Add Schedule",
                ButtonBar.ButtonData.OK_DONE
        );
        dialog.getDialogPane().getButtonTypes().addAll(
                saveButtonType,
                ButtonType.CANCEL
        );

        TextField titleField = new TextField(
                editing ? existing.title() : ""
        );
        titleField.setPromptText("e.g. Calculus revision");

        TextArea descriptionField = new TextArea(
                editing ? displayOr(existing.description(), "") : ""
        );
        descriptionField.setPromptText("Optional notes");
        descriptionField.setPrefRowCount(3);
        descriptionField.setWrapText(true);

        DatePicker studyDateField = new DatePicker(
                editing ? existing.studyDate() : LocalDate.now()
        );
        TextField startTimeField = new TextField(
                editing ? TIME_FORMAT.format(existing.startTime()) : ""
        );
        startTimeField.setPromptText("09:00");
        TextField endTimeField = new TextField(
                editing ? TIME_FORMAT.format(existing.endTime()) : ""
        );
        endTimeField.setPromptText("10:00");

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(16, 0, 4, 0));
        form.addRow(0, new Label("Subject / task"), titleField);
        form.addRow(1, new Label("Description"), descriptionField);
        form.addRow(2, new Label("Study date"), studyDateField);
        form.addRow(3, new Label("Start time (HH:mm)"), startTimeField);
        form.addRow(4, new Label("End time (HH:mm)"), endTimeField);
        GridPane.setHgrow(titleField, Priority.ALWAYS);
        GridPane.setHgrow(descriptionField, Priority.ALWAYS);
        dialog.getDialogPane().setContent(form);

        Button saveButton = (Button) dialog.getDialogPane()
                .lookupButton(saveButtonType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            ScheduleRequest request;
            try {
                request = readRequest(
                        titleField.getText(),
                        descriptionField.getText(),
                        studyDateField.getValue(),
                        startTimeField.getText(),
                        endTimeField.getText()
                );
            } catch (IllegalArgumentException exception) {
                showMessage(
                        Alert.AlertType.WARNING,
                        "Check schedule details",
                        exception.getMessage()
                );
                return;
            }

            saveButton.setDisable(true);
            var saveOperation = editing
                    ? apiService.update(
                            existing.scheduleId(),
                            request
                    )
                    : apiService.create(request);
            saveOperation.whenComplete((saved, error) -> Platform.runLater(() -> {
                saveButton.setDisable(false);
                if (error != null) {
                    showMessage(
                            Alert.AlertType.ERROR,
                            "Could not save schedule",
                            errorMessage(error)
                    );
                    return;
                }
                dialog.setResult(saveButtonType);
                dialog.close();
                onSchedulesChanged.run();
                loadSchedules(editing
                        ? "Schedule updated."
                        : "Schedule added.");
            }));
        });
        dialog.show();
    }

    private ScheduleRequest readRequest(
            String title,
            String description,
            LocalDate studyDate,
            String startTime,
            String endTime) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "A subject or task title is required."
            );
        }
        if (title.trim().length() > 200) {
            throw new IllegalArgumentException(
                    "The title must be 200 characters or fewer."
            );
        }
        if (description != null && description.length() > 2000) {
            throw new IllegalArgumentException(
                    "The description must be 2,000 characters or fewer."
            );
        }
        if (studyDate == null) {
            throw new IllegalArgumentException("A study date is required.");
        }

        LocalTime parsedStart = parseTime(startTime, "start");
        LocalTime parsedEnd = parseTime(endTime, "end");
        if (!parsedEnd.isAfter(parsedStart)) {
            throw new IllegalArgumentException(
                    "End time must be later than start time."
            );
        }

        return new ScheduleRequest(
                title.trim(),
                description == null || description.isBlank()
                        ? null
                        : description.trim(),
                studyDate,
                parsedStart,
                parsedEnd
        );
    }

    private LocalTime parseTime(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "A " + label + " time is required."
            );
        }
        try {
            return LocalTime.parse(value.trim());
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "Enter the " + label + " time as HH:mm, for example 09:30."
            );
        }
    }

    private void confirmDelete(StudySchedule schedule) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Delete study schedule");
        confirmation.setHeaderText("Delete \"" + schedule.title() + "\"?");
        confirmation.setContentText(
                "This study schedule will be permanently removed."
        );
        confirmation.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {
                setBusy(true);
                apiService.delete(schedule.scheduleId())
                        .whenComplete((ignored, error) ->
                                Platform.runLater(() -> {
                                    setBusy(false);
                                    if (error != null) {
                                        showMessage(
                                                Alert.AlertType.ERROR,
                                                "Could not delete schedule",
                                                errorMessage(error)
                                        );
                                        return;
                                    }
                                    onSchedulesChanged.run();
                                    loadSchedules("Schedule deleted.");
                                })
                        );
            }
        });
    }

    private void updateStatus(
            StudySchedule schedule,
            String updatedStatus) {
        setBusy(true);
        apiService.updateStatus(
                        schedule.scheduleId(),
                        updatedStatus
                )
                .whenComplete((updated, error) -> Platform.runLater(() -> {
                    setBusy(false);
                    if (error != null) {
                        showMessage(
                                Alert.AlertType.ERROR,
                                "Could not update status",
                                errorMessage(error)
                        );
                        loadSchedules("Schedules refreshed.");
                        return;
                    }
                    onSchedulesChanged.run();
                    loadSchedules("Status updated.");
                }));
    }

    private void setBusy(boolean busy) {
        addButton.setDisable(busy);
        refreshButton.setDisable(busy);
        dateFilter.setDisable(busy);
        scheduleTable.setDisable(busy);
    }

    private boolean isBusy() {
        return addButton.isDisabled();
    }

    private void setStatusStyle(boolean isError) {
        statusLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: " + (isError ? "#DC2626" : "#64748B") + ";"
        );
    }

    private String errorMessage(Throwable error) {
        Throwable cause = error;
        while ((cause instanceof CompletionException
                || cause instanceof ExecutionException)
                && cause.getCause() != null) {
            cause = cause.getCause();
        }
        if (cause instanceof ConnectException
                || cause instanceof HttpTimeoutException) {
            return "Could not connect to the backend. Check that it is " +
                    "running and try again.";
        }
        String message = cause.getMessage();
        if (cause instanceof IOException
                && (message == null || message.isBlank())) {
            return "The backend request could not be completed. Please try again.";
        }
        return message == null || message.isBlank()
                ? "Please try again."
                : message;
    }

    private void showMessage(
            Alert.AlertType type,
            String title,
            String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private String displayOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
