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
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.List;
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

class ModernAdminDashboardViewTest {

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
    void navigatesToEveryAdminAreaWithIndependentModules()
            throws Exception {
        StubAdminApi api = new StubAdminApi(
                ADMIN_SESSION,
                List.of(CompletableFuture.completedFuture(overview()))
        );
        AtomicInteger moduleCreations = new AtomicInteger();
        Queue<String> moduleKeys = new ArrayDeque<>();
        ModernAdminDashboardView view = onFx(() ->
                new ModernAdminDashboardView(
                        ADMIN_SESSION,
                        () -> { },
                        api,
                        key -> {
                            moduleCreations.incrementAndGet();
                            moduleKeys.add(key);
                            return moduleContent(key);
                        }
                )
        );
        Stage stage = show(view);

        try {
            Parent root = view.getView();
            onFx(() -> null);
            assertEquals(7, root.lookupAll(".admin-v2-metric-card").size());
            assertEquals(1, root.lookupAll(".admin-v2-nav-button-active").size());

            onFx(() -> {
                ((Button) root.lookup("#admin-v2-nav-careers")).fire();
                root.applyCss();
                root.layout();
                return null;
            });
            onFx(() -> null);
            assertEquals("CAREER_MANAGEMENT", moduleKeys.remove());

            onFx(() -> {
                ((Button) root.lookup("#admin-v2-nav-roadmaps")).fire();
                ((Button) root.lookup("#admin-v2-nav-roadmap-items")).fire();
                ((Button) root.lookup("#admin-v2-nav-users")).fire();
                ((Button) root.lookup("#admin-v2-nav-learning-resources")).fire();
                ((Button) root.lookup("#admin-v2-nav-student-progress")).fire();
                root.applyCss();
                root.layout();
                return null;
            });
            assertEquals(1, root.lookupAll(".admin-v2-nav-button-active").size());
            assertEquals(6, moduleCreations.get());
            assertEquals("ROADMAP_MANAGEMENT", moduleKeys.remove());
            assertEquals("ROADMAP_ITEMS_MANAGEMENT", moduleKeys.remove());
            assertEquals("USER_MANAGEMENT", moduleKeys.remove());
            assertEquals("LEARNING_RESOURCE_MANAGEMENT", moduleKeys.remove());
            assertEquals("STUDENT_PROGRESS", moduleKeys.remove());
            assertNotNull(root.lookup("#admin-v2-scroll-student-progress"));
            assertNotNull(root.lookup(".admin-v2-scope-note"));
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void keepsEveryExistingAdminModuleReachableFromTheModernSidebar()
            throws Exception {
        StubAdminApi api = new StubAdminApi(
                ADMIN_SESSION,
                List.of(CompletableFuture.completedFuture(overview()))
        );
        Queue<String> moduleKeys = new ArrayDeque<>();
        ModernAdminDashboardView view = onFx(() ->
                new ModernAdminDashboardView(
                        ADMIN_SESSION,
                        () -> { },
                        api,
                        key -> {
                            moduleKeys.add(key);
                            return moduleContent(key);
                        }
                )
        );
        Stage stage = show(view);

        try {
            Parent root = view.getView();
            for (String id : List.of(
                    "admin-v2-nav-users",
                    "admin-v2-nav-branches",
                    "admin-v2-nav-semesters",
                    "admin-v2-nav-subjects",
                    "admin-v2-nav-careers",
                    "admin-v2-nav-roadmaps",
                    "admin-v2-nav-roadmap-items",
                    "admin-v2-nav-skills",
                    "admin-v2-nav-learning-resources",
                    "admin-v2-nav-student-progress",
                    "admin-v2-nav-activity-logs",
                    "admin-v2-nav-reports")) {
                onFx(() -> {
                    Button button = (Button) root.lookup("#" + id);
                    assertNotNull(button, "Missing navigation button " + id);
                    button.fire();
                    return null;
                });
            }

            assertEquals(List.of(
                    "USER_MANAGEMENT",
                    "BRANCH_MANAGEMENT",
                    "SEMESTER_MANAGEMENT",
                    "SUBJECT_MANAGEMENT",
                    "CAREER_MANAGEMENT",
                    "ROADMAP_MANAGEMENT",
                    "ROADMAP_ITEMS_MANAGEMENT",
                    "SKILLS_MANAGEMENT",
                    "LEARNING_RESOURCE_MANAGEMENT",
                    "STUDENT_PROGRESS",
                    "ACTIVITY_LOGS",
                    "REPORTS"
            ), List.copyOf(moduleKeys));
            assertNotNull(root.lookup("#admin-v2-nav-settings"));
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void sidebarAdaptsToNarrowAndWideWindowSizes() throws Exception {
        ModernAdminDashboardView view = onFx(() ->
                new ModernAdminDashboardView(
                        ADMIN_SESSION,
                        () -> { },
                        new StubAdminApi(
                                ADMIN_SESSION,
                                List.of(CompletableFuture.completedFuture(overview()))
                        ),
                        key -> moduleContent(key)
                )
        );
        Stage stage = show(view);

        try {
            Parent root = view.getView();
            onFx(() -> {
                view.applyResponsiveLayout(700);
                root.applyCss();
                root.layout();
                return null;
            });
            onFx(() -> null);
            assertEquals("Users",
                    ((Button) root.lookup("#admin-v2-nav-users")).getText(),
                    "Dashboard width is "
                            + root.getLayoutBounds().getWidth());
            assertEquals("Exit",
                    ((Button) root.lookup("#admin-v2-sign-out")).getText());
            assertEquals(2, ((TilePane) root.lookup(
                    "#admin-v2-overview-metrics")).getPrefColumns());

            onFx(() -> {
                view.applyResponsiveLayout(1120);
                root.applyCss();
                root.layout();
                return null;
            });
            assertEquals("User Management",
                    ((Button) root.lookup("#admin-v2-nav-users")).getText());
            assertEquals("Sign out",
                    ((Button) root.lookup("#admin-v2-sign-out")).getText());
            assertEquals(4, ((TilePane) root.lookup(
                    "#admin-v2-overview-metrics")).getPrefColumns());
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void wheelOverNestedControlScrollsFullPageAndResizes()
            throws Exception {
        StubAdminApi api = new StubAdminApi(
                ADMIN_SESSION,
                List.of(CompletableFuture.completedFuture(overview()))
        );
        ModernAdminDashboardView view = onFx(() ->
                new ModernAdminDashboardView(
                        ADMIN_SESSION,
                        () -> { },
                        api,
                        ModernAdminDashboardViewTest::longModuleContent
                )
        );
        Stage stage = show(view);

        try {
            Parent root = view.getView();
            onFx(() -> {
                ((Button) root.lookup("#admin-v2-nav-learning-resources")).fire();
                root.applyCss();
                root.layout();
                stage.setHeight(510);
                stage.getScene().getRoot().applyCss();
                stage.getScene().getRoot().layout();
                return null;
            });
            ScrollPane scrollPane = (ScrollPane) root.lookup(
                    "#admin-v2-scroll-learning-resource-management"
            );
            VBox moduleContent = (VBox) scrollPane.getContent().lookup(
                    "#test-long-module-content"
            );
            TextArea nestedInput = (TextArea) moduleContent.lookup(
                    "#test-nested-text-area"
            );
            assertNotNull(nestedInput);

            onFx(() -> {
                scrollPane.setVvalue(0);
                nestedInput.fireEvent(scrollEvent(nestedInput, -120));
                assertTrue(scrollPane.getVvalue() > 0);

                scrollPane.setVvalue(0);
                for (int index = 0; index < 70; index++) {
                    nestedInput.fireEvent(new ScrollEvent(
                            ScrollEvent.SCROLL,
                            12,
                            12,
                            12,
                            12,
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
                            new PickResult(nestedInput, 12, 12)
                    ));
                }
                assertEquals(1.0, scrollPane.getVvalue(), 0.001);

                stage.setHeight(850);
                stage.getScene().getRoot().applyCss();
                stage.getScene().getRoot().layout();
                scrollPane.setVvalue(0);
                nestedInput.fireEvent(scrollEvent(nestedInput, -120));
                assertTrue(scrollPane.getVvalue() > 0);
                return null;
            });
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void overviewFailureIsVisibleAndRetryLoadsLiveMetrics()
            throws Exception {
        CompletableFuture<AdminOverview> failed = new CompletableFuture<>();
        failed.completeExceptionally(new IOException("test response error"));
        StubAdminApi api = new StubAdminApi(
                ADMIN_SESSION,
                List.of(failed, CompletableFuture.completedFuture(overview()))
        );
        ModernAdminDashboardView view = onFx(() ->
                new ModernAdminDashboardView(
                        ADMIN_SESSION,
                        () -> { },
                        api,
                        key -> moduleContent(key)
                )
        );
        Stage stage = show(view);

        try {
            Parent root = view.getView();
            onFx(() -> null);
            onFx(() -> {
                root.applyCss();
                root.layout();
                return null;
            });
            Label status = (Label) root.lookup(".admin-v2-error-text");
            assertTrue(status.getText().contains("invalid Admin Dashboard response"));
            Button retry = (Button) root.lookup("#admin-v2-overview-retry");
            assertTrue(retry.isManaged());
            assertNotNull(status);

            onFx(() -> {
                retry.fire();
                return null;
            });
            onFx(() -> null);
            onFx(() -> {
                root.applyCss();
                root.layout();
                return null;
            });
            assertEquals(2, api.requestCount.get());
            assertFalse(retry.isManaged());
            assertEquals(7, root.lookupAll(".admin-v2-metric-card").size());
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    private static Parent moduleContent(String moduleKey) {
        VBox content = new VBox(10);
        content.setId("test-module-" + moduleKey);
        content.getChildren().add(new Label(moduleKey));
        return content;
    }

    private static Parent longModuleContent(String moduleKey) {
        VBox content = new VBox(8);
        content.setId("test-long-module-content");
        for (int index = 0; index < 72; index++) {
            HBox row = new HBox();
            row.setMinHeight(44);
            row.getChildren().add(new Label("Scrollable content " + index));
            if (index == 30) {
                TextArea input = new TextArea("Nested control");
                input.setId("test-nested-text-area");
                row.getChildren().add(input);
            }
            content.getChildren().add(row);
        }
        Label bottom = new Label("Bottom of the module");
        bottom.setId("test-bottom-of-module");
        content.getChildren().add(bottom);
        return content;
    }

    private static ScrollEvent scrollEvent(Parent target, double deltaY) {
        return new ScrollEvent(
                ScrollEvent.SCROLL,
                12,
                12,
                12,
                12,
                false,
                false,
                false,
                false,
                true,
                false,
                0,
                deltaY,
                0,
                deltaY,
                ScrollEvent.HorizontalTextScrollUnits.NONE,
                0,
                ScrollEvent.VerticalTextScrollUnits.NONE,
                0,
                0,
                new PickResult(target, 12, 12)
        );
    }

    private static AdminOverview overview() {
        return new AdminOverview(12, 3, 4, 5, 6, 7, 8);
    }

    private static Stage show(ModernAdminDashboardView view) throws Exception {
        return onFx(() -> {
            Stage stage = new Stage();
            stage.setScene(new Scene(view.getView(), 1120, 720));
            stage.show();
            view.getView().applyCss();
            view.getView().layout();
            return stage;
        });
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
