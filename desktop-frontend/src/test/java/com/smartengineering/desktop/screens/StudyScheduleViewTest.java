package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.service.StudyScheduleApiService.ScheduleRequest;
import com.smartengineering.desktop.model.StudySchedule;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudyScheduleViewTest {

    @BeforeAll
    static void startJavaFx() throws InterruptedException {
        CountDownLatch initialized = new CountDownLatch(1);
        try {
            Platform.startup(initialized::countDown);
        } catch (IllegalStateException alreadyInitialized) {
            initialized.countDown();
        }
        assertTrue(initialized.await(10, TimeUnit.SECONDS));
        Platform.setImplicitExit(false);
    }

    @Test
    void addScheduleButtonRetainsSaveSemanticsAndBuildsValidatedRequest() {
        ButtonType addButtonType =
                StudyScheduleView.createScheduleSaveButtonType(false);
        ScheduleRequest request = StudyScheduleView.readRequest(
                "  Machine Learning  ",
                "  Review model training  ",
                LocalDate.of(2026, 12, 31),
                "5:00",
                "10:30"
        );

        assertEquals("Add Schedule", addButtonType.getText());
        assertEquals(ButtonBar.ButtonData.OK_DONE, addButtonType.getButtonData());
        assertEquals("Machine Learning", request.title());
        assertEquals("Review model training", request.description());
        assertEquals(LocalDate.of(2026, 12, 31), request.studyDate());
        assertEquals(LocalTime.of(5, 0), request.startTime());
        assertEquals(LocalTime.of(10, 30), request.endTime());

        ScheduleRequest paddedHourRequest = StudyScheduleView.readRequest(
                "Machine Learning",
                "",
                LocalDate.of(2026, 12, 31),
                "05:00",
                "10:30"
        );
        assertEquals(LocalTime.of(5, 0), paddedHourRequest.startTime());
    }

    @Test
    void cancelButtonClosesWithoutSubmittingTheDialog() throws Exception {
        boolean stillShowing = onJavaFxThread(() -> {
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CANCEL);
            dialog.show();
            ((Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).fire();
            return dialog.isShowing();
        });

        assertFalse(stillShowing);
    }

    @Test
    void headerCloseButtonClosesWithoutSaving() throws Exception {
        boolean stillShowing = onJavaFxThread(() -> {
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.show();
            StudyScheduleView.createScheduleFormCloseButton(dialog).fire();
            return dialog.isShowing();
        });

        assertFalse(stillShowing);
    }

    @Test
    void escapeKeyClosesTheScheduleDialog() throws Exception {
        boolean stillShowing = onJavaFxThread(() -> {
            Dialog<ButtonType> dialog = new Dialog<>();
            StudyScheduleView.installScheduleFormEscapeHandler(dialog);
            dialog.show();
            Event.fireEvent(
                    dialog.getDialogPane(),
                    new KeyEvent(
                            KeyEvent.KEY_PRESSED,
                            "",
                            "",
                            KeyCode.ESCAPE,
                            false,
                            false,
                            false,
                            false
                    )
            );
            return dialog.isShowing();
        });

        assertFalse(stillShowing);
    }

    @Test
    void scheduleFormLabelsRemainReadableInBothThemes() throws Exception {
        onJavaFxThread(() -> {
            for (boolean darkTheme : new boolean[]{false, true}) {
                Dialog<ButtonType> dialog = new Dialog<>();
                HBox header = StudyScheduleView.buildScheduleFormHeader(
                        dialog,
                        false
                );
                Label fieldLabel = new Label("Subject / Task");
                fieldLabel.getStyleClass().add("study-schedule-form-label");
                VBox root = new VBox(header, fieldLabel);
                if (darkTheme) {
                    root.getStyleClass().add("app-theme-dark");
                }
                Scene scene = new Scene(root);
                scene.getStylesheets().add(getClass()
                        .getResource("/styles.css")
                        .toExternalForm());
                root.applyCss();

                assertEquals(
                        darkTheme ? Color.web("#e1d9f3") : Color.web("#443b5c"),
                        fieldLabel.getTextFill()
                );
                Button close = (Button) header.getChildren().get(2);
                assertEquals(
                        "Close without saving",
                        close.getAccessibleText()
                );
            }
            return null;
        });
    }

    @Test
    void rescheduleSelectorPreservesSortedSessionSelection() throws Exception {
        onJavaFxThread(() -> {
            LocalDate date = LocalDate.of(2026, 12, 30);
            StudySchedule later = schedule(
                    1,
                    "Later session",
                    "",
                    date,
                    LocalTime.of(17, 0),
                    LocalTime.of(18, 0),
                    "PENDING"
            );
            StudySchedule earlier = schedule(
                    2,
                    "Earlier session",
                    "",
                    date.minusDays(1),
                    LocalTime.of(9, 0),
                    LocalTime.of(10, 0),
                    "PENDING"
            );

            ComboBox<StudySchedule> selector =
                    StudyScheduleView.buildRescheduleSessionSelector(
                            List.of(later, earlier)
                    );

            assertEquals(2, selector.getItems().size());
            assertSame(earlier, selector.getItems().get(0));
            assertSame(later, selector.getItems().get(1));
            assertSame(earlier, selector.getValue());
            return null;
        });
    }

    @Test
    void rescheduleButtonReturnsSelectedSessionForExistingEditFlow()
            throws Exception {
        onJavaFxThread(() -> {
            StudySchedule selected = schedule(
                    12,
                    "Database review",
                    "Normalization exercises",
                    LocalDate.of(2026, 12, 31),
                    LocalTime.of(15, 0),
                    LocalTime.of(16, 0),
                    "PENDING"
            );
            ComboBox<StudySchedule> selector =
                    StudyScheduleView.buildRescheduleSessionSelector(
                            List.of(selected)
                    );
            Dialog<Optional<StudySchedule>> dialog = new Dialog<>();
            Button confirm = StudyScheduleView
                    .createRescheduleConfirmButton(dialog, selector);
            dialog.show();
            confirm.fire();

            assertFalse(dialog.isShowing());
            assertEquals(Optional.of(selected), dialog.getResult());
            return null;
        });
    }

    @Test
    void rescheduleHeaderCloseAndCancelDoNotSelectASession() throws Exception {
        onJavaFxThread(() -> {
            for (boolean headerClose : new boolean[]{true, false}) {
                Dialog<Optional<StudySchedule>> dialog = new Dialog<>();
                Button close = headerClose
                        ? StudyScheduleView
                                .createRescheduleHeaderCloseButton(dialog)
                        : StudyScheduleView
                                .createRescheduleCancelButton(dialog);
                dialog.show();
                close.fire();

                assertFalse(dialog.isShowing());
                assertEquals(Optional.empty(), dialog.getResult());
            }
            return null;
        });
    }

    @Test
    void escapeKeyClosesRescheduleDialogWithoutSelectingASession()
            throws Exception {
        onJavaFxThread(() -> {
            Dialog<Optional<StudySchedule>> dialog = new Dialog<>();
            StudyScheduleView.installRescheduleEscapeHandler(dialog);
            dialog.show();
            Event.fireEvent(
                    dialog.getDialogPane(),
                    new KeyEvent(
                            KeyEvent.KEY_PRESSED,
                            "",
                            "",
                            KeyCode.ESCAPE,
                            false,
                            false,
                            false,
                            false
                    )
            );

            assertFalse(dialog.isShowing());
            assertEquals(Optional.empty(), dialog.getResult());
            return null;
        });
    }

    @Test
    void rescheduleDialogLabelsSupportLightAndDarkThemes() throws Exception {
        onJavaFxThread(() -> {
            for (boolean darkTheme : new boolean[]{false, true}) {
                Dialog<Optional<StudySchedule>> dialog = new Dialog<>();
                ComboBox<StudySchedule> selector =
                        StudyScheduleView.buildRescheduleSessionSelector(
                                List.of(schedule(
                                        1,
                                        "Operating Systems",
                                        "",
                                        LocalDate.of(2026, 12, 30),
                                        LocalTime.of(10, 0),
                                        LocalTime.of(11, 0),
                                        "PENDING"
                                ))
                        );
                VBox layout = StudyScheduleView.buildRescheduleDialogLayout(
                        dialog,
                        selector,
                        StudyScheduleView.createRescheduleCancelButton(dialog),
                        StudyScheduleView.createRescheduleConfirmButton(
                                dialog,
                                selector
                        )
                );
                if (darkTheme) {
                    layout.getStyleClass().add("app-theme-dark");
                }
                Scene scene = new Scene(layout);
                scene.getStylesheets().add(getClass()
                        .getResource("/styles.css")
                        .toExternalForm());
                layout.applyCss();

                Label label = (Label) layout.lookup(
                        ".study-schedule-reschedule-label"
                );
                assertEquals(
                        darkTheme
                                ? Color.web("#e1d9f3")
                                : Color.web("#443b5c"),
                        label.getTextFill()
                );
            }
            return null;
        });
    }

    @Test
    void calendarRendersEveryDayAndMultipleSessionsWithDescriptions()
            throws Exception {
        onJavaFxThread(() -> {
            LocalDate monday = LocalDate.of(2026, 12, 28);
            String longDescription = "Review the core concepts, work through "
                    + "several examples, and summarize the important ideas "
                    + "before the next study session.";
            StudySchedule evening = schedule(
                    1,
                    "Evening review",
                    "Short notes",
                    monday.plusDays(2),
                    LocalTime.of(17, 0),
                    LocalTime.of(18, 0),
                    "PENDING"
            );
            StudySchedule morning = schedule(
                    2,
                    "Morning focus",
                    longDescription,
                    monday.plusDays(2),
                    LocalTime.of(9, 0),
                    LocalTime.of(10, 30),
                    "COMPLETED"
            );

            VBox days = StudyScheduleView.buildCalendarDays(
                    List.of(evening, morning),
                    monday
            );
            Scene scene = new Scene(days);
            scene.getStylesheets().add(getClass()
                    .getResource("/styles.css")
                    .toExternalForm());
            days.applyCss();

            assertEquals(7, days.lookupAll(".study-calendar-day-row").size());
            assertEquals(6, days.lookupAll(".study-calendar-divider").size());
            assertEquals(6, days.lookupAll(".study-calendar-empty-state").size());
            assertEquals(2, days.lookupAll(".study-calendar-session").size());
            assertEquals(2, days.lookupAll(".study-calendar-status").size());
            assertEquals(1, days.lookupAll(
                    ".study-calendar-status-pending"
            ).size());
            assertEquals(1, days.lookupAll(
                    ".study-calendar-status-completed"
            ).size());

            Label longDescriptionLabel = (Label) days.lookupAll(
                    ".study-calendar-session-description"
            ).stream()
                    .filter(node -> longDescription.equals(
                            ((Label) node).getText()
                    ))
                    .findFirst()
                    .orElseThrow();
            assertTrue(longDescriptionLabel.isWrapText());
            var renderedTitles = days.lookupAll(".study-calendar-session")
                    .stream()
                    .map(node -> (Label) ((HBox) ((VBox) node)
                            .getChildren().get(0)).getChildren().get(0))
                    .map(Label::getText)
                    .toList();
            assertTrue(renderedTitles.contains("Morning focus"));
            assertTrue(renderedTitles.contains("Evening review"));
            return null;
        });
    }

    @Test
    void calendarLayoutKeepsHeaderAndFooterOutsideScrollableContent()
            throws Exception {
        onJavaFxThread(() -> {
            Dialog<ButtonType> dialog = new Dialog<>();
            ScrollPane scroll = new ScrollPane();
            VBox layout = StudyScheduleView.buildCalendarDialogLayout(
                    dialog,
                    "This Week · Dec 28 – Jan 3, 2027",
                    scroll
            );

            assertEquals(3, layout.getChildren().size());
            assertTrue(layout.getChildren().get(0).getStyleClass()
                    .contains("study-calendar-header"));
            assertSame(scroll, layout.getChildren().get(1));
            assertTrue(layout.getChildren().get(2).getStyleClass()
                    .contains("study-calendar-footer"));
            Button headerClose = assertInstanceOf(
                    Button.class,
                    ((HBox) layout.getChildren().get(0)).getChildren().get(2)
            );
            Button footerClose = assertInstanceOf(
                    Button.class,
                    ((HBox) layout.getChildren().get(2)).getChildren().get(1)
            );
            assertEquals("×", headerClose.getText());
            assertEquals("Close", footerClose.getText());
            return null;
        });
    }

    @Test
    void calendarHeaderCloseButtonClosesDialog() throws Exception {
        boolean stillShowing = onJavaFxThread(() -> {
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.show();
            StudyScheduleView.createCalendarHeaderCloseButton(dialog).fire();
            return dialog.isShowing();
        });

        assertFalse(stillShowing);
    }

    @Test
    void calendarFooterCloseButtonClosesDialog() throws Exception {
        boolean stillShowing = onJavaFxThread(() -> {
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.show();
            StudyScheduleView.createCalendarFooterCloseButton(dialog).fire();
            return dialog.isShowing();
        });

        assertFalse(stillShowing);
    }

    @Test
    void escapeKeyClosesCalendarDialog() throws Exception {
        boolean stillShowing = onJavaFxThread(() -> {
            Dialog<ButtonType> dialog = new Dialog<>();
            StudyScheduleView.installCalendarEscapeHandler(dialog);
            dialog.show();
            Event.fireEvent(
                    dialog.getDialogPane(),
                    new KeyEvent(
                            KeyEvent.KEY_PRESSED,
                            "",
                            "",
                            KeyCode.ESCAPE,
                            false,
                            false,
                            false,
                            false
                    )
            );
            return dialog.isShowing();
        });

        assertFalse(stillShowing);
    }

    @Test
    void calendarStatusAndSurfaceColorsSupportBothThemes() throws Exception {
        onJavaFxThread(() -> {
            for (boolean darkTheme : new boolean[]{false, true}) {
                Label heading = new Label("Wed, Dec 30");
                heading.getStyleClass().add("study-calendar-day-heading");
                VBox root = new VBox(heading);
                if (darkTheme) {
                    root.getStyleClass().add("app-theme-dark");
                }
                Scene scene = new Scene(root);
                scene.getStylesheets().add(getClass()
                        .getResource("/styles.css")
                        .toExternalForm());
                root.applyCss();

                assertEquals(
                        darkTheme ? Color.web("#eee8fc") : Color.web("#514476"),
                        heading.getTextFill()
                );
            }
            return null;
        });
    }

    private static StudySchedule schedule(
            long id,
            String title,
            String description,
            LocalDate date,
            LocalTime start,
            LocalTime end,
            String status) {
        return new StudySchedule(
                id,
                7,
                title,
                description,
                date,
                start,
                end,
                status,
                null
        );
    }

    private static <T> T onJavaFxThread(java.util.concurrent.Callable<T> callable)
            throws Exception {
        FutureTask<T> task = new FutureTask<>(callable);
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }
}
