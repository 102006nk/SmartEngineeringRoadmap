package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.model.StudySchedule;
import com.smartengineering.desktop.service.AiApiService;
import com.smartengineering.desktop.service.StudyScheduleApiService;
import com.smartengineering.desktop.service.StudyScheduleApiService.ScheduleRequest;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.io.IOException;
import java.net.ConnectException;
import java.net.http.HttpTimeoutException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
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
    private static final DateTimeFormatter SHORT_DATE_FORMAT =
            DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);

    private final StudyScheduleApiService apiService;
    private final AiApiService aiApi;
    private final Runnable onSchedulesChanged;
    private final VBox content;
    private final ScrollPane root;
    private final VBox scheduleRows = new VBox(10);
    private final Label weekTitle = new Label();
    private final Label weekDates = new Label();
    private final Label sessionCount = new Label();
    private final Label statusLabel = new Label("Loading study schedules...");
    private final Button addButton = new Button("＋ Add Task");
    private final Button rescheduleButton = new Button("↻ Reschedule");
    private final Button calendarButton = new Button("▦ View Calendar");
    private final Button refreshButton = new Button("Refresh");
    private final Button previousWeekButton = new Button("‹");
    private final Button nextWeekButton = new Button("›");

    private List<StudySchedule> schedules = List.of();
    private LocalDate weekStart = StudyScheduleSupport.weekStart(LocalDate.now());
    private boolean busy;
    private long loadRequestVersion;

    public StudyScheduleView(AuthSession session) {
        this(session, () -> {
        });
    }

    public StudyScheduleView(
            AuthSession session,
            Runnable onSchedulesChanged) {
        apiService = new StudyScheduleApiService(
                Objects.requireNonNull(session, "session")
        );
        aiApi = new AiApiService(session);
        this.onSchedulesChanged = Objects.requireNonNull(
                onSchedulesChanged,
                "onSchedulesChanged"
        );
        content = new VBox(20);
        content.getStyleClass().addAll(
                "page-content",
                "study-schedule-content"
        );
        content.setPadding(new Insets(26, 30, 30, 30));
        root = new ScrollPane(content);
        root.setFitToWidth(true);
        root.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        root.getStyleClass().addAll(
                "screen-root",
                "study-schedule-scroll"
        );

        buildView();
        loadSchedules("Schedule loaded.");
    }

    public Parent getView() {
        return root;
    }

    private void buildView() {
        Label heading = new Label("Study Schedule");
        heading.getStyleClass().add("page-title");
        Label description = new Label("Plan your study time efficiently.");
        description.getStyleClass().add("page-subtitle");
        VBox headingBlock = new VBox(5, heading, description);
        headingBlock.getStyleClass().add("study-schedule-heading");

        GridPane layout = new GridPane();
        layout.setHgap(18);
        layout.setVgap(18);
        ColumnConstraints scheduleColumn = new ColumnConstraints();
        scheduleColumn.setPercentWidth(68);
        scheduleColumn.setHgrow(Priority.ALWAYS);
        ColumnConstraints actionsColumn = new ColumnConstraints();
        actionsColumn.setPercentWidth(32);
        actionsColumn.setHgrow(Priority.ALWAYS);
        layout.getColumnConstraints().addAll(scheduleColumn, actionsColumn);

        VBox schedulePanel = createSchedulePanel();
        VBox sidePanel = new VBox(16, createQuickActions(), createStudyTip());
        sidePanel.setMaxWidth(Double.MAX_VALUE);
        layout.add(schedulePanel, 0, 0);
        layout.add(sidePanel, 1, 0);
        GridPane.setHgrow(schedulePanel, Priority.ALWAYS);
        GridPane.setHgrow(sidePanel, Priority.ALWAYS);
        content.widthProperty().addListener((observable, oldWidth, newWidth) ->
                setResponsiveColumns(
                        layout,
                        schedulePanel,
                        sidePanel,
                        newWidth.doubleValue()
                )
        );
        setResponsiveColumns(layout, schedulePanel, sidePanel, 1200);
        content.getChildren().addAll(headingBlock, layout);
    }

    private void setResponsiveColumns(
            GridPane layout,
            VBox schedulePanel,
            VBox sidePanel,
            double width) {
        boolean stack = width < 880;
        layout.getColumnConstraints().clear();
        ColumnConstraints first = new ColumnConstraints();
        first.setPercentWidth(stack ? 100 : 68);
        first.setHgrow(Priority.ALWAYS);
        first.setMinWidth(0);
        layout.getColumnConstraints().add(first);
        if (stack) {
            GridPane.setColumnIndex(sidePanel, 0);
            GridPane.setRowIndex(sidePanel, 1);
        } else {
            ColumnConstraints second = new ColumnConstraints();
            second.setPercentWidth(32);
            second.setHgrow(Priority.ALWAYS);
            second.setMinWidth(0);
            layout.getColumnConstraints().add(second);
            GridPane.setColumnIndex(sidePanel, 1);
            GridPane.setRowIndex(sidePanel, 0);
        }
        GridPane.setColumnIndex(schedulePanel, 0);
    }

    private VBox createSchedulePanel() {
        VBox panel = new VBox(14);
        panel.getStyleClass().addAll(
                "study-schedule-panel",
                "study-schedule-main-panel"
        );

        Label title = new Label("Your Schedule");
        title.getStyleClass().add("study-schedule-panel-title");
        weekTitle.getStyleClass().add("study-schedule-week-title");
        weekDates.getStyleClass().add("study-schedule-week-dates");

        previousWeekButton.getStyleClass().add("study-schedule-week-button");
        nextWeekButton.getStyleClass().add("study-schedule-week-button");
        previousWeekButton.setAccessibleText("Previous week");
        nextWeekButton.setAccessibleText("Next week");
        previousWeekButton.setOnAction(event -> changeWeek(-1));
        nextWeekButton.setOnAction(event -> changeWeek(1));

        Button thisWeekButton = new Button("This Week");
        thisWeekButton.getStyleClass().add("study-schedule-this-week-button");
        thisWeekButton.setOnAction(event -> {
            weekStart = StudyScheduleSupport.weekStart(LocalDate.now());
            renderWeek();
        });

        HBox weekNavigation = new HBox(
                7,
                previousWeekButton,
                weekTitle,
                nextWeekButton,
                thisWeekButton
        );
        weekNavigation.setAlignment(Pos.CENTER_RIGHT);

        VBox panelHeading = new VBox(4, title, weekDates);
        HBox header = new HBox(12, panelHeading, weekNavigation);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(panelHeading, Priority.ALWAYS);

        sessionCount.getStyleClass().add("study-schedule-session-count");
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("study-schedule-message");
        refreshButton.getStyleClass().add("study-schedule-refresh-button");
        refreshButton.setOnAction(event -> loadSchedules("Schedule refreshed."));
        HBox statusRow = new HBox(10, sessionCount, statusLabel, refreshButton);
        statusRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);

        scheduleRows.getStyleClass().add("study-schedule-rows");
        scheduleRows.setFillWidth(true);
        scheduleRows.getChildren().setAll(
                createEmptyState("Loading your study sessions...", false)
        );
        VBox.setVgrow(scheduleRows, Priority.ALWAYS);

        panel.getChildren().addAll(header, statusRow, scheduleRows);
        return panel;
    }

    private VBox createQuickActions() {
        VBox card = new VBox(12);
        card.getStyleClass().addAll(
                "study-schedule-panel",
                "study-schedule-actions-panel"
        );
        Label title = new Label("Quick Actions");
        title.getStyleClass().add("study-schedule-panel-title");

        addButton.getStyleClass().addAll(
                "primary-button",
                "study-schedule-action-button"
        );
        addButton.setMaxWidth(Double.MAX_VALUE);
        addButton.setOnAction(event -> showScheduleForm(null));

        rescheduleButton.getStyleClass().addAll(
                "secondary-button",
                "study-schedule-action-button"
        );
        rescheduleButton.setMaxWidth(Double.MAX_VALUE);
        rescheduleButton.setOnAction(event -> chooseScheduleToReschedule());

        calendarButton.getStyleClass().addAll(
                "secondary-button",
                "study-schedule-action-button"
        );
        calendarButton.setMaxWidth(Double.MAX_VALUE);
        calendarButton.setOnAction(event -> showCalendar());

        Button aiWeeklyPlanButton = new Button("AI Weekly Priorities");
        aiWeeklyPlanButton.getStyleClass().addAll(
                "secondary-button",
                "study-schedule-action-button"
        );
        aiWeeklyPlanButton.setMaxWidth(Double.MAX_VALUE);
        aiWeeklyPlanButton.setOnAction(event ->
                AiFeatureDialogs.showStudyPlanDialog(root, aiApi));

        card.getChildren().addAll(
                title,
                addButton,
                rescheduleButton,
                calendarButton,
                aiWeeklyPlanButton
        );
        return card;
    }

    private VBox createStudyTip() {
        VBox card = new VBox(8);
        card.getStyleClass().addAll(
                "study-schedule-panel",
                "study-schedule-tip-panel"
        );
        Label title = new Label("💡  Study Tip");
        title.getStyleClass().add("study-schedule-tip-title");
        Label tip = new Label(
                "Try a focused 25-minute study block, then take a short break."
        );
        tip.setWrapText(true);
        tip.getStyleClass().add("study-schedule-tip-copy");
        card.getChildren().addAll(title, tip);
        return card;
    }

    private void changeWeek(int numberOfWeeks) {
        weekStart = weekStart.plusWeeks(numberOfWeeks);
        renderWeek();
    }

    private void loadSchedules(String successMessage) {
        long requestVersion = ++loadRequestVersion;
        setBusy(true);
        statusLabel.setText("Loading study schedules...");
        setStatusStyle(false);
        apiService.getSchedules().whenComplete((loaded, error) ->
                Platform.runLater(() -> {
                    if (requestVersion != loadRequestVersion) {
                        return;
                    }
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
                    if (loaded == null
                            || loaded.stream().anyMatch(
                                    schedule -> !StudyScheduleSupport
                                            .isDisplayable(schedule))) {
                        statusLabel.setText(
                                "The schedule response contained incomplete " +
                                        "or unsupported records. Refresh to try again."
                        );
                        setStatusStyle(true);
                        return;
                    }

                    schedules = List.copyOf(loaded);
                    renderWeek();
                    statusLabel.setText(successMessage);
                    setStatusStyle(false);
                })
        );
    }

    private void renderWeek() {
        updateWeekLabels();
        rescheduleButton.setDisable(busy || schedules.isEmpty());
        List<StudySchedule> weekSchedules =
                StudyScheduleSupport.forWeek(schedules, weekStart);
        sessionCount.setText(
                weekSchedules.size() + (
                        weekSchedules.size() == 1
                                ? " session"
                                : " sessions"
                )
        );

        if (weekSchedules.isEmpty()) {
            String message = schedules.isEmpty()
                    ? "No schedules yet. Add a study session to plan your time."
                    : "No sessions planned for this week.";
            scheduleRows.getChildren().setAll(
                    createEmptyState(message, true)
            );
            return;
        }

        scheduleRows.getChildren().setAll(
                weekSchedules.stream()
                        .map(this::createScheduleRow)
                        .toList()
        );
    }

    private void updateWeekLabels() {
        LocalDate currentWeekStart =
                StudyScheduleSupport.weekStart(LocalDate.now());
        weekTitle.setText(weekStart.equals(currentWeekStart)
                ? "This Week"
                : "Week of " + SHORT_DATE_FORMAT.format(weekStart));
        LocalDate weekEnd = weekStart.plusDays(6);
        weekDates.setText(
                SHORT_DATE_FORMAT.format(weekStart) + " – " +
                        SHORT_DATE_FORMAT.format(weekEnd) + ", " +
                        weekEnd.getYear()
        );
    }

    private HBox createScheduleRow(StudySchedule schedule) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("study-schedule-row");

        Label weekday = new Label(schedule.studyDate()
                .getDayOfWeek()
                .getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                .toUpperCase(Locale.ENGLISH));
        weekday.getStyleClass().add("study-schedule-day-name");
        Label date = new Label(String.valueOf(schedule.studyDate().getDayOfMonth()));
        date.getStyleClass().add("study-schedule-day-number");
        VBox dateTile = new VBox(1, weekday, date);
        dateTile.setAlignment(Pos.CENTER);
        dateTile.getStyleClass().add("study-schedule-date-tile");

        Label title = new Label(schedule.title());
        title.setWrapText(true);
        title.getStyleClass().add("study-schedule-session-title");
        Label description = new Label(
                displayOr(schedule.description(), "Study session")
        );
        description.setWrapText(true);
        description.getStyleClass().add("study-schedule-session-description");
        VBox details = new VBox(4, title, description);
        details.setMinWidth(90);
        HBox.setHgrow(details, Priority.ALWAYS);

        String timeRange = TIME_FORMAT.format(schedule.startTime()) +
                " – " + TIME_FORMAT.format(schedule.endTime());
        Label time = new Label(timeRange);
        time.getStyleClass().add("study-schedule-time");
        Label duration = new Label(StudyScheduleSupport.durationText(
                schedule.startTime(),
                schedule.endTime()
        ));
        duration.getStyleClass().add("study-schedule-duration");
        VBox durationBlock = new VBox(4, time, duration);
        durationBlock.setMinWidth(92);

        ComboBox<String> statusBox = createStatusSelector(schedule);
        Button editButton = new Button("Edit");
        editButton.getStyleClass().add("study-schedule-row-button");
        editButton.setOnAction(event -> showScheduleForm(schedule));
        Button deleteButton = new Button("Delete");
        deleteButton.getStyleClass().addAll(
                "study-schedule-row-button",
                "study-schedule-delete-button"
        );
        deleteButton.setOnAction(event -> confirmDelete(schedule));
        HBox rowActions = new HBox(5, editButton, deleteButton);
        rowActions.setAlignment(Pos.CENTER_RIGHT);

        row.getChildren().addAll(
                dateTile,
                details,
                durationBlock,
                statusBox,
                rowActions
        );
        return row;
    }

    private ComboBox<String> createStatusSelector(StudySchedule schedule) {
        ComboBox<String> statusBox = new ComboBox<>();
        statusBox.getItems().setAll(STATUSES);
        statusBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(String status) {
                return StudyScheduleSupport.statusLabel(status);
            }

            @Override
            public String fromString(String label) {
                return STATUSES.stream()
                        .filter(status -> StudyScheduleSupport
                                .statusLabel(status)
                                .equals(label))
                        .findFirst()
                        .orElse(null);
            }
        });
        statusBox.setValue(schedule.status());
        statusBox.setMaxWidth(125);
        statusBox.getStyleClass().addAll(
                "study-schedule-status",
                "study-schedule-status-" +
                        schedule.status().toLowerCase(Locale.ROOT)
        );
        statusBox.setOnAction(event -> {
            String selectedStatus = statusBox.getValue();
            if (selectedStatus != null
                    && !selectedStatus.equals(schedule.status())
                    && !busy) {
                updateStatus(schedule, selectedStatus);
            }
        });
        statusBox.setDisable(busy);
        return statusBox;
    }

    private VBox createEmptyState(String message, boolean showAddAction) {
        Label text = new Label(message);
        text.setWrapText(true);
        text.getStyleClass().add("study-schedule-empty-copy");
        VBox empty = new VBox(10, text);
        empty.setAlignment(Pos.CENTER);
        empty.setPadding(new Insets(28, 16, 28, 16));
        empty.getStyleClass().add("study-schedule-empty-state");
        if (showAddAction) {
            Button createButton = new Button("＋ Add Task");
            createButton.getStyleClass().addAll(
                    "primary-button",
                    "study-schedule-empty-button"
            );
            createButton.setOnAction(event -> showScheduleForm(null));
            empty.getChildren().add(createButton);
        }
        return empty;
    }

    private void chooseScheduleToReschedule() {
        if (schedules.isEmpty()) {
            showMessage(
                    Alert.AlertType.INFORMATION,
                    "No schedules to reschedule",
                    "Add a study session first."
            );
            return;
        }

        List<ScheduleChoice> choices = schedules.stream()
                .sorted((first, second) -> {
                    int dateComparison = first.studyDate()
                            .compareTo(second.studyDate());
                    return dateComparison != 0
                            ? dateComparison
                            : first.startTime().compareTo(second.startTime());
                })
                .map(ScheduleChoice::new)
                .toList();
        ChoiceDialog<ScheduleChoice> dialog = new ChoiceDialog<>(
                choices.get(0),
                choices
        );
        dialog.setTitle("Reschedule a session");
        dialog.setHeaderText("Choose the session you want to move.");
        dialog.setContentText("Study session:");
        dialog.getDialogPane().setMinWidth(430);
        dialog.showAndWait().ifPresent(choice ->
                showScheduleForm(choice.schedule())
        );
    }

    private void showCalendar() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Study calendar");
        dialog.setHeaderText(weekTitle.getText() + " · " + weekDates.getText());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox days = new VBox(8);
        for (int dayOffset = 0; dayOffset < 7; dayOffset++) {
            LocalDate date = weekStart.plusDays(dayOffset);
            VBox day = new VBox(7);
            day.getStyleClass().add("study-schedule-calendar-day");
            Label dayHeading = new Label(
                    StudyScheduleSupport.dayDateText(date)
            );
            dayHeading.getStyleClass().add("study-schedule-calendar-heading");
            day.getChildren().add(dayHeading);

            List<StudySchedule> daySchedules =
                    StudyScheduleSupport.forDay(schedules, date);
            if (daySchedules.isEmpty()) {
                Label none = new Label("No sessions planned.");
                none.getStyleClass().add("study-schedule-calendar-empty");
                day.getChildren().add(none);
            } else {
                for (StudySchedule schedule : daySchedules) {
                    Label entry = new Label(
                            TIME_FORMAT.format(schedule.startTime()) +
                                    "–" +
                                    TIME_FORMAT.format(schedule.endTime()) +
                                    "  ·  " + schedule.title() +
                                    "  ·  " +
                                    StudyScheduleSupport.statusLabel(
                                            schedule.status()
                                    )
                    );
                    entry.setWrapText(true);
                    entry.getStyleClass().add(
                            "study-schedule-calendar-entry"
                    );
                    day.getChildren().add(entry);
                }
            }
            days.getChildren().add(day);
        }

        ScrollPane scrollPane = new ScrollPane(days);
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefViewportHeight(470);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        dialog.getDialogPane().setContent(scrollPane);
        dialog.getDialogPane().setMinWidth(500);
        dialog.showAndWait();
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
        form.addRow(0, new javafx.scene.control.Label("Subject / task"), titleField);
        form.addRow(1, new javafx.scene.control.Label("Description"), descriptionField);
        form.addRow(2, new javafx.scene.control.Label("Study date"), studyDateField);
        form.addRow(3, new javafx.scene.control.Label("Start time (HH:mm)"), startTimeField);
        form.addRow(4, new javafx.scene.control.Label("End time (HH:mm)"), endTimeField);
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
                    ? apiService.update(existing.scheduleId(), request)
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
        apiService.updateStatus(schedule.scheduleId(), updatedStatus)
                .whenComplete((updated, error) -> Platform.runLater(() -> {
                    setBusy(false);
                    if (error != null) {
                        renderWeek();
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
        this.busy = busy;
        addButton.setDisable(busy);
        rescheduleButton.setDisable(busy || schedules.isEmpty());
        calendarButton.setDisable(busy);
        refreshButton.setDisable(busy);
        scheduleRows.setDisable(busy);
    }

    private void setStatusStyle(boolean isError) {
        statusLabel.getStyleClass().removeAll(
                "study-schedule-message-error"
        );
        if (isError) {
            statusLabel.getStyleClass().add(
                    "study-schedule-message-error"
            );
        }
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

    private record ScheduleChoice(StudySchedule schedule) {
        @Override
        public String toString() {
            return schedule.title() + " · " +
                    StudyScheduleSupport.dayDateText(schedule.studyDate()) +
                    " · " +
                    TIME_FORMAT.format(schedule.startTime());
        }
    }
}
