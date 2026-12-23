package com.smartengineering.desktop.screens;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.AdminModuleApiService;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;

import java.time.Instant;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminModuleViewTest {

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
    void learningResourcesExposeFullEditAndDeleteControls() throws Exception {
        ObjectNode content = MAPPER.createObjectNode();
        content.set("resources", MAPPER.readTree("""
                [{
                  "resourceId":7,
                  "title":"Audit Resource",
                  "type":"COURSE",
                  "url":"https://example.invalid/resource",
                  "description":"Resource description",
                  "difficulty":"INTERMEDIATE",
                  "verified":true,
                  "skillId":2,
                  "skillName":"SQL",
                  "subjectId":1,
                  "subjectName":"Data Structures"
                }]
                """));
        content.set("skills", MAPPER.readTree("""
                [{"skillId":2,"name":"SQL","category":"Database","description":"SQL"}]
                """));
        ObjectNode data = MAPPER.createObjectNode();
        data.set("content", content);
        data.set("subjects", MAPPER.readTree("""
                [{"subjectId":1,"name":"Data Structures","code":"CS501"}]
                """));

        AdminModuleView view = onFx(() -> new AdminModuleView(
                new StubApi(ADMIN_SESSION, data),
                "LEARNING_RESOURCE_MANAGEMENT"
        ));
        Stage stage = show(view);
        try {
            onFx(() -> null);
            Parent root = view.getView();
            assertEquals(
                    "Learning Resource Management",
                    ((Label) root.lookup("#admin-module-title")).getText()
            );
            assertNotNull(findTextField(root, "Resource title"));
            assertNotNull(findTextField(root, "URL"));
            assertEquals(2, root.lookupAll(".admin-compact-card").size());
            assertTrue(root.lookupAll(".admin-retry-button").stream()
                    .map(node -> ((Button) node).getText())
                    .anyMatch("Delete"::equals));
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void careerRoadmapModuleShowsRoadmapCrudControls() throws Exception {
        ObjectNode content = MAPPER.createObjectNode();
        content.set("careers", MAPPER.readTree("""
                [{"careerId":3,"name":"Data Engineer","description":"Data"}]
                """));
        content.set("roadmaps", MAPPER.readTree("""
                [{
                  "roadmapId":9,
                  "userId":42,
                  "userName":"Student",
                  "title":"Data Roadmap",
                  "careerPath":"Data Engineer",
                  "description":"Roadmap",
                  "startDate":"2026-01-01",
                  "targetDate":"2026-06-01",
                  "status":"ACTIVE"
                }]
                """));
        content.set("resources", MAPPER.createArrayNode());
        content.set("skills", MAPPER.createArrayNode());
        ObjectNode data = MAPPER.createObjectNode();
        data.set("content", content);
        data.set("users", MAPPER.readTree("""
                [{"userId":42,"name":"Student","email":"student@example.invalid","role":"STUDENT"}]
                """));

        AdminModuleView view = onFx(() -> new AdminModuleView(
                new StubApi(ADMIN_SESSION, data),
                "CAREER_ROADMAP_MANAGEMENT"
        ));
        Stage stage = show(view);
        try {
            onFx(() -> null);
            Parent root = view.getView();
            assertNotNull(root.lookupAll(".admin-compact-card"));
            assertTrue(root.lookupAll(".admin-refresh-button").stream()
                    .map(node -> ((Button) node).getText())
                    .anyMatch("Add roadmap"::equals));
            assertTrue(root.lookupAll(".admin-refresh-button").stream()
                    .map(node -> ((Button) node).getText())
                    .anyMatch("Save"::equals));
            assertTrue(root.lookupAll(".admin-retry-button").stream()
                    .map(node -> ((Button) node).getText())
                    .anyMatch("Delete"::equals));
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void roadmapSearchAndStatusFilterNarrowRoadmapRecords() throws Exception {
        ObjectNode content = MAPPER.createObjectNode();
        content.set("careers", MAPPER.readTree("""
                [{"careerId":3,"name":"Data Engineer","description":"Data"}]
                """));
        content.set("roadmaps", MAPPER.readTree("""
                [
                  {"roadmapId":9,"userId":42,"userName":"Student",
                   "title":"Active plan","careerPath":"Data Engineer",
                   "description":"Active roadmap","startDate":"2026-01-01",
                   "targetDate":"2026-06-01","status":"ACTIVE"},
                  {"roadmapId":10,"userId":42,"userName":"Student",
                   "title":"Completed plan","careerPath":"Data Engineer",
                   "description":"Completed roadmap","startDate":"2026-01-01",
                   "targetDate":"2026-06-01","status":"COMPLETED"}
                ]
                """));
        ObjectNode data = MAPPER.createObjectNode();
        data.set("content", content);
        data.set("users", MAPPER.readTree("""
                [{"userId":42,"name":"Student","email":"student@example.invalid",
                  "role":"STUDENT"}]
                """));

        AdminModuleView view = onFx(() -> new AdminModuleView(
                new StubApi(ADMIN_SESSION, data),
                "CAREER_ROADMAP_MANAGEMENT"
        ));
        Stage stage = show(view);
        try {
            Parent root = view.getView();
            onFx(() -> {
                findTextField(root,
                        "Search roadmap title, career, student, or description")
                        .setText("Completed");
                javafx.scene.control.ComboBox<String> status =
                        findComboBox(root, "Roadmap status");
                status.getSelectionModel().select("COMPLETED");
                return null;
            });
            onFx(() -> null);
            assertNotNull(findTextFieldInCard(root, "Completed plan"));
            assertTrue(findTextFieldInCard(root, "Active plan") == null);
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void roadmapItemCrudControlsAndFiltersRender() throws Exception {
        ObjectNode content = MAPPER.createObjectNode();
        content.set("careers", MAPPER.readTree(
                "[{\"careerId\":3,\"name\":\"Data Engineer\",\"description\":\"Data\"}]"));
        content.set("roadmaps", MAPPER.readTree("""
                [{"roadmapId":9,"userId":42,"userName":"Student",
                  "title":"Data Roadmap","careerPath":"Data Engineer",
                  "description":"Roadmap","startDate":"2026-01-01",
                  "targetDate":"2026-06-01","status":"ACTIVE"}]
                """));
        content.set("roadmapItems", MAPPER.readTree("""
                [
                  {"itemId":1,"roadmapId":9,"title":"Pending item",
                   "description":"First","sequenceOrder":1,"status":"PENDING"},
                  {"itemId":2,"roadmapId":9,"title":"Completed item",
                   "description":"Second","sequenceOrder":2,"status":"COMPLETED"}
                ]
                """));
        content.set("skills", MAPPER.readTree(
                "[{\"skillId\":1,\"name\":\"Java\"}]"));
        ObjectNode data = MAPPER.createObjectNode();
        data.set("content", content);
        data.set("subjects", MAPPER.createArrayNode());
        data.set("users", MAPPER.readTree("""
                [{"userId":42,"name":"Student","email":"student@example.invalid",
                  "role":"STUDENT"}]
                """));

        AdminModuleView view = onFx(() -> new AdminModuleView(
                new StubApi(ADMIN_SESSION, data),
                "CAREER_ROADMAP_MANAGEMENT"
        ));
        Stage stage = show(view);
        try {
            Parent root = view.getView();
            assertNotNull(findButton(root, "Add roadmap item"));
            assertNotNull(findTextField(root, "Roadmap item title"));
            onFx(() -> {
                findTextField(root, "Search roadmap item title or description")
                        .setText("Completed item");
                findComboBox(root, "Item status").setValue("COMPLETED");
                return null;
            });
            assertNotNull(waitForCardTextField(root, "Completed item"));
            assertTrue(findTextFieldInCard(root, "Pending item") == null);
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void subjectSearchAndBranchSemesterFiltersNarrowRecords() throws Exception {
        ObjectNode data = MAPPER.createObjectNode();
        data.set("subjects", MAPPER.readTree("""
                [
                  {"subjectId":1,"branchId":1,"semesterId":5,"code":"CS501",
                   "name":"Data Structures","credits":4.0,"description":"Algorithms"},
                  {"subjectId":2,"branchId":2,"semesterId":6,"code":"EE601",
                   "name":"Systems Design","credits":5.0,"description":"Design"}
                ]
                """));
        data.set("branches", MAPPER.readTree("""
                [{"branchId":1,"name":"Computer Science","code":"CSE"},
                 {"branchId":2,"name":"Electrical","code":"EE"}]
                """));
        data.set("semesters", MAPPER.readTree("""
                [{"semesterId":5,"semesterNumber":5},
                 {"semesterId":6,"semesterNumber":6}]
                """));

        AdminModuleView view = onFx(() -> new AdminModuleView(
                new StubApi(ADMIN_SESSION, data),
                "SUBJECT_MANAGEMENT"
        ));
        Stage stage = show(view);
        try {
            Parent root = view.getView();
            onFx(() -> {
                findTextField(root, "Search subject name or code")
                        .setText("Systems");
                findComboBox(root, "Filter by branch")
                        .setValue("2|Electrical (EE)");
                findComboBox(root, "Filter by semester").setValue("6|6");
                return null;
            });
            assertNotNull(waitForCardTextField(root, "EE601"));
            assertTrue(findTextFieldInCard(root, "CS501") == null);
            onFx(() -> {
                findButton(root, "Clear Filters").fire();
                return null;
            });
            assertNotNull(waitForCardTextField(root, "CS501"));
            assertNotNull(findTextFieldInCard(root, "EE601"));
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void subjectBranchSelectionSurvivesApplyingSemesterFilter() throws Exception {
        ObjectNode data = MAPPER.createObjectNode();
        data.set("subjects", MAPPER.readTree("""
                [
                  {"subjectId":1,"branchId":1,"semesterId":5,"code":"CS501",
                   "name":"Data Structures","credits":4.0,"description":"Algorithms"},
                  {"subjectId":2,"branchId":1,"semesterId":6,"code":"CS601",
                   "name":"Systems Design","credits":5.0,"description":"Design"},
                  {"subjectId":3,"branchId":2,"semesterId":5,"code":"EE501",
                   "name":"Signals","credits":4.0,"description":"Signals"},
                  {"subjectId":4,"branchId":2,"semesterId":6,"code":"EE601",
                   "name":"Networks","credits":5.0,"description":"Networks"}
                ]
                """));
        data.set("branches", MAPPER.readTree("""
                [{"branchId":1,"name":"Computer Science","code":"CSE"},
                 {"branchId":2,"name":"Electrical","code":"EE"}]
                """));
        data.set("semesters", MAPPER.readTree("""
                [{"semesterId":5,"semesterNumber":5},
                 {"semesterId":6,"semesterNumber":6}]
                """));

        AdminModuleView view = onFx(() -> new AdminModuleView(
                new StubApi(ADMIN_SESSION, data),
                "SUBJECT_MANAGEMENT"
        ));
        Stage stage = show(view);
        try {
            onFx(() -> null);
            Parent root = view.getView();
            javafx.scene.control.ComboBox<String> branchFilter =
                    findComboBox(root, "Filter by branch");
            javafx.scene.control.ComboBox<String> semesterFilter =
                    findComboBox(root, "Filter by semester");
            onFx(() -> {
                branchFilter.setValue("1|Computer Science (CSE)");
                branchFilter.fireEvent(new javafx.event.ActionEvent());
                semesterFilter.setValue("6|6");
                semesterFilter.fireEvent(new javafx.event.ActionEvent());
                return null;
            });

            assertEquals(
                    "1|Computer Science (CSE)",
                    onFx(branchFilter::getValue)
            );
            assertEquals(
                    "1|Computer Science (CSE)",
                    onFx(() -> branchFilter.getSelectionModel().getSelectedItem())
            );
            assertEquals("6|6", onFx(semesterFilter::getValue));
            assertNotNull(waitForCardTextField(root, "CS601"));
            assertTrue(onFx(() -> findTextFieldInCard(root, "EE601") == null));

            onFx(() -> {
                findButton(root, "Clear Filters").fire();
                return null;
            });
            assertEquals("ALL", onFx(branchFilter::getValue));
            assertEquals("ALL", onFx(semesterFilter::getValue));
            onFx(() -> {
                findTextField(root, "Search subject name or code")
                        .setText("EE601");
                return null;
            });
            assertNotNull(waitForCardTextField(root, "EE601"));
            Thread.sleep(200);
            assertTrue(onFx(() -> findTextFieldInCard(root, "CS601") == null));
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void learningResourceSearchAndSkillSubjectFiltersNarrowRecords() throws Exception {
        ObjectNode content = MAPPER.createObjectNode();
        content.set("resources", MAPPER.readTree("""
                [
                  {"resourceId":1,"title":"Java resource","type":"BOOK",
                   "url":"https://example.invalid/java","description":"Java guide",
                   "difficulty":"BEGINNER","verified":false,"skillId":1,
                   "skillName":"Java","subjectId":1,"subjectName":"Algorithms"},
                  {"resourceId":2,"title":"Python resource","type":"COURSE",
                   "url":"https://example.invalid/python","description":"Python guide",
                   "difficulty":"INTERMEDIATE","verified":false,"skillId":2,
                   "skillName":"Python","subjectId":2,"subjectName":"Networks"}
                ]
                """));
        content.set("skills", MAPPER.readTree("""
                [{"skillId":1,"name":"Java","category":"Programming"},
                 {"skillId":2,"name":"Python","category":"Programming"}]
                """));
        ObjectNode data = MAPPER.createObjectNode();
        data.set("content", content);
        data.set("subjects", MAPPER.readTree("""
                [{"subjectId":1,"name":"Algorithms","code":"CS501"},
                 {"subjectId":2,"name":"Networks","code":"CS502"}]
                """));

        AdminModuleView view = onFx(() -> new AdminModuleView(
                new StubApi(ADMIN_SESSION, data),
                "LEARNING_RESOURCE_MANAGEMENT"
        ));
        Stage stage = show(view);
        try {
            Parent root = view.getView();
            onFx(() -> {
                findTextField(root, "Search resource title or description")
                        .setText("Python guide");
                findComboBox(root, "Filter by skill")
                        .setValue("2|Python (Programming)");
                findComboBox(root, "Filter by subject")
                        .setValue("2|Networks (CS502)");
                return null;
            });
            assertNotNull(waitForCardTextField(root, "Python resource"));
            assertTrue(findTextFieldInCard(root, "Java resource") == null);
            onFx(() -> {
                findButton(root, "Clear Filters").fire();
                return null;
            });
            assertNotNull(waitForCardTextField(root, "Java resource"));
            assertNotNull(findTextFieldInCard(root, "Python resource"));
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void liveAuthenticatedRepeatedAdminNavigationAgainstIsolatedBackend() throws Exception {
        String token = System.getenv("LIVE_VERIFY_TOKEN");
        String apiUrl = System.getenv("LIVE_VERIFY_API_URL");
        Assumptions.assumeTrue(token != null && !token.isBlank(),
                "Live verification token is not configured.");
        Assumptions.assumeTrue(apiUrl != null && apiUrl.contains("8081"),
                "Live verification API URL is not configured.");

        AuthSession session = new AuthSession(
                token,
                4,
                "Live Verification Admin",
                "liveadmin@example.com",
                "ADMIN",
                Instant.now().plusSeconds(3600)
        );
        AdminDashboardView dashboard = onFx(() ->
                new AdminDashboardView(session, () -> {}));
        Stage stage = showDashboard(dashboard);
        try {
            Parent root = dashboard.getView();
            for (String id : new String[]{
                    "admin-subject-management-nav",
                    "admin-career-roadmap-management-nav",
                    "admin-learning-resource-management-nav"
            }) {
                onFx(() -> {
                    Button button = (Button) root.lookup("#" + id);
                    assertNotNull(button);
                    button.fire();
                    return null;
                });
                onFx(() -> null);
            }
            long started = System.nanoTime();
            for (int cycle = 0; cycle < 3; cycle++) {
                for (String id : new String[]{
                        "admin-subject-management-nav",
                        "admin-career-roadmap-management-nav",
                        "admin-learning-resource-management-nav"
                }) {
                    onFx(() -> {
                        Button button = (Button) root.lookup("#" + id);
                        assertNotNull(button);
                        button.fire();
                        return null;
                    });
                    onFx(() -> null);
                }
            }
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(
                    System.nanoTime() - started
            );
            assertTrue(elapsedMs < 5000,
                    "Repeated live navigation took " + elapsedMs + " ms");
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void liveAuthenticatedAdminModuleUiCrudAgainstIsolatedBackend() throws Exception {
        String token = System.getenv("LIVE_VERIFY_TOKEN");
        String apiUrl = System.getenv("LIVE_VERIFY_API_URL");
        Assumptions.assumeTrue(token != null && !token.isBlank(),
                "Live verification token is not configured.");
        Assumptions.assumeTrue(apiUrl != null && apiUrl.contains("8081"),
                "Live verification API URL is not configured.");

        AuthSession session = new AuthSession(
                token,
                4,
                "Live Verification Admin",
                "liveadmin@example.com",
                "ADMIN",
                Instant.now().plusSeconds(3600)
        );
        AdminModuleApiService api = new AdminModuleApiService(session);
        JsonNode branches = api.get("branches").get(10, TimeUnit.SECONDS);
        JsonNode semesters = api.get("semesters").get(10, TimeUnit.SECONDS);
        Assumptions.assumeTrue(branches.isArray() && !branches.isEmpty(),
                "No branch exists in the isolated database.");
        Assumptions.assumeTrue(semesters.isArray() && !semesters.isEmpty(),
                "No semester exists in the isolated database.");

        String stamp = String.valueOf(System.currentTimeMillis());
        AdminModuleView subjectView = onFx(() ->
                new AdminModuleView(api, "SUBJECT_MANAGEMENT"));
        Stage subjectStage = show(subjectView);
        try {
            onFx(() -> null);
            Parent root = subjectView.getView();
            String code = "UI-" + stamp;
            onFx(() -> {
                findTextField(root, "Subject code").setText(code);
                findTextField(root, "Subject name").setText("Live UI Subject " + stamp);
                findTextField(root, "Credits").setText("3");
                findButton(root, "Add subject").fire();
                return null;
            });
            waitForStatus(root, "Subject created.");

            onFx(() -> {
                findTextField(root, "Search subject name or code").setText(code);
                return null;
            });
            onFx(() -> null);
            TextField editName = waitForCardTextField(root, "Live UI Subject " + stamp);
            assertNotNull(editName);
            onFx(() -> {
                editName.setText("Live UI Subject Updated " + stamp);
                TextField editCredits = findTextFieldInCard(root, "3");
                if (editCredits != null) editCredits.setText("4");
                Button save = findSaveForField(editName);
                assertNotNull(save);
                save.fire();
                return null;
            });
            waitForStatus(root, "Subject updated.");
        } finally {
            onFx(() -> {
                subjectStage.close();
                return null;
            });
        }

        AdminModuleView careerView = onFx(() ->
                new AdminModuleView(api, "CAREER_ROADMAP_MANAGEMENT"));
        Stage careerStage = show(careerView);
        try {
            onFx(() -> null);
            Parent root = careerView.getView();
            String careerName = "Live UI Career " + stamp;
            onFx(() -> {
                findTextField(root, "Career name").setText(careerName);
                findButton(root, "Add career").fire();
                return null;
            });
            waitForStatus(root, "Career created.");
            onFx(() -> {
                findTextField(root, "Search career name or description").setText(careerName);
                return null;
            });
            onFx(() -> null);
            TextField editName = waitForCardTextField(root, careerName);
            assertNotNull(editName);
            onFx(() -> {
                editName.setText("Live UI Career Updated " + stamp);
                Button save = findSaveForField(editName);
                assertNotNull(save);
                save.fire();
                return null;
            });
            waitForStatus(root, "Career updated.");
        } finally {
            onFx(() -> {
                careerStage.close();
                return null;
            });
        }

        AdminModuleView resourceView = onFx(() ->
                new AdminModuleView(api, "LEARNING_RESOURCE_MANAGEMENT"));
        Stage resourceStage = show(resourceView);
        try {
            onFx(() -> null);
            Parent root = resourceView.getView();
            String title = "Live UI Resource " + stamp;
            onFx(() -> {
                findTextField(root, "Resource title").setText(title);
                findComboBox(root, "Type").setValue("WEBSITE");
                findTextField(root, "URL").setText("not-a-url");
                findComboBox(root, "Difficulty").setValue("BEGINNER");
                findButton(root, "Add resource").fire();
                return null;
            });
            waitForStatus(root, "Enter a valid HTTP or HTTPS resource URL.");
            onFx(() -> {
                findTextField(root, "URL").setText("https://example.com/live-ui-" + stamp);
                findButton(root, "Add resource").fire();
                return null;
            });
            waitForStatus(root, "Learning resource created.");
            onFx(() -> {
                findTextField(root, "Search resource title or description").setText(title);
                return null;
            });
            onFx(() -> null);
            TextField editTitle = waitForCardTextField(root, title);
            assertNotNull(editTitle);
            onFx(() -> {
                editTitle.setText("Live UI Resource Updated " + stamp);
                Button save = findSaveForField(editTitle);
                assertNotNull(save);
                save.fire();
                return null;
            });
            waitForStatus(root, "Learning resource updated.");
        } finally {
            onFx(() -> {
                resourceStage.close();
                return null;
            });
        }
    }

    @Test
    void subjectCareerAndResourceCrudButtonsCallTheirAdminEndpoints()
            throws Exception {
        ObjectNode subjectData = subjectData();
        subjectData.set("subjects", MAPPER.readTree("""
                [{"subjectId":7,"branchId":1,"semesterId":1,"code":"CS101",
                  "name":"Existing Subject","credits":3.0,"description":"Existing"}]
                """));
        RecordingApi subjectApi = new RecordingApi(
                ADMIN_SESSION, subjectData, CompletableFuture.completedFuture(
                        MAPPER.createObjectNode()));
        AdminModuleView subjectView = onFx(() ->
                new AdminModuleView(subjectApi, "SUBJECT_MANAGEMENT"));
        Stage subjectStage = show(subjectView);
        try {
            Parent root = subjectView.getView();
            onFx(() -> {
                int requestsBeforeRefresh = subjectApi.getCount.get();
                findButton(root, "Refresh").fire();
                assertEquals(requestsBeforeRefresh + 3, subjectApi.getCount.get());
                return null;
            });
            waitForStatus(root, "Loaded from the server.");
            onFx(() -> {
                findTextField(root, "Subject code").setText("CS102");
                findTextField(root, "Subject name").setText("New Subject");
                findTextField(root, "Credits").setText("3");
                findButton(root, "Add subject").fire();
                return null;
            });
            waitForStatus(root, "Subject created.");
            assertEquals("subjects", subjectApi.lastPostPath);

            TextField subjectName = waitForCardTextField(root, "Existing Subject");
            onFx(() -> {
                subjectName.setText("Updated Subject");
                findSaveForField(subjectName).fire();
                return null;
            });
            waitForStatus(root, "Subject updated.");
            assertEquals("subjects/7", subjectApi.lastPutPath);

            Button deleteSubject = findDeleteForField(subjectName);
            onFx(() -> {
                scheduleDeleteConfirmation();
                deleteSubject.fire();
                return null;
            });
            waitForStatus(root, "Record deleted.");
            assertEquals("subjects/7", subjectApi.lastDeletePath);
        } finally {
            onFx(() -> {
                subjectStage.close();
                return null;
            });
        }

        ObjectNode careerData = MAPPER.createObjectNode();
        careerData.set("content", MAPPER.readTree("""
                {"careers":[{"careerId":3,"name":"Existing Career",
                             "description":"Existing"}],
                 "roadmaps":[],"resources":[],"skills":[]}
                """));
        careerData.set("users", MAPPER.createArrayNode());
        RecordingApi careerApi = new RecordingApi(
                ADMIN_SESSION, careerData, CompletableFuture.completedFuture(
                        MAPPER.createObjectNode()));
        AdminModuleView careerView = onFx(() ->
                new AdminModuleView(careerApi, "CAREER_ROADMAP_MANAGEMENT"));
        Stage careerStage = show(careerView);
        try {
            Parent root = careerView.getView();
            onFx(() -> {
                int requestsBeforeRefresh = careerApi.getCount.get();
                findButton(root, "Refresh").fire();
                assertEquals(requestsBeforeRefresh + 4, careerApi.getCount.get());
                return null;
            });
            waitForStatus(root, "Loaded from the server.");
            onFx(() -> {
                findTextField(root, "Search career name or description")
                        .setText("no matching career");
                return null;
            });
            Thread.sleep(200);
            assertTrue(onFx(() ->
                    findTextFieldInCard(root, "Existing Career") == null));
            onFx(() -> {
                findButton(root, "Clear Search").fire();
                return null;
            });
            assertNotNull(waitForCardTextField(root, "Existing Career"));
            onFx(() -> {
                findTextField(root, "Career name").setText("New Career");
                findButton(root, "Add career").fire();
                return null;
            });
            waitForStatus(root, "Career created.");
            assertEquals("content/careers", careerApi.lastPostPath);

            TextField careerName = waitForCardTextField(root, "Existing Career");
            onFx(() -> {
                careerName.setText("Updated Career");
                findSaveForField(careerName).fire();
                return null;
            });
            waitForStatus(root, "Career updated.");
            assertEquals("content/careers/3", careerApi.lastPutPath);

            Button deleteCareer = findDeleteForField(careerName);
            onFx(() -> {
                scheduleDeleteConfirmation();
                deleteCareer.fire();
                return null;
            });
            waitForStatus(root, "Record deleted.");
            assertEquals("content/careers/3", careerApi.lastDeletePath);
        } finally {
            onFx(() -> {
                careerStage.close();
                return null;
            });
        }

        ObjectNode resourceContent = MAPPER.createObjectNode();
        resourceContent.set("resources", MAPPER.readTree("""
                [{"resourceId":9,"title":"Existing Resource","type":"WEBSITE",
                  "url":"https://example.invalid/existing","description":"Existing",
                  "difficulty":"BEGINNER","verified":false}]
                """));
        resourceContent.set("skills", MAPPER.createArrayNode());
        ObjectNode resourceData = MAPPER.createObjectNode();
        resourceData.set("content", resourceContent);
        resourceData.set("subjects", MAPPER.createArrayNode());
        RecordingApi resourceApi = new RecordingApi(
                ADMIN_SESSION, resourceData, CompletableFuture.completedFuture(
                        MAPPER.createObjectNode()));
        AdminModuleView resourceView = onFx(() ->
                new AdminModuleView(resourceApi, "LEARNING_RESOURCE_MANAGEMENT"));
        Stage resourceStage = show(resourceView);
        try {
            Parent root = resourceView.getView();
            onFx(() -> {
                int requestsBeforeRefresh = resourceApi.getCount.get();
                findButton(root, "Refresh").fire();
                assertEquals(requestsBeforeRefresh + 2, resourceApi.getCount.get());
                return null;
            });
            waitForStatus(root, "Loaded from the server.");
            onFx(() -> {
                findTextField(root, "Resource title").setText("New Resource");
                findComboBox(root, "Type").setValue("WEBSITE");
                findTextField(root, "URL")
                        .setText("https://example.invalid/new-resource");
                findButton(root, "Add resource").fire();
                return null;
            });
            waitForStatus(root, "Learning resource created.");
            assertEquals("content/resources", resourceApi.lastPostPath);

            TextField resourceTitle =
                    waitForCardTextField(root, "Existing Resource");
            onFx(() -> {
                resourceTitle.setText("Updated Resource");
                findSaveForField(resourceTitle).fire();
                return null;
            });
            waitForStatus(root, "Learning resource updated.");
            assertEquals("content/resources/9", resourceApi.lastPutPath);

            Button deleteResource = findDeleteForField(resourceTitle);
            onFx(() -> {
                scheduleDeleteConfirmation();
                deleteResource.fire();
                return null;
            });
            waitForStatus(root, "Record deleted.");
            assertEquals("content/resources/9", resourceApi.lastDeletePath);
        } finally {
            onFx(() -> {
                resourceStage.close();
                return null;
            });
        }
    }

    @Test
    void invalidSemesterAndBranchInputsShowSpecificValidationMessages()
            throws Exception {
        AdminModuleView semesterView = onFx(() -> new AdminModuleView(
                new StubApi(ADMIN_SESSION, MAPPER.createArrayNode()),
                "SEMESTER_MANAGEMENT"
        ));
        Stage semesterStage = show(semesterView);
        try {
            onFx(() -> null);
            Parent root = semesterView.getView();
            onFx(() -> {
                findTextField(root, "Semester number (1-8)").setText("9");
                findButton(root, "Add semester").fire();
                return null;
            });
            assertEquals(
                    "Enter a semester number from 1 to 8.",
                    ((Label) root.lookup("#admin-status")).getText()
            );
        } finally {
            onFx(() -> {
                semesterStage.close();
                return null;
            });
        }

        AdminModuleView branchView = onFx(() -> new AdminModuleView(
                new StubApi(ADMIN_SESSION, MAPPER.createArrayNode()),
                "BRANCH_MANAGEMENT"
        ));
        Stage branchStage = show(branchView);
        try {
            onFx(() -> null);
            Parent root = branchView.getView();
            onFx(() -> {
                findTextField(root, "Branch name").setText("x".repeat(101));
                findTextField(root, "Branch code").setText("VALID");
                findButton(root, "Add branch").fire();
                return null;
            });
            assertEquals(
                    "Enter a branch name up to 100 characters and a code up to 20 characters.",
                    ((Label) root.lookup("#admin-status")).getText()
            );
        } finally {
            onFx(() -> {
                branchStage.close();
                return null;
            });
        }
    }

    @Test
    void invalidResourceUrlShowsSpecificValidationMessage() throws Exception {
        ObjectNode content = MAPPER.createObjectNode();
        content.set("resources", MAPPER.createArrayNode());
        content.set("skills", MAPPER.createArrayNode());
        ObjectNode data = MAPPER.createObjectNode();
        data.set("content", content);
        data.set("subjects", MAPPER.createArrayNode());

        AdminModuleView view = onFx(() -> new AdminModuleView(
                new StubApi(ADMIN_SESSION, data),
                "LEARNING_RESOURCE_MANAGEMENT"
        ));
        Stage stage = show(view);
        try {
            onFx(() -> null);
            Parent root = view.getView();
            onFx(() -> {
                findTextField(root, "Resource title").setText("Test Resource");
                findComboBox(root, "Type").setValue("WEBSITE");
                findTextField(root, "URL").setText("not-a-url");
                findComboBox(root, "Difficulty").setValue("BEGINNER");
                findButton(root, "Add resource").fire();
                return null;
            });
            assertEquals(
                    "Enter a valid HTTP or HTTPS resource URL.",
                    ((Label) root.lookup("#admin-status")).getText()
            );
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void invalidSubjectCreditsShowSpecificValidationMessage() throws Exception {
        AdminModuleView view = onFx(() -> new AdminModuleView(
                new StubApi(ADMIN_SESSION, subjectData()),
                "SUBJECT_MANAGEMENT"
        ));
        Stage stage = show(view);
        try {
            onFx(() -> null);
            Parent root = view.getView();
            onFx(() -> {
                findTextField(root, "Subject code").setText("TEST-101");
                findTextField(root, "Subject name").setText("Test Subject");
                findTextField(root, "Credits").setText("0");
                findButton(root, "Add subject").fire();
                return null;
            });
            assertEquals(
                    "Credits must be greater than 0, at most 99.9, and use no more than one decimal place.",
                    ((Label) root.lookup("#admin-status")).getText()
            );
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void subjectCreateSubmissionIsDisabledUntilTheRequestCompletes()
            throws Exception {
        ObjectNode data = subjectData();
        CompletableFuture<JsonNode> pending = new CompletableFuture<>();
        RecordingApi api = new RecordingApi(ADMIN_SESSION, data, pending);
        AdminModuleView view = onFx(() -> new AdminModuleView(
                api,
                "SUBJECT_MANAGEMENT"
        ));
        Stage stage = show(view);
        try {
            onFx(() -> null);
            Parent root = view.getView();
            Button createButton = findButton(root, "Add subject");
            onFx(() -> {
                findTextField(root, "Subject code").setText("TEST-101");
                findTextField(root, "Subject name").setText("Test Subject");
                findTextField(root, "Credits").setText("3");
                createButton.fire();
                createButton.fire();
                return null;
            });
            assertEquals(1, api.postCount.get());
            assertTrue(createButton.isDisabled());

            pending.complete(MAPPER.createObjectNode());
            onFx(() -> null);
            onFx(() -> null);
            assertTrue(!createButton.isDisabled());
            assertEquals("Subject created.", ((Label) root.lookup("#admin-status")).getText());
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void careerCreateSubmissionIsDisabledUntilTheRequestCompletes()
            throws Exception {
        ObjectNode data = MAPPER.createObjectNode();
        data.set("content", MAPPER.readTree("""
                {"careers":[],"roadmaps":[],"resources":[],"skills":[]}
                """));
        data.set("users", MAPPER.createArrayNode());
        CompletableFuture<JsonNode> pending = new CompletableFuture<>();
        RecordingApi api = new RecordingApi(ADMIN_SESSION, data, pending);
        AdminModuleView view = onFx(() -> new AdminModuleView(
                api,
                "CAREER_ROADMAP_MANAGEMENT"
        ));
        Stage stage = show(view);
        try {
            onFx(() -> null);
            Parent root = view.getView();
            Button createButton = findButton(root, "Add career");
            onFx(() -> {
                findTextField(root, "Career name").setText("Test Career");
                createButton.fire();
                createButton.fire();
                return null;
            });
            assertEquals(1, api.postCount.get());
            assertTrue(createButton.isDisabled());

            pending.complete(MAPPER.createObjectNode());
            onFx(() -> null);
            onFx(() -> null);
            assertTrue(!createButton.isDisabled());
            assertEquals("Career created.", ((Label) root.lookup("#admin-status")).getText());
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void skillCreateSubmissionShowsLoadingAndRejectsDuplicateRequests()
            throws Exception {
        JsonNode data = MAPPER.readTree("""
                [{"skillId":1,"name":"Existing Skill","category":"Engineering",
                  "description":"Existing"}]
                """);
        CompletableFuture<JsonNode> pending = new CompletableFuture<>();
        RecordingApi api = new RecordingApi(ADMIN_SESSION, data, pending);
        AdminModuleView view = onFx(() -> new AdminModuleView(
                api,
                "SKILLS_MANAGEMENT"
        ));
        Stage stage = show(view);
        try {
            onFx(() -> null);
            Parent root = view.getView();
            Button createButton = findButton(root, "Add skill");
            onFx(() -> {
                findTextField(root, "Skill name").setText("New Skill");
                createButton.fire();
                createButton.fire();
                return null;
            });
            assertEquals(1, api.postCount.get());
            assertTrue(createButton.isDisabled());
            assertTrue(root.lookup("#admin-module-loading").isVisible());

            pending.complete(MAPPER.createObjectNode());
            waitForStatus(root, "Skill created.");
            assertTrue(!root.lookup("#admin-module-loading").isVisible());
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void duplicateSemesterAndSkillRecordsAreRejectedBeforeSubmission()
            throws Exception {
        ObjectNode semesterData = MAPPER.createObjectNode();
        semesterData.set("semesters", MAPPER.readTree("""
                [{"semesterId":1,"semesterNumber":1}]
                """));
        RecordingApi semesterApi = new RecordingApi(
                ADMIN_SESSION,
                semesterData,
                new CompletableFuture<>()
        );
        AdminModuleView semesterView = onFx(() -> new AdminModuleView(
                semesterApi,
                "SEMESTER_MANAGEMENT"
        ));
        Stage semesterStage = show(semesterView);
        try {
            onFx(() -> {
                findTextField(semesterView.getView(), "Semester number (1-8)")
                        .setText("1");
                findButton(semesterView.getView(), "Add semester").fire();
                return null;
            });
            assertEquals(0, semesterApi.postCount.get());
            assertEquals(
                    "That semester number already exists.",
                    ((Label) semesterView.getView().lookup("#admin-status"))
                            .getText()
            );
        } finally {
            onFx(() -> {
                semesterStage.close();
                return null;
            });
        }

        JsonNode skills = MAPPER.readTree("""
                [{"skillId":8,"name":"Java","category":"Programming",
                  "description":"Existing skill"}]
                """);
        RecordingApi skillApi = new RecordingApi(
                ADMIN_SESSION,
                skills,
                new CompletableFuture<>()
        );
        AdminModuleView skillView = onFx(() -> new AdminModuleView(
                skillApi,
                "SKILLS_MANAGEMENT"
        ));
        Stage skillStage = show(skillView);
        try {
            onFx(() -> {
                findTextField(skillView.getView(), "Skill name").setText("java");
                findButton(skillView.getView(), "Add skill").fire();
                return null;
            });
            assertEquals(0, skillApi.postCount.get());
            assertEquals(
                    "A skill with this name already exists.",
                    ((Label) skillView.getView().lookup("#admin-status"))
                            .getText()
            );
        } finally {
            onFx(() -> {
                skillStage.close();
                return null;
            });
        }
    }

    @Test
    void duplicateResourceTitleAndUrlAreRejectedBeforeSubmission()
            throws Exception {
        ObjectNode content = MAPPER.createObjectNode();
        content.set("resources", MAPPER.readTree("""
                [{"resourceId":7,"title":"Existing Resource","type":"WEBSITE",
                  "url":"https://example.invalid/resource","description":"Existing",
                  "difficulty":"BEGINNER","verified":false,"skillId":null,
                  "subjectId":null}]
                """));
        content.set("skills", MAPPER.createArrayNode());
        ObjectNode data = MAPPER.createObjectNode();
        data.set("content", content);
        data.set("subjects", MAPPER.createArrayNode());
        RecordingApi api = new RecordingApi(
                ADMIN_SESSION,
                data,
                new CompletableFuture<>()
        );
        AdminModuleView view = onFx(() -> new AdminModuleView(
                api,
                "LEARNING_RESOURCE_MANAGEMENT"
        ));
        Stage stage = show(view);
        try {
            onFx(() -> {
                findTextField(view.getView(), "Resource title")
                        .setText(" existing resource ");
                findComboBox(view.getView(), "Type").setValue("WEBSITE");
                findTextField(view.getView(), "URL")
                        .setText("https://example.invalid/resource");
                findComboBox(view.getView(), "Difficulty").setValue("BEGINNER");
                findButton(view.getView(), "Add resource").fire();
                return null;
            });
            assertEquals(0, api.postCount.get());
            assertEquals(
                    "A learning resource with this title and URL already exists.",
                    ((Label) view.getView().lookup("#admin-status")).getText()
            );
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    @Test
    void largeSubjectAndCareerListsRenderInBoundedPages() throws Exception {
        ObjectNode subjectData = subjectData();
        for (int index = 1; index <= 512; index++) {
            ((com.fasterxml.jackson.databind.node.ArrayNode) subjectData.path("subjects"))
                    .addObject()
                    .put("subjectId", index)
                    .put("branchId", 1)
                    .put("semesterId", 1)
                    .put("code", "SUB-" + index)
                    .put("name", "Subject " + index)
                    .put("credits", 3)
                    .put("description", "Test subject");
        }
        AdminModuleView subjectView = onFx(() -> new AdminModuleView(
                new StubApi(ADMIN_SESSION, subjectData),
                "SUBJECT_MANAGEMENT"
        ));
        Stage subjectStage = show(subjectView);
        try {
            onFx(() -> null);
            Parent root = subjectView.getView();
            assertEquals(21, root.lookupAll(".admin-compact-card").size());
            assertTrue(root.lookupAll(".label").stream()
                    .map(node -> ((Label) node).getText())
                    .anyMatch("Page 1 of 26"::equals));
            Label pageLabel = root.lookupAll(".label").stream()
                    .map(node -> (Label) node)
                    .filter(label -> "Page 1 of 26".equals(label.getText()))
                    .findFirst()
                    .orElseThrow();
            TextField firstRow = findTextFieldByText(root, "SUB-1");
            assertTrue(childIndexUnder(root, pageLabel)
                    < childIndexUnder(root, firstRow));
            assertTrue(onFx(() -> findButton(root, "Previous").isDisabled()));
            for (int page = 2; page <= 26; page++) {
                onFx(() -> {
                    Button next = findButton(root, "Next");
                    assertNotNull(next);
                    assertFalse(next.isDisabled());
                    next.fire();
                    return null;
                });
            }
            assertTrue(root.lookupAll(".label").stream()
                    .map(node -> ((Label) node).getText())
                    .anyMatch("Page 26 of 26"::equals));
            assertEquals(13, root.lookupAll(".admin-compact-card").size());
            assertNotNull(findTextFieldByText(root, "SUB-512"));
            assertTrue(onFx(() -> findButton(root, "Next").isDisabled()));
            onFx(() -> {
                findButton(root, "Previous").fire();
                return null;
            });
            assertTrue(root.lookupAll(".label").stream()
                    .map(node -> ((Label) node).getText())
                    .anyMatch("Page 25 of 26"::equals));
            assertNotNull(findTextFieldByText(root, "SUB-481"));
            assertTrue(findTextFieldByText(root, "SUB-512") == null);
        } finally {
            onFx(() -> {
                subjectStage.close();
                return null;
            });
        }

        ObjectNode careerData = MAPPER.createObjectNode();
        ObjectNode content = MAPPER.createObjectNode();
        com.fasterxml.jackson.databind.node.ArrayNode careers =
                content.putArray("careers");
        for (int index = 1; index <= 349; index++) {
            careers.addObject()
                    .put("careerId", index)
                    .put("name", "Career " + index)
                    .put("description", "Test career");
        }
        content.set("roadmaps", MAPPER.createArrayNode());
        content.set("resources", MAPPER.createArrayNode());
        content.set("skills", MAPPER.createArrayNode());
        careerData.set("content", content);
        careerData.set("users", MAPPER.createArrayNode());
        AdminModuleView careerView = onFx(() -> new AdminModuleView(
                new StubApi(ADMIN_SESSION, careerData),
                "CAREER_ROADMAP_MANAGEMENT"
        ));
        Stage careerStage = show(careerView);
        try {
            onFx(() -> null);
            Parent root = careerView.getView();
            assertEquals(22, root.lookupAll(".admin-compact-card").size());
            assertTrue(root.lookupAll(".label").stream()
                    .map(node -> ((Label) node).getText())
                    .anyMatch("Page 1 of 18"::equals));
        } finally {
            onFx(() -> {
                careerStage.close();
                return null;
            });
        }
    }

    @Test
    void resourceAndRoadmapListsPaginateNullReferencesAndSearchAllRows()
            throws Exception {
        ObjectNode resourceData = MAPPER.createObjectNode();
        ObjectNode resourceContent = MAPPER.createObjectNode();
        com.fasterxml.jackson.databind.node.ArrayNode resources =
                resourceContent.putArray("resources");
        for (int index = 1; index <= 45; index++) {
            var resource = resources.addObject()
                    .put("resourceId", index)
                    .put("title", "Resource " + index)
                    .put("type", "WEBSITE")
                    .put("url", "https://example.invalid/" + index)
                    .put("description", "Test resource")
                    .put("difficulty", "BEGINNER")
                    .put("verified", false);
            if (index == 1) {
                resource.putNull("skillId");
                resource.putNull("subjectId");
            } else {
                resource.put("skillId", 1);
                resource.put("subjectId", 1);
            }
        }
        resourceContent.set("skills", MAPPER.createArrayNode());
        resourceData.set("content", resourceContent);
        resourceData.set("subjects", MAPPER.createArrayNode());
        AdminModuleView resourceView = onFx(() -> new AdminModuleView(
                new StubApi(ADMIN_SESSION, resourceData),
                "LEARNING_RESOURCE_MANAGEMENT"
        ));
        Stage resourceStage = show(resourceView);
        try {
            onFx(() -> null);
            Parent root = resourceView.getView();
            assertEquals(21, root.lookupAll(".admin-compact-card").size());
            assertTrue(root.lookupAll(".label").stream()
                    .map(node -> ((Label) node).getText())
                    .anyMatch("Page 1 of 3"::equals));

            onFx(() -> {
                findTextField(root, "Search resource title or description")
                        .setText("Resource 41");
                return null;
            });
            assertNotNull(waitForCardTextField(root, "Resource 41"));
            assertEquals(2, root.lookupAll(".admin-compact-card").size());
        } finally {
            onFx(() -> {
                resourceStage.close();
                return null;
            });
        }

        ObjectNode roadmapData = MAPPER.createObjectNode();
        ObjectNode roadmapContent = MAPPER.createObjectNode();
        roadmapContent.set("careers", MAPPER.readTree("""
                [{"careerId":1,"name":"Engineering","description":"Career"}]
                """));
        com.fasterxml.jackson.databind.node.ArrayNode roadmaps =
                roadmapContent.putArray("roadmaps");
        com.fasterxml.jackson.databind.node.ArrayNode roadmapItems =
                roadmapContent.putArray("roadmapItems");
        for (int index = 1; index <= 41; index++) {
            roadmaps.addObject()
                    .put("roadmapId", index)
                    .put("userId", 42)
                    .put("userName", "Student")
                    .put("title", "Roadmap " + index)
                    .put("careerPath", "Engineering")
                    .put("description", "Test roadmap")
                    .put("status", "ACTIVE");
            var item = roadmapItems.addObject()
                    .put("itemId", index)
                    .put("roadmapId", 1)
                    .put("title", "Roadmap Item " + index)
                    .put("description", "Test roadmap item")
                    .put("sequenceOrder", index)
                    .put("status", "PENDING")
                    .put("estimatedMinutes", 30);
            item.putNull("skillId");
            item.putNull("subjectId");
            item.putNull("targetDate");
        }
        roadmapContent.set("resources", MAPPER.createArrayNode());
        roadmapContent.set("skills", MAPPER.createArrayNode());
        roadmapData.set("content", roadmapContent);
        roadmapData.set("subjects", MAPPER.createArrayNode());
        roadmapData.set("users", MAPPER.readTree("""
                [{"userId":42,"name":"Student","email":"student@example.invalid","role":"STUDENT"}]
                """));
        AdminModuleView roadmapView = onFx(() -> new AdminModuleView(
                new StubApi(ADMIN_SESSION, roadmapData),
                "CAREER_ROADMAP_MANAGEMENT"
        ));
        Stage roadmapStage = show(roadmapView);
        try {
            onFx(() -> null);
            Parent root = roadmapView.getView();
            assertEquals(2, root.lookupAll(".label").stream()
                    .map(node -> ((Label) node).getText())
                    .filter("Page 1 of 3"::equals)
                    .count());

            onFx(() -> {
                findTextField(root, "Search roadmap item title or description")
                        .setText("Roadmap Item 41");
                return null;
            });
            assertNotNull(waitForCardTextField(root, "Roadmap Item 41"));
        } finally {
            onFx(() -> {
                roadmapStage.close();
                return null;
            });
        }
    }

    private static TextField findTextField(Parent root, String prompt) {
        for (javafx.scene.Node node : root.lookupAll(".text-field")) {
            TextField field = (TextField) node;
            if (prompt.equals(field.getPromptText())) return field;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static javafx.scene.control.ComboBox<String> findComboBox(
            Parent root,
            String prompt) {
        for (javafx.scene.Node node : root.lookupAll(".combo-box")) {
            javafx.scene.control.ComboBox<String> choice =
                    (javafx.scene.control.ComboBox<String>) node;
            if (prompt.equals(choice.getPromptText())) return choice;
        }
        return null;
    }

    private static TextField findTextFieldByText(Parent root, String text) {
        for (javafx.scene.Node node : root.lookupAll(".text-field")) {
            TextField field = (TextField) node;
            if (text.equals(field.getText())) return field;
        }
        return null;
    }

    private static int childIndexUnder(Parent root, javafx.scene.Node node) {
        javafx.scene.Node child = node;
        while (child.getParent() != null && child.getParent() != root) {
            child = child.getParent();
        }
        return root.getChildrenUnmodifiable().indexOf(child);
    }

    private TextField waitForCardTextField(Parent root, String text) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            TextField field = onFx(() -> findTextFieldInCard(root, text));
            if (field != null) return field;
            Thread.sleep(100);
        }
        return null;
    }

    private static TextField findTextFieldInCard(Parent root, String text) {
        for (javafx.scene.Node node : root.lookupAll(".text-field")) {
            if (!(node instanceof TextField field)
                    || !text.equals(field.getText())) continue;
            javafx.scene.Node parent = field.getParent();
            while (parent != null) {
                if (parent.getStyleClass().contains("admin-compact-card")) {
                    return field;
                }
                parent = parent.getParent();
            }
        }
        return null;
    }

    private static Button findSaveForField(TextField field) {
        javafx.scene.Node node = field;
        while (node != null) {
            if (node.getStyleClass().contains("admin-compact-card")) {
                for (javafx.scene.Node child : node.lookupAll(".button")) {
                    if (child instanceof Button button
                            && "Save".equals(button.getText())) {
                        return button;
                    }
                }
                return null;
            }
            node = node.getParent();
        }
        return null;
    }

    private static Button findDeleteForField(TextField field) {
        javafx.scene.Node node = field;
        while (node != null) {
            if (node.getStyleClass().contains("admin-compact-card")) {
                for (javafx.scene.Node child : node.lookupAll(".button")) {
                    if (child instanceof Button button
                            && "Delete".equals(button.getText())) {
                        return button;
                    }
                }
                return null;
            }
            node = node.getParent();
        }
        return null;
    }

    private static void scheduleDeleteConfirmation() {
        Platform.runLater(() -> {
            for (Window window : Window.getWindows()) {
                if (!window.isShowing() || window.getScene() == null) continue;
                javafx.scene.Node root = window.getScene().getRoot();
                if (!(root instanceof DialogPane dialogPane)
                        || !dialogPane.getButtonTypes().contains(ButtonType.CANCEL)) {
                    continue;
                }
                ((Button) dialogPane.lookupButton(ButtonType.OK)).fire();
                return;
            }
        });
    }

    private void waitForStatus(Parent root, String expected) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        while (System.nanoTime() < deadline) {
            String text = onFx(() -> ((Label) root.lookup("#admin-status")).getText());
            if (expected.equals(text) || text.contains(expected)) return;
            Thread.sleep(100);
        }
        String text = onFx(() -> ((Label) root.lookup("#admin-status")).getText());
        throw new AssertionError(
                "Expected status containing '" + expected + "' but was '" + text + "'"
        );
    }

    private static Button findButton(Parent root, String text) {
        for (javafx.scene.Node node : root.lookupAll(".button")) {
            Button button = (Button) node;
            if (text.equals(button.getText())) return button;
        }
        return null;
    }

    private static Stage show(AdminModuleView view) throws Exception {
        return onFx(() -> {
            Stage stage = new Stage();
            stage.setScene(new Scene(view.getView(), 1120, 720));
            stage.show();
            view.getView().applyCss();
            view.getView().layout();
            return stage;
        });
    }

    private static Stage showDashboard(AdminDashboardView view) throws Exception {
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

    private static final class StubApi extends AdminModuleApiService {
        private final JsonNode data;

        private StubApi(AuthSession session, JsonNode data) {
            super(session);
            this.data = data;
        }

        @Override
        public CompletableFuture<JsonNode> get(String path) {
            JsonNode response = switch (path) {
                case "content" -> data.path("content");
                case "content/roadmap-items" ->
                        data.path("content").path("roadmapItems");
                case "subjects" -> data.path("subjects");
                case "branches" -> data.path("branches");
                case "semesters" -> data.path("semesters");
                case "users" -> data.path("users");
                default -> data;
            };
            return CompletableFuture.completedFuture(response);
        }
    }

    private static ObjectNode subjectData() throws Exception {
        ObjectNode data = MAPPER.createObjectNode();
        data.set("subjects", MAPPER.createArrayNode());
        data.set("branches", MAPPER.readTree("""
                [{"branchId":1,"name":"Computer Science","code":"CSE"}]
                """));
        data.set("semesters", MAPPER.readTree("""
                [{"semesterId":1,"semesterNumber":1}]
                """));
        return data;
    }

    private static final class RecordingApi extends AdminModuleApiService {
        private final JsonNode data;
        private final CompletableFuture<JsonNode> pending;
        private final AtomicInteger postCount = new AtomicInteger();
        private final AtomicInteger getCount = new AtomicInteger();
        private volatile String lastPostPath;
        private volatile String lastPutPath;
        private volatile String lastDeletePath;

        private RecordingApi(
                AuthSession session,
                JsonNode data,
                CompletableFuture<JsonNode> pending) {
            super(session);
            this.data = data;
            this.pending = pending;
        }

        @Override
        public CompletableFuture<JsonNode> get(String path) {
            getCount.incrementAndGet();
            return CompletableFuture.completedFuture(switch (path) {
                case "content" -> data.path("content");
                case "content/roadmap-items" ->
                        data.path("content").path("roadmapItems");
                case "subjects" -> data.path("subjects");
                case "branches" -> data.path("branches");
                case "semesters" -> data.path("semesters");
                case "users" -> data.path("users");
                default -> data;
            });
        }

        @Override
        public CompletableFuture<JsonNode> post(String path, String json) {
            postCount.incrementAndGet();
            lastPostPath = path;
            return pending;
        }

        @Override
        public CompletableFuture<JsonNode> put(String path, String json) {
            lastPutPath = path;
            return CompletableFuture.completedFuture(MAPPER.createObjectNode());
        }

        @Override
        public CompletableFuture<JsonNode> delete(String path) {
            lastDeletePath = path;
            return CompletableFuture.completedFuture(MAPPER.createObjectNode());
        }
    }
}
