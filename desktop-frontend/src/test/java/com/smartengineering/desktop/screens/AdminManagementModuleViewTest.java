package com.smartengineering.desktop.screens;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.AdminModuleApiService;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminManagementModuleViewTest {

    private static final AuthSession ADMIN_SESSION = new AuthSession(
            "test-session",
            27,
            "Test Admin",
            "admin@example.invalid",
            "ADMIN",
            Instant.now().plusSeconds(600)
    );
    private static final ObjectMapper MAPPER = new ObjectMapper();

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
    void rendersSearchableFilteredAndPaginatedBackendRows() throws Exception {
        StubAdminApi api = new StubAdminApi();
        api.responses.put("users", users(25));
        AdminManagementModuleView view = onFx(() ->
                new AdminManagementModuleView(api, "USER_MANAGEMENT"));
        Stage stage = show(view);

        try {
            onFx(() -> null);
            Parent root = view.getView();
            TableView<?> table = (TableView<?>) root.lookup(
                    "#admin-module-table"
            );
            assertNotNull(table);
            assertEquals(6, table.getColumns().size());
            assertEquals(20, table.getItems().size());
            assertEquals("Page 1 of 2 · 25 records",
                    ((Label) root.lookup("#admin-module-page-label")).getText());

            onFx(() -> {
                ((Button) root.lookup("#admin-module-next")).fire();
                return null;
            });
            assertEquals(5, table.getItems().size());

            onFx(() -> {
                TextField search = (TextField) root.lookup(
                        "#admin-module-search");
                search.setText("member-024");
                return null;
            });
            assertEquals(1, table.getItems().size());
            assertEquals("member-024@example.invalid",
                    ((JsonNode) table.getItems().get(0))
                            .path("email").asText());

            onFx(() -> {
                ((TextField) root.lookup("#admin-module-search")).clear();
                ComboBox<String> field = (ComboBox<String>) root.lookup(
                        "#admin-module-filter-field");
                field.setValue("Role");
                ComboBox<String> value = (ComboBox<String>) root.lookup(
                        "#admin-module-filter-value");
                value.setValue("ADMIN");
                return null;
            });
            assertEquals(4, table.getItems().size());
            assertTrue(((Label) root.lookup("#admin-module-status"))
                    .getText().contains("records loaded"));
            onFx(() -> {
                ((Button) root.lookup("#admin-module-refresh")).fire();
                return null;
            });
            onFx(() -> null);
            assertEquals(2, api.getCounts.get("users").get());
        } finally {
            close(stage);
        }
    }

    @Test
    void createFormValidatesAndPostsThroughTheAdminApi() throws Exception {
        StubAdminApi api = new StubAdminApi();
        api.responses.put("users", MAPPER.createArrayNode());
        AdminManagementModuleView view = onFx(() ->
                new AdminManagementModuleView(api, "USER_MANAGEMENT"));
        Stage stage = show(view);

        try {
            onFx(() -> {
                Platform.runLater(() -> {
                    DialogPane dialog = openDialog(stage);
                    ((TextField) dialog.lookup("#admin-field-name"))
                            .setText("New Student");
                    ((TextField) dialog.lookup("#admin-field-email"))
                            .setText("new-student@example.invalid");
                    ((PasswordField) dialog.lookup("#admin-field-password"))
                            .setText("Journey!Password2026");
                    Button save = findDialogButton(dialog, "Save");
                    save.fire();
                });
                ((Button) view.getView().lookup("#admin-module-add")).fire();
                return null;
            });
            onFx(() -> null);
            assertEquals(1, api.mutations.size());
            assertEquals("POST users", api.mutations.get(0));
            JsonNode sent = MAPPER.readTree(api.mutationBodies.get(0));
            assertEquals("New Student", sent.path("name").asText());
            assertEquals("STUDENT", sent.path("role").asText());
            assertEquals("Journey!Password2026",
                    sent.path("password").asText());
            assertFalse(((Label) view.getView().lookup(
                    "#admin-module-status")).getText().isBlank());
        } finally {
            close(stage);
        }
    }

    @Test
    void deleteUsesConfirmationAndCallsTheBackend() throws Exception {
        StubAdminApi api = new StubAdminApi();
        api.responses.put("branches", MAPPER.readTree("""
                [{"branchId":4,"name":"Electrical","code":"EE"}]
                """));
        AdminManagementModuleView view = onFx(() ->
                new AdminManagementModuleView(
                        api,
                        "BRANCH_MANAGEMENT",
                        ignored -> true
                ));
        Stage stage = show(view);

        try {
            onFx(() -> null);
            Parent root = view.getView();
            Button delete = (Button) root.lookup(
                    ".admin-v2-row-delete");
            assertNotNull(delete);
            onFx(() -> {
                delete.fire();
                return null;
            });
            onFx(() -> null);
            assertTrue(api.mutations.contains("DELETE branches/4"));
        } finally {
            close(stage);
        }
    }

    @Test
    void managesCareerSkillAssociationsAndSavesTheReplacementList()
            throws Exception {
        StubAdminApi api = new StubAdminApi();
        api.responses.put("content", MAPPER.readTree("""
                {"careers":[{"careerId":1,"name":"Career One",
                             "description":"Career description"}],
                 "resources":[],"skills":[],"roadmaps":[]}
                """));
        api.responses.put("skills", MAPPER.readTree("""
                [{"skillId":1,"name":"Existing Skill"},
                 {"skillId":2,"name":"Added Skill"}]
                """));
        api.responses.put("content/careers/1/skills", MAPPER.readTree("""
                [{"careerId":1,"skillId":1,"name":"Existing Skill",
                  "category":"Testing","importance":"IMPORTANT",
                  "recommendedLevel":"INTERMEDIATE"}]
                """));
        AdminManagementModuleView view = onFx(() ->
                new AdminManagementModuleView(api, "CAREER_MANAGEMENT"));
        Stage stage = show(view);

        try {
            onFx(() -> null);
            Parent root = view.getView();
            TableView<?> table = (TableView<?>) root.lookup(
                    "#admin-module-table"
            );
            Button manage = (Button) root.lookup(
                    "#admin-career-manage-skills"
            );
            onFx(() -> {
                table.getSelectionModel().select(0);
                return null;
            });
            assertFalse(manage.isDisabled());

            onFx(() -> {
                Platform.runLater(() -> {
                    DialogPane dialog = openDialog(stage);
                    Button save = (Button) dialog.lookup(
                            "#admin-career-skill-save"
                    );
                    Runnable updateMapping = () -> {
                        ListView<?> associated = (ListView<?>) dialog.lookup(
                                "#admin-career-skills-list"
                        );
                        associated.getSelectionModel().select(0);
                        ((Button) dialog.lookup(
                                "#admin-career-skill-remove"
                        )).fire();
                        ComboBox<?> available = (ComboBox<?>) dialog.lookup(
                                "#admin-career-skill-choice"
                        );
                        available.getSelectionModel().select(1);
                        ((Button) dialog.lookup(
                                "#admin-career-skill-add"
                        )).fire();
                        save.fire();
                    };
                    if (save.isDisabled()) {
                        save.disableProperty().addListener(
                                (observable, wasDisabled, isDisabled) -> {
                                    if (wasDisabled && !isDisabled) {
                                        updateMapping.run();
                                    }
                                }
                        );
                    } else {
                        updateMapping.run();
                    }
                });
                manage.fire();
                return null;
            });
            onFx(() -> null);

            assertTrue(api.mutations.contains(
                    "PUT content/careers/1/skills"
            ));
            int mutationIndex = api.mutations.indexOf(
                    "PUT content/careers/1/skills"
            );
            JsonNode payload = MAPPER.readTree(
                    api.mutationBodies.get(mutationIndex)
            );
            assertEquals(1, payload.path("skillIds").size());
            assertEquals(2, payload.path("skillIds").get(0).asInt());
            assertEquals("Career skills saved.",
                    ((Label) root.lookup("#admin-module-status")).getText());
            assertEquals(1, api.getCounts.get(
                    "content/careers/1/skills"
            ).get());
        } finally {
            close(stage);
        }
    }

    @Test
    void buildsADataTableForEveryAdminManagementArea() throws Exception {
        List<String> modules = List.of(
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
        );
        for (String module : modules) {
            StubAdminApi api = new StubAdminApi();
            api.responses.put("content", MAPPER.readTree("""
                    {"careers":[],"resources":[],"skills":[],"roadmaps":[]}
                    """));
            api.responses.put("reports/summary", MAPPER.readTree("""
                    {"analytics":{"totalUsers":0,"totalTasks":0}}
                    """));
            AdminManagementModuleView view = onFx(() ->
                    new AdminManagementModuleView(api, module));
            Stage stage = show(view);
            try {
                onFx(() -> null);
                assertNotNull(view.getView().lookup("#admin-module-table"),
                        module + " should render its table");
                assertTrue(((Label) view.getView().lookup(
                        "#admin-module-status")).getText().contains(
                                "records loaded"),
                        module + " should load its API records");
            } finally {
                close(stage);
            }
        }
    }

    private static DialogPane openDialog(Stage owner) {
        return Window.getWindows().stream()
                .filter(Window::isShowing)
                .filter(window -> window != owner)
                .map(window -> (DialogPane) window.getScene().getRoot())
                .findFirst()
                .orElseThrow();
    }

    private static Button findDialogButton(DialogPane dialog, String label) {
        return dialog.getButtonTypes().stream()
                .filter(type -> type.getText().equals(label))
                .map(dialog::lookupButton)
                .map(Button.class::cast)
                .findFirst()
                .orElseThrow();
    }

    private static JsonNode users(int count) {
        var users = MAPPER.createArrayNode();
        for (int index = 0; index < count; index++) {
            users.add(MAPPER.createObjectNode()
                    .put("userId", index + 1)
                    .put("name", "Member " + String.format("%03d", index))
                    .put("email", "member-" + String.format("%03d", index)
                            + "@example.invalid")
                    .put("role", index % 8 == 0 ? "ADMIN" : "STUDENT")
                    .put("createdAt", "2026-01-01T10:00:00"));
        }
        return users;
    }

    private static Stage show(AdminManagementModuleView view) throws Exception {
        return onFx(() -> {
            Stage stage = new Stage();
            stage.setScene(new Scene(view.getView(), 1120, 720));
            stage.show();
            view.getView().applyCss();
            view.getView().layout();
            return stage;
        });
    }

    private static void close(Stage stage) throws Exception {
        onFx(() -> {
            stage.close();
            return null;
        });
    }

    private static <T> T onFx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }

    private static final class StubAdminApi extends AdminModuleApiService {
        private final Map<String, JsonNode> responses = new HashMap<>();
        private final Map<String, AtomicInteger> getCounts = new HashMap<>();
        private final List<String> mutations = new ArrayList<>();
        private final List<String> mutationBodies = new ArrayList<>();

        private StubAdminApi() {
            super(ADMIN_SESSION);
        }

        @Override
        public CompletableFuture<JsonNode> get(String path) {
            getCounts.computeIfAbsent(path, ignored -> new AtomicInteger())
                    .incrementAndGet();
            return CompletableFuture.completedFuture(
                    responses.getOrDefault(path, MAPPER.createArrayNode())
            );
        }

        @Override
        public CompletableFuture<JsonNode> post(String path, String json) {
            return mutation("POST " + path, json);
        }

        @Override
        public CompletableFuture<JsonNode> put(String path, String json) {
            return mutation("PUT " + path, json);
        }

        @Override
        public CompletableFuture<JsonNode> delete(String path) {
            return mutation("DELETE " + path, null);
        }

        private CompletableFuture<JsonNode> mutation(
                String action,
                String body) {
            mutations.add(action);
            mutationBodies.add(body);
            return CompletableFuture.completedFuture(
                    MAPPER.createObjectNode()
            );
        }
    }
}
