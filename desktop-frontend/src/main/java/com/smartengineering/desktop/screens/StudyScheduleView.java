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
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.Separator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Window;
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
import java.util.Optional;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

public class StudyScheduleView {

    private static final List<String> STATUSES = List.of(
            "PENDING",
            "IN_PROGRESS",
            "COMPLETED"
    );
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("H:mm");
    private static final DateTimeFormatter CALENDAR_TIME_FORMAT =
            DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_DATE_FORMAT =
            DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);

    private final StudyScheduleApiService apiService;
    private final AiApiService aiApi;
    private final Runnable onSchedulesChanged;
    private final Runnable onViewRoadmap;
    private final Runnable onTrackProgress;
    private final VBox content;
    private final ScrollPane root;
    private final VBox scheduleRows = new VBox(10);
    private final HBox weekDayCards = new HBox(8);
    private final Label weekTitle = new Label();
    private final Label weekDates = new Label();
    private final Label sessionCount = new Label();
    private final Label statusLabel = new Label("Loading study schedules...");
    private final Button addButton = new Button("＋ Add Task");
    private final Button addScheduleButton = new Button("＋ Add Schedule");
    private final Button rescheduleButton = new Button("↻ Reschedule");
    private final Button calendarButton = new Button("▦ View Calendar");
    private final Button refreshButton = new Button("Refresh");
    private final Button previousWeekButton = new Button("‹");
    private final Button nextWeekButton = new Button("›");

    private List<StudySchedule> schedules = List.of();
    private LocalDate weekStart = StudyScheduleSupport.weekStart(LocalDate.now());
    private LocalDate selectedDay = LocalDate.now();
    private boolean busy;
    private long loadRequestVersion;

    public StudyScheduleView(AuthSession session) {
        this(session, () -> {
        }, null, null);
    }

    public StudyScheduleView(
            AuthSession session,
            Runnable onSchedulesChanged) {
        this(session, onSchedulesChanged, null, null);
    }

    public StudyScheduleView(
            AuthSession session,
            Runnable onSchedulesChanged,
            Runnable onViewRoadmap,
            Runnable onTrackProgress) {
        apiService = new StudyScheduleApiService(
                Objects.requireNonNull(session, "session")
        );
        aiApi = new AiApiService(session);
        this.onSchedulesChanged = Objects.requireNonNull(
                onSchedulesChanged,
                "onSchedulesChanged"
        );
        this.onViewRoadmap = onViewRoadmap;
        this.onTrackProgress = onTrackProgress;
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
        Label description = new Label(
                "Plan, track and stay consistent with your learning goals."
        );
        description.getStyleClass().add("page-subtitle");
        VBox headingBlock = new VBox(5, heading, description);
        headingBlock.getStyleClass().add("study-schedule-heading");
        Label headingIcon = new Label("▦");
        headingIcon.getStyleClass().add("study-schedule-page-icon");
        HBox pageHeader = new HBox(14, headingIcon, headingBlock);
        pageHeader.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(headingBlock, Priority.ALWAYS);

        addScheduleButton.getStyleClass().addAll(
                "primary-button",
                "study-schedule-add-button"
        );
        addScheduleButton.setOnAction(event -> showScheduleForm(null));
        pageHeader.getChildren().add(addScheduleButton);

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
        VBox sidePanel = new VBox(
                14,
                createQuickActions(),
                createStudyTip(),
                createMotivationCard()
        );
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
        content.getChildren().addAll(pageHeader, layout);
    }

    private void setResponsiveColumns(
            GridPane layout,
            VBox schedulePanel,
            VBox sidePanel,
            double width) {
        boolean stack = width < 760;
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
            selectedDay = LocalDate.now();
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
        weekDayCards.getStyleClass().add("study-schedule-week-days");
        weekDayCards.setAlignment(Pos.CENTER_LEFT);
        VBox.setVgrow(scheduleRows, Priority.ALWAYS);

        panel.getChildren().addAll(header, weekDayCards, statusRow, scheduleRows);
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

        Button aiWeeklyPlanButton = new Button("Generate Study Plan with AI");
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
        if (onViewRoadmap != null) {
            Button roadmapButton = new Button("View Learning Roadmap");
            roadmapButton.getStyleClass().addAll(
                    "secondary-button",
                    "study-schedule-action-button"
            );
            roadmapButton.setMaxWidth(Double.MAX_VALUE);
            roadmapButton.setOnAction(event -> onViewRoadmap.run());
            card.getChildren().add(roadmapButton);
        }
        if (onTrackProgress != null) {
            Button progressButton = new Button("Track Progress");
            progressButton.getStyleClass().addAll(
                    "secondary-button",
                    "study-schedule-action-button"
            );
            progressButton.setMaxWidth(Double.MAX_VALUE);
            progressButton.setOnAction(event -> onTrackProgress.run());
            card.getChildren().add(progressButton);
        }
        return card;
    }

    private VBox createStudyTip() {
        VBox card = new VBox(10);
        card.getStyleClass().addAll(
                "study-schedule-panel",
                "study-schedule-tip-panel"
        );
        Label title = new Label("💡  Study Tips");
        title.getStyleClass().add("study-schedule-tip-title");
        card.getChildren().addAll(
                title,
                createTipRow("Break large topics into short focused sessions."),
                createTipRow("Take a brief rest between study blocks."),
                createTipRow("Review your notes at the end of each session.")
        );
        return card;
    }

    private HBox createTipRow(String text) {
        Label check = new Label("✓");
        check.getStyleClass().add("study-schedule-tip-check");
        Label tip = new Label(text);
        tip.setWrapText(true);
        tip.getStyleClass().add("study-schedule-tip-copy");
        HBox row = new HBox(8, check, tip);
        row.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(tip, Priority.ALWAYS);
        return row;
    }

    private VBox createMotivationCard() {
        Label rocket = new Label("🚀");
        rocket.getStyleClass().add("study-schedule-motivation-icon");
        Label title = new Label("Small steps add up");
        title.getStyleClass().add("study-schedule-motivation-title");
        Label note = new Label(
                "A little focused study each day moves you closer to your goals."
        );
        note.setWrapText(true);
        note.getStyleClass().add("study-schedule-motivation-copy");
        VBox card = new VBox(8, rocket, title, note);
        card.getStyleClass().add("study-schedule-motivation-card");
        return card;
    }

    private void changeWeek(int numberOfWeeks) {
        weekStart = weekStart.plusWeeks(numberOfWeeks);
        selectedDay = weekStart;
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
        if (selectedDay.isBefore(weekStart)
                || selectedDay.isAfter(weekStart.plusDays(6))) {
            selectedDay = weekSchedules.isEmpty()
                    ? weekStart
                    : weekSchedules.get(0).studyDate();
        }
        renderWeekDayCards(weekSchedules);
        sessionCount.setText(
                weekSchedules.size() + (
                        weekSchedules.size() == 1
                                ? " session"
                                : " sessions"
                ) + " this week"
        );

        if (weekSchedules.isEmpty()) {
            scheduleRows.getChildren().setAll(
                    createEmptyState(
                            "No Schedule for This Week",
                            "Add a study session to make a plan for your learning goals.",
                            true
                    )
            );
            return;
        }

        scheduleRows.getChildren().setAll(
                weekSchedules.stream()
                        .map(this::createScheduleRow)
                        .toList()
        );
    }

    private void renderWeekDayCards(List<StudySchedule> weekSchedules) {
        weekDayCards.getChildren().clear();
        for (int dayOffset = 0; dayOffset < 7; dayOffset++) {
            LocalDate date = weekStart.plusDays(dayOffset);
            int scheduledCount = StudyScheduleSupport.forDay(
                    weekSchedules,
                    date
            ).size();
            Label dayName = new Label(
                    date.getDayOfWeek()
                            .getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
            );
            dayName.getStyleClass().add("study-schedule-day-card-name");
            Label dayNumber = new Label(Integer.toString(date.getDayOfMonth()));
            dayNumber.getStyleClass().add("study-schedule-day-card-number");
            Label indicator = new Label(scheduledCount == 0
                    ? "No sessions"
                    : scheduledCount + (
                            scheduledCount == 1
                                    ? " session"
                                    : " sessions"
                    ));
            indicator.getStyleClass().add("study-schedule-day-card-count");
            VBox dayCard = new VBox(4, dayName, dayNumber, indicator);
            dayCard.setAlignment(Pos.CENTER);
            dayCard.setMaxWidth(Double.MAX_VALUE);
            dayCard.setMinWidth(0);
            dayCard.getStyleClass().add("study-schedule-day-card");
            if (date.equals(selectedDay)) {
                dayCard.getStyleClass().add("study-schedule-day-card-selected");
            }
            HBox.setHgrow(dayCard, Priority.ALWAYS);
            weekDayCards.getChildren().add(dayCard);
        }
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
        return createEmptyState(null, message, showAddAction);
    }

    private VBox createEmptyState(
            String heading,
            String message,
            boolean showAddAction) {
        Label illustration = new Label("📚");
        illustration.getStyleClass().add("study-schedule-empty-icon");
        VBox empty = new VBox(10);
        empty.setAlignment(Pos.CENTER);
        empty.setPadding(new Insets(28, 16, 28, 16));
        empty.getStyleClass().add("study-schedule-empty-state");
        empty.getChildren().add(illustration);
        if (heading != null && !heading.isBlank()) {
            Label title = new Label(heading);
            title.getStyleClass().add("study-schedule-empty-title");
            empty.getChildren().add(title);
        }
        Label text = new Label(message);
        text.setWrapText(true);
        text.getStyleClass().add("study-schedule-empty-copy");
        empty.getChildren().add(text);
        if (showAddAction) {
            Button createButton = new Button("＋ Add Your First Schedule");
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

        Dialog<Optional<StudySchedule>> dialog = new Dialog<>();
        dialog.setTitle("Reschedule a Session");
        Window ownerWindow = root.getScene() == null
                ? null
                : root.getScene().getWindow();
        if (ownerWindow != null) {
            dialog.initOwner(ownerWindow);
        }
        List<Screen> ownerScreens = ownerWindow == null
                ? List.of()
                : Screen.getScreensForRectangle(
                        ownerWindow.getX(),
                        ownerWindow.getY(),
                        ownerWindow.getWidth(),
                        ownerWindow.getHeight()
                );
        Rectangle2D visualBounds = ownerScreens.isEmpty()
                ? Screen.getPrimary().getVisualBounds()
                : ownerScreens.get(0).getVisualBounds();
        double dialogWidth = Math.min(560, Math.max(440, visualBounds.getWidth() - 80));
        double dialogHeight = Math.min(290, Math.max(230, visualBounds.getHeight() - 120));

        ComboBox<StudySchedule> sessionSelector =
                buildRescheduleSessionSelector(schedules);
        Button cancelButton = createRescheduleCancelButton(dialog);
        Button rescheduleButton =
                createRescheduleConfirmButton(dialog, sessionSelector);

        dialog.getDialogPane().getStyleClass()
                .add("study-schedule-reschedule-dialog");
        dialog.getDialogPane().getButtonTypes().clear();
        dialog.getDialogPane().setHeaderText(null);
        dialog.getDialogPane().setPrefSize(dialogWidth, dialogHeight);
        dialog.getDialogPane().setMinSize(
                Math.min(420, dialogWidth),
                Math.min(220, dialogHeight)
        );
        if (root.getScene() != null) {
            dialog.getDialogPane().getStylesheets()
                    .setAll(root.getScene().getStylesheets());
            if (root.getScene().getRoot().getStyleClass()
                    .contains("app-theme-dark")) {
                dialog.getDialogPane().getStyleClass().add("app-theme-dark");
            }
        }
        dialog.setResizable(true);
        dialog.getDialogPane().setContent(
                buildRescheduleDialogLayout(
                        dialog,
                        sessionSelector,
                        cancelButton,
                        rescheduleButton
                )
        );
        installRescheduleEscapeHandler(dialog);
        dialog.showAndWait()
                .flatMap(selection -> selection)
                .ifPresent(this::showScheduleForm);
    }

    static ComboBox<StudySchedule> buildRescheduleSessionSelector(
            List<StudySchedule> schedules) {
        List<StudySchedule> choices = schedules.stream()
                .sorted((first, second) -> {
                    int dateComparison = first.studyDate()
                            .compareTo(second.studyDate());
                    return dateComparison != 0
                            ? dateComparison
                            : first.startTime().compareTo(second.startTime());
                })
                .toList();
        ComboBox<StudySchedule> selector = new ComboBox<>();
        selector.getItems().setAll(choices);
        selector.setMaxWidth(Double.MAX_VALUE);
        selector.getStyleClass().add("study-schedule-reschedule-select");
        selector.setAccessibleText("Study session to reschedule");
        selector.setButtonCell(new ScheduleChoiceCell());
        selector.setCellFactory(list -> new ScheduleChoiceCell());
        if (!choices.isEmpty()) {
            selector.getSelectionModel().selectFirst();
        }
        return selector;
    }

    private static String formatScheduleChoice(StudySchedule schedule) {
        return schedule.title() + " · " +
                StudyScheduleSupport.dayDateText(schedule.studyDate()) +
                " · " + TIME_FORMAT.format(schedule.startTime());
    }

    private static class ScheduleChoiceCell extends ListCell<StudySchedule> {
        @Override
        protected void updateItem(StudySchedule schedule, boolean empty) {
            super.updateItem(schedule, empty);
            setText(empty || schedule == null
                    ? null
                    : formatScheduleChoice(schedule));
        }
    }

    static VBox buildRescheduleDialogLayout(
            Dialog<Optional<StudySchedule>> dialog,
            ComboBox<StudySchedule> selector,
            Button cancelButton,
            Button rescheduleButton) {
        StackPane icon = new StackPane(new Label("↻"));
        icon.getStyleClass().add("study-schedule-reschedule-icon");
        icon.getChildren().get(0).getStyleClass()
                .add("study-schedule-reschedule-icon-glyph");

        Label title = new Label("Reschedule a Session");
        title.getStyleClass().add("study-schedule-reschedule-title");
        Label subtitle = new Label(
                "Choose the study session you want to move."
        );
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("study-schedule-reschedule-subtitle");
        VBox copy = new VBox(4, title, subtitle);
        HBox.setHgrow(copy, Priority.ALWAYS);

        HBox header = new HBox(
                13,
                icon,
                copy,
                createRescheduleHeaderCloseButton(dialog)
        );
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("study-schedule-reschedule-header");

        Label fieldLabel = new Label("Study Session");
        fieldLabel.getStyleClass().add("study-schedule-reschedule-label");
        VBox selection = new VBox(8, fieldLabel, selector);
        selection.getStyleClass().add("study-schedule-reschedule-selection");

        HBox footer = new HBox(10, cancelButton, rescheduleButton);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.getStyleClass().add("study-schedule-reschedule-footer");

        VBox layout = new VBox(0, header, selection, footer);
        layout.getStyleClass().add("study-schedule-reschedule-content");
        return layout;
    }

    static Button createRescheduleHeaderCloseButton(
            Dialog<Optional<StudySchedule>> dialog) {
        Button closeButton = new Button("X");
        closeButton.setAccessibleText("Close without rescheduling");
        closeButton.setTooltip(new Tooltip("Close without rescheduling"));
        closeButton.getStyleClass().add("study-schedule-reschedule-close");
        closeButton.setOnAction(event -> {
            dialog.setResult(Optional.empty());
            dialog.close();
        });
        return closeButton;
    }

    static Button createRescheduleCancelButton(
            Dialog<Optional<StudySchedule>> dialog) {
        Button cancelButton = new Button("Cancel");
        cancelButton.setCancelButton(true);
        cancelButton.setAccessibleText("Cancel without rescheduling");
        cancelButton.getStyleClass().add("study-schedule-reschedule-cancel");
        cancelButton.setOnAction(event -> {
            dialog.setResult(Optional.empty());
            dialog.close();
        });
        return cancelButton;
    }

    static Button createRescheduleConfirmButton(
            Dialog<Optional<StudySchedule>> dialog,
            ComboBox<StudySchedule> selector) {
        Button rescheduleButton = new Button("Reschedule");
        rescheduleButton.setDefaultButton(true);
        rescheduleButton.setAccessibleText("Reschedule selected session");
        rescheduleButton.getStyleClass()
                .add("study-schedule-reschedule-confirm");
        rescheduleButton.disableProperty()
                .bind(selector.valueProperty().isNull());
        rescheduleButton.setOnAction(event -> {
            StudySchedule selected = selector.getValue();
            if (selected != null) {
                dialog.setResult(Optional.of(selected));
                dialog.close();
            }
        });
        return rescheduleButton;
    }

    static void installRescheduleEscapeHandler(
            Dialog<Optional<StudySchedule>> dialog) {
        dialog.getDialogPane().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                dialog.setResult(Optional.empty());
                dialog.close();
                event.consume();
            }
        });
    }

    private void showCalendar() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Study calendar");
        Window ownerWindow = root.getScene() == null
                ? null
                : root.getScene().getWindow();
        if (ownerWindow != null) {
            dialog.initOwner(ownerWindow);
        }
        List<Screen> ownerScreens = ownerWindow == null
                ? List.of()
                : Screen.getScreensForRectangle(
                        ownerWindow.getX(),
                        ownerWindow.getY(),
                        ownerWindow.getWidth(),
                        ownerWindow.getHeight()
                );
        Rectangle2D visualBounds = ownerScreens.isEmpty()
                ? Screen.getPrimary().getVisualBounds()
                : ownerScreens.get(0).getVisualBounds();
        double dialogWidth = Math.min(820, Math.max(620, visualBounds.getWidth() - 48));
        double dialogHeight = Math.min(700, Math.max(520, visualBounds.getHeight() - 72));
        dialog.getDialogPane().getStyleClass().add("study-calendar-dialog");
        dialog.getDialogPane().setPrefSize(dialogWidth, dialogHeight);
        dialog.getDialogPane().setMinSize(
                Math.min(600, dialogWidth),
                Math.min(500, dialogHeight)
        );
        dialog.getDialogPane().getButtonTypes().clear();
        dialog.getDialogPane().setHeaderText(null);
        if (root.getScene() != null) {
            dialog.getDialogPane().getStylesheets()
                    .setAll(root.getScene().getStylesheets());
            if (root.getScene().getRoot().getStyleClass()
                    .contains("app-theme-dark")) {
                dialog.getDialogPane().getStyleClass().add("app-theme-dark");
            }
        }
        dialog.setResizable(true);
        installCalendarEscapeHandler(dialog);

        VBox days = buildCalendarDays(schedules, weekStart);
        ScrollPane scrollPane = new ScrollPane(days);
        scrollPane.setFitToWidth(true);
        scrollPane.setMinHeight(0);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setPannable(true);
        scrollPane.getStyleClass().add("study-calendar-scroll");
        String selectedWeek = weekTitle.getText() + " · " + weekDates.getText();
        dialog.getDialogPane().setContent(
                buildCalendarDialogLayout(dialog, selectedWeek, scrollPane)
        );
        dialog.showAndWait();
    }

    static VBox buildCalendarDays(
            List<StudySchedule> schedules,
            LocalDate weekStart) {
        VBox days = new VBox(0);
        days.getStyleClass().add("study-calendar-days");
        for (int dayOffset = 0; dayOffset < 7; dayOffset++) {
            LocalDate date = weekStart.plusDays(dayOffset);
            Label dayHeading = new Label(
                    StudyScheduleSupport.dayDateText(date)
            );
            dayHeading.getStyleClass().add("study-calendar-day-heading");
            VBox dayLabel = new VBox(dayHeading);
            dayLabel.getStyleClass().add("study-calendar-day-label");
            dayLabel.setMinWidth(118);
            dayLabel.setPrefWidth(136);

            List<StudySchedule> daySchedules =
                    StudyScheduleSupport.forDay(schedules, date);
            VBox sessionList = new VBox(7);
            sessionList.getStyleClass().add("study-calendar-session-list");
            if (daySchedules.isEmpty()) {
                Label emptyIcon = new Label("▦");
                emptyIcon.getStyleClass().add("study-calendar-empty-icon");
                Label none = new Label("No sessions planned.");
                none.getStyleClass().add("study-calendar-empty-copy");
                HBox emptyState = new HBox(9, emptyIcon, none);
                emptyState.setAlignment(Pos.CENTER_LEFT);
                emptyState.getStyleClass().add("study-calendar-empty-state");
                sessionList.getChildren().add(emptyState);
            } else {
                daySchedules.forEach(schedule ->
                        sessionList.getChildren().add(
                                buildCalendarSession(schedule)
                        ));
            }

            HBox dayRow = new HBox(15, dayLabel, sessionList);
            dayRow.setAlignment(Pos.CENTER_LEFT);
            dayRow.getStyleClass().add("study-calendar-day-row");
            HBox.setHgrow(sessionList, Priority.ALWAYS);
            days.getChildren().add(dayRow);
            if (dayOffset < 6) {
                Separator divider = new Separator();
                divider.getStyleClass().add("study-calendar-divider");
                days.getChildren().add(divider);
            }
        }
        return days;
    }

    private static VBox buildCalendarSession(StudySchedule schedule) {
        Label title = new Label(schedule.title());
        title.setWrapText(true);
        title.getStyleClass().add("study-calendar-session-title");

        Label status = new Label(calendarStatusText(schedule.status()));
        status.getStyleClass().addAll(
                "study-calendar-status",
                "study-calendar-status-" + calendarStatusStyle(schedule.status())
        );
        HBox titleRow = new HBox(8, title, status);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(title, Priority.ALWAYS);

        Label clock = new Label("◷");
        clock.getStyleClass().add("study-calendar-time-icon");
        Label time = new Label(
                CALENDAR_TIME_FORMAT.format(schedule.startTime()) +
                        " – " +
                        CALENDAR_TIME_FORMAT.format(schedule.endTime())
        );
        time.getStyleClass().add("study-calendar-session-time");
        HBox timeRow = new HBox(6, clock, time);
        timeRow.setAlignment(Pos.CENTER_LEFT);

        VBox session = new VBox(5, titleRow, timeRow);
        session.getStyleClass().add("study-calendar-session");
        if (schedule.description() != null
                && !schedule.description().isBlank()) {
            Label description = new Label(schedule.description());
            description.setWrapText(true);
            description.setMaxWidth(Double.MAX_VALUE);
            description.getStyleClass().add(
                    "study-calendar-session-description"
            );
            session.getChildren().add(description);
        }
        return session;
    }

    private static String calendarStatusText(String status) {
        if (status == null) {
            return "Status unavailable";
        }
        return switch (status.toUpperCase(Locale.ROOT)) {
            case "UPCOMING" -> "Upcoming";
            case "CANCELLED" -> "Cancelled";
            default -> StudyScheduleSupport.statusLabel(status);
        };
    }

    private static String calendarStatusStyle(String status) {
        if (status == null) {
            return "neutral";
        }
        return switch (status.toUpperCase(Locale.ROOT)) {
            case "COMPLETED" -> "completed";
            case "PENDING" -> "pending";
            case "IN_PROGRESS", "UPCOMING" -> "upcoming";
            case "CANCELLED" -> "cancelled";
            default -> "neutral";
        };
    }

    static Button createCalendarHeaderCloseButton(Dialog<ButtonType> dialog) {
        Button closeButton = new Button("×");
        closeButton.setAccessibleText("Close study calendar");
        closeButton.setTooltip(new Tooltip("Close calendar"));
        closeButton.getStyleClass().add("study-calendar-header-close");
        closeButton.setOnAction(event -> {
            dialog.setResult(ButtonType.CANCEL);
            dialog.close();
        });
        return closeButton;
    }

    static Button createCalendarFooterCloseButton(Dialog<ButtonType> dialog) {
        Button closeButton = new Button("Close");
        closeButton.setAccessibleText("Close study calendar");
        closeButton.getStyleClass().add("study-calendar-footer-close");
        closeButton.setOnAction(event -> {
            dialog.setResult(ButtonType.CANCEL);
            dialog.close();
        });
        return closeButton;
    }

    static void installCalendarEscapeHandler(Dialog<ButtonType> dialog) {
        dialog.getDialogPane().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                dialog.setResult(ButtonType.CANCEL);
                dialog.close();
                event.consume();
            }
        });
    }

    static VBox buildCalendarDialogLayout(
            Dialog<ButtonType> dialog,
            String selectedWeek,
            ScrollPane scroll) {
        StackPane icon = new StackPane(new Label("▦"));
        icon.getStyleClass().add("study-calendar-header-icon");
        icon.getChildren().get(0).getStyleClass()
                .add("study-calendar-header-icon-glyph");

        Label title = new Label("Study calendar");
        title.getStyleClass().add("study-calendar-header-title");
        Label subtitle = new Label(selectedWeek);
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("study-calendar-header-subtitle");
        VBox copy = new VBox(4, title, subtitle);
        HBox.setHgrow(copy, Priority.ALWAYS);

        HBox header = new HBox(
                13,
                icon,
                copy,
                createCalendarHeaderCloseButton(dialog)
        );
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("study-calendar-header");

        Label infoIcon = new Label("i");
        infoIcon.getStyleClass().add("study-calendar-footer-info-icon");
        Label notice = new Label(
                "Viewing schedules only. Closing this calendar does not change saved sessions."
        );
        notice.setWrapText(true);
        notice.getStyleClass().add("study-calendar-footer-notice");
        HBox note = new HBox(9, infoIcon, notice);
        note.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(notice, Priority.ALWAYS);

        HBox footer = new HBox(
                note,
                createCalendarFooterCloseButton(dialog)
        );
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.getStyleClass().add("study-calendar-footer");
        HBox.setHgrow(note, Priority.ALWAYS);

        VBox content = new VBox(0, header, scroll, footer);
        content.getStyleClass().add("study-calendar-dialog-content");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return content;
    }

    private void showScheduleForm(StudySchedule existing) {
        boolean editing = existing != null;
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Edit study schedule" : "Add study schedule");
        Window ownerWindow = root.getScene() == null
                ? null
                : root.getScene().getWindow();
        if (ownerWindow != null) {
            dialog.initOwner(ownerWindow);
        }
        List<Screen> ownerScreens = ownerWindow == null
                ? List.of()
                : Screen.getScreensForRectangle(
                        ownerWindow.getX(),
                        ownerWindow.getY(),
                        ownerWindow.getWidth(),
                        ownerWindow.getHeight()
                );
        Rectangle2D visualBounds = ownerScreens.isEmpty()
                ? Screen.getPrimary().getVisualBounds()
                : ownerScreens.get(0).getVisualBounds();
        double dialogWidth = Math.min(680, Math.max(560, visualBounds.getWidth() - 48));
        double dialogHeight = Math.min(620, Math.max(520, visualBounds.getHeight() - 72));
        dialog.getDialogPane().getStyleClass().add("study-schedule-form-dialog");
        dialog.getDialogPane().setPrefSize(dialogWidth, dialogHeight);
        dialog.getDialogPane().setMinSize(
                Math.min(560, dialogWidth),
                Math.min(520, dialogHeight)
        );
        if (root.getScene() != null) {
            dialog.getDialogPane().getStylesheets()
                    .setAll(root.getScene().getStylesheets());
            if (root.getScene().getRoot().getStyleClass()
                    .contains("app-theme-dark")) {
                dialog.getDialogPane().getStyleClass().add("app-theme-dark");
            }
        }

        ButtonType saveButtonType = createScheduleSaveButtonType(editing);
        dialog.getDialogPane().getButtonTypes().addAll(
                saveButtonType,
                ButtonType.CANCEL
        );

        TextField titleField = new TextField(
                editing ? existing.title() : ""
        );
        titleField.setPromptText("e.g. Machine Learning");
        titleField.setAccessibleText("Subject or task");
        titleField.getStyleClass().add("study-schedule-form-input");

        TextArea descriptionField = new TextArea(
                editing ? displayOr(existing.description(), "") : ""
        );
        descriptionField.setPromptText("Optional notes...");
        descriptionField.setPrefRowCount(3);
        descriptionField.setPrefHeight(78);
        descriptionField.setWrapText(true);
        descriptionField.setAccessibleText("Optional session notes");
        descriptionField.getStyleClass().add("study-schedule-form-description");

        DatePicker studyDateField = new DatePicker(
                editing ? existing.studyDate() : LocalDate.now()
        );
        studyDateField.setAccessibleText("Study date");
        studyDateField.getStyleClass().add("study-schedule-form-date");
        studyDateField.setMaxWidth(Double.MAX_VALUE);
        TextField startTimeField = new TextField(
                editing ? TIME_FORMAT.format(existing.startTime()) : ""
        );
        startTimeField.setPromptText("9:00");
        startTimeField.setAccessibleText("Start time in hours and minutes");
        startTimeField.getStyleClass().add("study-schedule-form-input");
        TextField endTimeField = new TextField(
                editing ? TIME_FORMAT.format(existing.endTime()) : ""
        );
        endTimeField.setPromptText("10:00");
        endTimeField.setAccessibleText("End time in hours and minutes");
        endTimeField.getStyleClass().add("study-schedule-form-input");

        GridPane form = new GridPane();
        form.setHgap(16);
        form.setVgap(11);
        form.setPadding(new Insets(18, 22, 14, 22));
        form.getStyleClass().add("study-schedule-form-grid");
        ColumnConstraints labelColumn = new ColumnConstraints();
        labelColumn.setPercentWidth(30);
        labelColumn.setMinWidth(118);
        ColumnConstraints inputColumn = new ColumnConstraints();
        inputColumn.setPercentWidth(70);
        inputColumn.setHgrow(Priority.ALWAYS);
        form.getColumnConstraints().addAll(labelColumn, inputColumn);
        form.addRow(0, scheduleFormLabel("Subject / Task"), titleField);
        form.addRow(1, scheduleFormLabel("Description"), descriptionField);
        form.addRow(2, scheduleFormLabel("Study date"), studyDateField);
        form.addRow(
                3,
                scheduleFormLabel("Start time (H:mm)"),
                scheduleTimeField(startTimeField)
        );
        form.addRow(
                4,
                scheduleFormLabel("End time (H:mm)"),
                scheduleTimeField(endTimeField)
        );
        GridPane.setHgrow(titleField, Priority.ALWAYS);
        GridPane.setHgrow(descriptionField, Priority.ALWAYS);
        GridPane.setHgrow(studyDateField, Priority.ALWAYS);
        VBox dialogContent = new VBox(
                0,
                buildScheduleFormHeader(dialog, editing),
                form
        );
        dialogContent.getStyleClass().add("study-schedule-form-content");
        dialog.getDialogPane().setContent(dialogContent);
        dialog.getDialogPane().setHeaderText(null);
        installScheduleFormEscapeHandler(dialog);

        Button saveButton = (Button) dialog.getDialogPane()
                .lookupButton(saveButtonType);
        saveButton.getStyleClass().add("study-schedule-form-save");
        saveButton.setAccessibleText(
                editing ? "Save study schedule changes" : "Add study schedule"
        );
        Button cancelButton = (Button) dialog.getDialogPane()
                .lookupButton(ButtonType.CANCEL);
        cancelButton.getStyleClass().add("study-schedule-form-cancel");
        cancelButton.setAccessibleText("Cancel without saving");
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

    static Button createScheduleFormCloseButton(Dialog<ButtonType> dialog) {
        Button closeButton = new Button("X");
        closeButton.setAccessibleText("Close without saving");
        closeButton.setTooltip(new Tooltip("Close without saving"));
        closeButton.getStyleClass().add("study-schedule-form-close");
        closeButton.setOnAction(event -> {
            dialog.setResult(ButtonType.CANCEL);
            dialog.close();
        });
        return closeButton;
    }

    static void installScheduleFormEscapeHandler(Dialog<ButtonType> dialog) {
        dialog.getDialogPane().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                dialog.setResult(ButtonType.CANCEL);
                dialog.close();
                event.consume();
            }
        });
    }

    static ButtonType createScheduleSaveButtonType(boolean editing) {
        return new ButtonType(
                editing ? "Save Changes" : "Add Schedule",
                ButtonBar.ButtonData.OK_DONE
        );
    }

    static HBox buildScheduleFormHeader(Dialog<ButtonType> dialog, boolean editing) {
        Label icon = new Label("+");
        icon.getStyleClass().add("study-schedule-form-header-icon");
        Label title = new Label(editing ? "Edit study schedule" : "Add study schedule");
        title.getStyleClass().add("study-schedule-form-header-title");
        Label subtitle = new Label(editing
                ? "Update the details for your study session."
                : "Enter the details for your study session.");
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("study-schedule-form-header-subtitle");
        VBox copy = new VBox(4, title, subtitle);
        HBox.setHgrow(copy, Priority.ALWAYS);
        HBox header = new HBox(
                13,
                icon,
                copy,
                createScheduleFormCloseButton(dialog)
        );
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("study-schedule-form-header");
        return header;
    }

    private static Label scheduleFormLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("study-schedule-form-label");
        return label;
    }

    private static HBox scheduleTimeField(TextField field) {
        Label clock = new Label("◷");
        clock.getStyleClass().add("study-schedule-form-time-icon");
        HBox timeField = new HBox(8, clock, field);
        timeField.setAlignment(Pos.CENTER_LEFT);
        timeField.getStyleClass().add("study-schedule-form-time-field");
        HBox.setHgrow(field, Priority.ALWAYS);
        field.setMaxWidth(Double.MAX_VALUE);
        return timeField;
    }

    static ScheduleRequest readRequest(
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

    private static LocalTime parseTime(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "A " + label + " time is required."
            );
        }
        try {
            return LocalTime.parse(value.trim(), TIME_FORMAT);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "Enter the " + label + " time as H:mm, for example 9:30."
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
        addScheduleButton.setDisable(busy);
        rescheduleButton.setDisable(busy || schedules.isEmpty());
        calendarButton.setDisable(busy);
        refreshButton.setDisable(busy);
        scheduleRows.setDisable(busy);
        weekDayCards.setDisable(busy);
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

}
