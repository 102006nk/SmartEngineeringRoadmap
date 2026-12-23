package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AdminOverview;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.AdminDashboardApiService;

import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.input.PickResult;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.text.NumberFormat;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminDashboardViewTest {

    private static final AuthSession ADMIN_SESSION = new AuthSession(
            "test-session",
            27,
            "Test Admin",
            "admin@example.invalid",
            "ADMIN",
            Instant.now().plusSeconds(600)
    );

    @BeforeAll
    static void startJavaFx() throws InterruptedException {
        java.util.concurrent.CountDownLatch initialized =
                new java.util.concurrent.CountDownLatch(1);
        try {
            Platform.startup(initialized::countDown);
        } catch (IllegalStateException alreadyInitialized) {
            initialized.countDown();
        }
        assertTrue(initialized.await(10, TimeUnit.SECONDS));
        Platform.setImplicitExit(false);
    }

    @Test
    void showsTheSevenLiveMetricsAndOnlyExistingAdminActions()
            throws Exception {
        AdminOverview overview = new AdminOverview(
                12_480,
                8,
                8,
                96,
                14,
                75,
                850
        );
        StubAdminApi api = new StubAdminApi(
                ADMIN_SESSION,
                List.of(
                        CompletableFuture.completedFuture(overview),
                        CompletableFuture.completedFuture(overview),
                        CompletableFuture.completedFuture(overview)
                )
        );
        AtomicInteger logoutCalls = new AtomicInteger();
        AdminDashboardView view = onFx(() -> new AdminDashboardView(
                ADMIN_SESSION,
                logoutCalls::incrementAndGet,
                api
        ));
        Stage stage = show(view);

        try {
            Parent root = view.getView();
            onFx(() -> null);

            assertEquals(4, root.lookupAll(".admin-metric-card").size());
            assertEquals(3, root.lookupAll(".admin-compact-card").size());
            assertEquals(
                    formatted(12_480),
                    label(root, "admin-total-users").getText()
            );
            assertEquals(
                    formatted(850),
                    label(root, "admin-total-learning-resources").getText()
            );
            assertEquals(
                    formatted(14),
                    label(root, "admin-total-career-paths").getText()
            );
            assertEquals(
                    formatted(8),
                    label(root, "admin-total-branches").getText()
            );
            assertEquals(
                    formatted(8),
                    label(root, "admin-total-semesters").getText()
            );
            assertEquals(
                    formatted(96),
                    label(root, "admin-total-subjects").getText()
            );
            assertEquals(
                    formatted(75),
                    label(root, "admin-total-skills").getText()
            );
            assertEquals("Test Admin", label(root, "admin-profile-name").getText());
            assertNotNull(root.lookup("#admin-promo-refresh"));
            assertTrue(root.getStylesheets().stream()
                    .anyMatch(sheet -> sheet.endsWith("/admin-dashboard.css")));
            assertEquals(1, root.lookupAll(".admin-nav-button-active").size());

            onFx(() -> {
                ((Button) root.lookup("#admin-refresh")).fire();
                return null;
            });
            assertEquals(2, api.requestCount.get());

            onFx(() -> {
                ((Button) root.lookup("#admin-dashboard-nav")).fire();
                ((Button) root.lookup("#admin-logout")).fire();
                return null;
            });
            assertEquals(2, api.requestCount.get());
            assertEquals(1, logoutCalls.get());
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void showsAdminSidebarAndSwitchesBetweenDashboardAndScreens()
            throws Exception {
        AdminOverview overview = new AdminOverview(12, 3, 4, 5, 6, 7, 8);
        StubAdminApi api = new StubAdminApi(
                ADMIN_SESSION,
                List.of(
                        CompletableFuture.completedFuture(overview),
                        CompletableFuture.completedFuture(overview)
                )
        );
        AtomicInteger logoutCalls = new AtomicInteger();
        AdminDashboardView view = onFx(() -> new AdminDashboardView(
                ADMIN_SESSION,
                logoutCalls::incrementAndGet,
                api
        ));
        Stage stage = show(view);

        try {
            Parent root = view.getView();
            assertEquals(12, root.lookupAll(".admin-navigation .admin-nav-button").size());
            assertEquals(1, root.lookupAll(".admin-nav-button-active").size());

            onFx(() -> {
                ((Button) root.lookup("#admin-learning-resource-management-nav")).fire();
                return null;
            });
            assertEquals(1, root.lookupAll(".admin-nav-button-active").size());
            ScrollPane moduleScroll =
                    (ScrollPane) root.lookup("#admin-module-scroll");
            assertNotNull(moduleScroll);
            assertNotNull(moduleScroll.getContent().lookup(
                    "#admin-module-title"
            ));
            assertTrue(moduleScroll.isFitToWidth());
            assertFalse(moduleScroll.isFitToHeight());
            assertEquals(
                    ScrollPane.ScrollBarPolicy.NEVER,
                    moduleScroll.getHbarPolicy()
            );
            assertEquals(
                    ScrollPane.ScrollBarPolicy.AS_NEEDED,
                    moduleScroll.getVbarPolicy()
            );
            onFx(() -> {
                VBox moduleContent = (VBox) moduleScroll.getContent();
                for (int index = 0; index < 80; index++) {
                    HBox record = new HBox();
                    record.setMinHeight(40);
                    record.getStyleClass().add("admin-compact-card");
                    if (index == 40) {
                        record.getChildren().add(new TextArea("Scrollable input"));
                    }
                    moduleContent.getChildren().add(record);
                }
                moduleScroll.applyCss();
                moduleContent.applyCss();
                moduleContent.layout();
                moduleScroll.layout();
                assertTrue(
                        moduleContent.getBoundsInLocal().getHeight()
                                > moduleScroll.getViewportBounds().getHeight()
                );
                moduleScroll.setVvalue(1.0);
                assertEquals(1.0, moduleScroll.getVvalue(), 0.001);
                moduleScroll.setVvalue(0.0);
                TextArea nestedInput = (TextArea) moduleContent.lookup(".text-area");
                assertNotNull(nestedInput);
                nestedInput.fireEvent(new ScrollEvent(
                        ScrollEvent.SCROLL,
                        20,
                        20,
                        20,
                        20,
                        false,
                        false,
                        false,
                        false,
                        true,
                        false,
                        0,
                        -120,
                        0,
                        -120,
                        ScrollEvent.HorizontalTextScrollUnits.NONE,
                        0,
                        ScrollEvent.VerticalTextScrollUnits.NONE,
                        0,
                        0,
                        new PickResult(nestedInput, 20, 20)
                ));
                assertTrue(moduleScroll.getVvalue() > 0.0);
                moduleScroll.setVvalue(0.0);
                for (int index = 0; index < 50; index++) {
                    nestedInput.fireEvent(new ScrollEvent(
                            ScrollEvent.SCROLL,
                            20,
                            20,
                            20,
                            20,
                            false,
                            false,
                            false,
                            false,
                            true,
                            false,
                            0,
                            0,
                            0,
                            0,
                            ScrollEvent.HorizontalTextScrollUnits.NONE,
                            0,
                            ScrollEvent.VerticalTextScrollUnits.LINES,
                            -3,
                            0,
                            new PickResult(nestedInput, 20, 20)
                    ));
                }
                assertEquals(1.0, moduleScroll.getVvalue(), 0.001);
                return null;
            });
            assertNotNull(root.lookup(".admin-sidebar"));
            assertNotNull(root.lookup(".admin-header"));

            onFx(() -> {
                ((Button) root.lookup("#admin-user-management-nav")).fire();
                return null;
            });
            assertEquals(1, root.lookupAll(".admin-nav-button-active").size());

            onFx(() -> {
                ((Button) root.lookup("#admin-dashboard-nav")).fire();
                return null;
            });
            assertEquals(1, api.requestCount.get());
            onFx(() -> {
                ((Button) root.lookup("#admin-learning-resource-management-nav")).fire();
                return null;
            });
            assertEquals(
                    moduleScroll,
                    root.lookup("#admin-module-scroll")
            );
            assertEquals(1, api.requestCount.get());

            onFx(() -> {
                ((Button) root.lookup("#admin-dashboard-nav")).fire();
                ((Button) root.lookup("#admin-logout")).fire();
                return null;
            });
            assertEquals(1, logoutCalls.get());
            assertNotNull(root.lookup("#admin-status"));
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void keepsLoadingAndRetryStatesWhenTheOverviewRequestFails()
            throws Exception {
        CompletableFuture<AdminOverview> failed =
                new CompletableFuture<>();
        failed.completeExceptionally(new IOException("test failure"));
        AdminOverview overview = new AdminOverview(1, 2, 3, 4, 5, 6, 7);
        StubAdminApi api = new StubAdminApi(
                ADMIN_SESSION,
                List.of(
                        failed,
                        CompletableFuture.completedFuture(overview)
                )
        );
        AdminDashboardView view = onFx(() -> new AdminDashboardView(
                ADMIN_SESSION,
                () -> { },
                api
        ));
        Stage stage = show(view);

        try {
            Parent root = view.getView();
            onFx(() -> null);
            assertTrue(((Button) root.lookup("#admin-retry")).isManaged());
            assertTrue(
                    label(root, "admin-status")
                            .getText()
                            .contains("invalid Admin Dashboard response")
            );

            onFx(() -> {
                ((Button) root.lookup("#admin-retry")).fire();
                return null;
            });
            onFx(() -> null);

            assertEquals(2, api.requestCount.get());
            assertFalse(((Button) root.lookup("#admin-retry")).isManaged());
            assertEquals(
                    formatted(1),
                    label(root, "admin-total-users").getText()
            );
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void measuresRepeatedModuleNavigation() throws Exception {
        AdminOverview overview = new AdminOverview(12, 3, 4, 5, 6, 7, 8);
        StubAdminApi api = new StubAdminApi(
                ADMIN_SESSION,
                List.of(
                        CompletableFuture.completedFuture(overview),
                        CompletableFuture.completedFuture(overview),
                        CompletableFuture.completedFuture(overview)
                )
        );
        AdminDashboardView view = onFx(() -> new AdminDashboardView(
                ADMIN_SESSION,
                () -> { },
                api
        ));
        Stage stage = show(view);
        try {
            long firstStarted = System.nanoTime();
            onFx(() -> {
                ((Button) view.getView().lookup(
                        "#admin-subject-management-nav"
                )).fire();
                return null;
            });
            ScrollPane firstModuleScroll =
                    (ScrollPane) view.getView().lookup("#admin-module-scroll");
            long firstMillis = TimeUnit.NANOSECONDS.toMillis(
                    System.nanoTime() - firstStarted
            );

            onFx(() -> {
                ((Button) view.getView().lookup(
                        "#admin-dashboard-nav"
                )).fire();
                return null;
            });
            long secondStarted = System.nanoTime();
            onFx(() -> {
                ((Button) view.getView().lookup(
                        "#admin-subject-management-nav"
                )).fire();
                return null;
            });
            long secondMillis = TimeUnit.NANOSECONDS.toMillis(
                    System.nanoTime() - secondStarted
            );

            System.out.printf(
                    "Admin navigation baseline: first=%dms cached=%dms%n",
                    firstMillis,
                    secondMillis
            );
            assertTrue(secondMillis < 200);
            assertEquals(
                    firstModuleScroll,
                    view.getView().lookup("#admin-module-scroll")
            );
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    private static Stage show(AdminDashboardView view) throws Exception {
        return onFx(() -> {
            Stage stage = new Stage();
            stage.setScene(new Scene(view.getView(), 1120, 720));
            stage.show();
            view.getView().applyCss();
            view.getView().layout();
            return stage;
        });
    }

    private static Label label(Parent root, String id) {
        return (Label) root.lookup("#" + id);
    }

    private static String formatted(long value) {
        return NumberFormat.getIntegerInstance(Locale.getDefault())
                .format(value);
    }

    private static <T> T onFx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }

    private static final class StubAdminApi extends AdminDashboardApiService {

        private final Queue<CompletableFuture<AdminOverview>> responses =
                new ArrayDeque<>();
        private final AtomicInteger requestCount = new AtomicInteger();

        private StubAdminApi(
                AuthSession session,
                List<CompletableFuture<AdminOverview>> responses) {
            super(session);
            this.responses.addAll(responses);
        }

        @Override
        public CompletableFuture<AdminOverview> getOverview() {
            requestCount.incrementAndGet();
            return responses.remove();
        }
    }
}
