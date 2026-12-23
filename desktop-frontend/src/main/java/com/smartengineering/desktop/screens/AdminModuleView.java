package com.smartengineering.desktop.screens;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.AdminModuleApiService;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AdminModuleView {
    private static final Logger LOGGER =
            Logger.getLogger(AdminModuleView.class.getName());
    private static final int PAGE_SIZE = 20;
    private final AdminModuleApiService api;
    private final String module;
    private final VBox root;
    private final VBox content = new VBox(14);
    private final Label status = new Label();
    private final ProgressIndicator loadingIndicator = new ProgressIndicator();
    private final PauseTransition searchDebounce =
            new PauseTransition(Duration.millis(120));
    private final ObjectMapper mapper = new ObjectMapper();
    private JsonNode lastBody;
    private long loadGeneration;
    private boolean loadInProgress;
    private boolean mutationInProgress;
    private String pendingSuccessMessage;
    private int subjectPage;
    private int semesterPage;
    private int careerPage;
    private int roadmapPage;
    private int roadmapItemPage;
    private int skillPage;
    private int resourcePage;

    private final TextField userSearch = textField("Search name or email", 220);
    private final ComboBox<String> userRole = new ComboBox<>();
    private final TextField branchSearch = textField("Search branch name or code", 220);
    private final TextField semesterSearch = textField("Search semester number", 220);
    private final TextField subjectSearch = textField("Search subject name or code", 220);
    private final ComboBox<String> subjectBranch = new ComboBox<>();
    private final ComboBox<String> subjectSemester = new ComboBox<>();
    private final TextField careerSearch = textField("Search career name or description", 220);
    private final TextField roadmapSearch = textField(
            "Search roadmap title, career, student, or description",
            300
    );
    private final ComboBox<String> roadmapStatus = choice(
            "ALL", "ACTIVE", "PAUSED", "COMPLETED");
    private final TextField roadmapItemSearch =
            textField("Search roadmap item title or description", 280);
    private final ComboBox<String> roadmapItemStatus = choice(
            "ALL", "PENDING", "IN_PROGRESS", "COMPLETED");
    private final TextField skillSearch = textField("Search skill name, category, or description", 250);
    private final ComboBox<String> skillCategory = new ComboBox<>();
    private final TextField resourceSearch = textField("Search resource title or description", 250);
    private final ComboBox<String> resourceSkill = new ComboBox<>();
    private final ComboBox<String> resourceSubject = new ComboBox<>();
    private final TextField activitySearch = textField("Search activity type or description", 260);
    private final ComboBox<String> activityType = new ComboBox<>();

    public AdminModuleView(AuthSession session, String module) {
        this(new AdminModuleApiService(session), module);
    }

    AdminModuleView(AdminModuleApiService api, String module) {
        this.api = api;
        this.module = module;
        content.setPadding(new Insets(24, 28, 30, 28));
        content.setFillWidth(true);
        content.getStyleClass().addAll("admin-page-content", "admin-scroll", "screen-root");
        root = content;
        searchDebounce.setOnFinished(event -> rerenderFiltered());
        configureFilterListeners();
        load();
    }

    public Parent getView() {
        return root;
    }

    private void configureFilterListeners() {
        userSearch.textProperty().addListener(
                (obs, oldValue, value) -> scheduleFilteredRender());
        branchSearch.textProperty().addListener(
                (obs, oldValue, value) -> scheduleFilteredRender());
        semesterSearch.textProperty().addListener((obs, oldValue, value) -> {
            semesterPage = 0;
            scheduleFilteredRender();
        });
        subjectSearch.textProperty().addListener((obs, oldValue, value) -> {
            subjectPage = 0;
            scheduleFilteredRender();
        });
        careerSearch.textProperty().addListener((obs, oldValue, value) -> {
            careerPage = 0;
            scheduleFilteredRender();
        });
        roadmapSearch.textProperty().addListener((obs, oldValue, value) -> {
            roadmapPage = 0;
            scheduleFilteredRender();
        });
        roadmapStatus.setOnAction(event -> {
            roadmapPage = 0;
            rerenderFiltered();
        });
        roadmapItemSearch.textProperty().addListener((obs, oldValue, value) -> {
            roadmapItemPage = 0;
            scheduleFilteredRender();
        });
        roadmapItemStatus.setOnAction(event -> {
            roadmapItemPage = 0;
            rerenderFiltered();
        });
        skillSearch.textProperty().addListener((obs, oldValue, value) -> {
            skillPage = 0;
            scheduleFilteredRender();
        });
        resourceSearch.textProperty().addListener((obs, oldValue, value) -> {
            resourcePage = 0;
            scheduleFilteredRender();
        });
        activitySearch.textProperty().addListener(
                (obs, oldValue, value) -> scheduleFilteredRender());
        userRole.setOnAction(event -> rerenderFiltered());
        subjectBranch.setOnAction(event -> {
            subjectPage = 0;
            rerenderFiltered();
        });
        subjectSemester.setOnAction(event -> {
            subjectPage = 0;
            rerenderFiltered();
        });
        skillCategory.setOnAction(event -> {
            skillPage = 0;
            rerenderFiltered();
        });
        resourceSkill.setOnAction(event -> {
            resourcePage = 0;
            rerenderFiltered();
        });
        resourceSubject.setOnAction(event -> {
            resourcePage = 0;
            rerenderFiltered();
        });
        activityType.setOnAction(event -> rerenderFiltered());
    }

    private void load() {
        if (loadInProgress) return;
        searchDebounce.stop();
        loadInProgress = true;
        long generation = ++loadGeneration;
        renderHeader("Loading " + title().toLowerCase(Locale.ROOT) + "...", false);
        try {
            CompletableFuture<JsonNode> request = switch (module) {
                case "SUBJECT_MANAGEMENT" -> combined(
                        api.get("subjects"),
                        api.get("branches"),
                        api.get("semesters"),
                        "subjects", "branches", "semesters"
                );
                case "CAREER_ROADMAP_MANAGEMENT" -> combined(
                        api.get("content"),
                        api.get("users"),
                        api.get("subjects"),
                        api.get("content/roadmap-items"),
                        "content", "users", "subjects", "roadmapItems"
                );
                case "LEARNING_RESOURCE_MANAGEMENT" -> combined(
                        api.get("content"),
                        api.get("subjects"),
                        "content", "subjects"
                );
                case "USER_MANAGEMENT" -> api.get("users");
                case "BRANCH_MANAGEMENT" -> api.get("branches");
                case "SEMESTER_MANAGEMENT" -> api.get("semesters");
                case "SKILLS_MANAGEMENT" -> api.get("skills");
                case "ANALYTICS" -> api.get("analytics");
                case "ACTIVITY_LOGS" -> api.get("activity");
                case "REPORTS" -> api.get("reports/summary");
                default -> CompletableFuture.failedFuture(
                        new IllegalArgumentException("Unsupported admin module.")
                );
            };
            request.whenComplete((body, error) -> {
                if (error != null) {
                    LOGGER.log(Level.SEVERE,
                            "Admin module load failed: " + module,
                            error);
                }
                Platform.runLater(() -> {
                    if (generation != loadGeneration) return;
                    loadInProgress = false;
                    render(body, error);
                });
            });
        } catch (RuntimeException exception) {
            loadInProgress = false;
            LOGGER.log(Level.SEVERE,
                    "Could not start loading Admin module " + module,
                    exception);
            renderHeader("Could not load " + title() + ".", true);
            content.getChildren().add(emptyCard(
                    exception.getMessage() == null
                            ? exception.getClass().getName()
                            : exception.getMessage()));
            showModuleError(exception);
        }
    }

    private CompletableFuture<JsonNode> combined(
            CompletableFuture<JsonNode> first,
            CompletableFuture<JsonNode> second,
            String firstName,
            String secondName) {
        return CompletableFuture.allOf(first, second).thenApply(ignored -> {
            ObjectNode combined = mapper.createObjectNode();
            combined.set(firstName, first.join());
            combined.set(secondName, second.join());
            return combined;
        });
    }

    private CompletableFuture<JsonNode> combined(
            CompletableFuture<JsonNode> first,
            CompletableFuture<JsonNode> second,
            CompletableFuture<JsonNode> third,
            String firstName,
            String secondName,
            String thirdName) {
        return CompletableFuture.allOf(first, second, third).thenApply(ignored -> {
            ObjectNode combined = mapper.createObjectNode();
            combined.set(firstName, first.join());
            combined.set(secondName, second.join());
            combined.set(thirdName, third.join());
            return combined;
        });
    }

    private CompletableFuture<JsonNode> combined(
            CompletableFuture<JsonNode> first,
            CompletableFuture<JsonNode> second,
            CompletableFuture<JsonNode> third,
            CompletableFuture<JsonNode> fourth,
            String firstName,
            String secondName,
            String thirdName,
            String fourthName) {
        return CompletableFuture.allOf(first, second, third, fourth)
                .thenApply(ignored -> {
                    ObjectNode combined = mapper.createObjectNode();
                    combined.set(firstName, first.join());
                    combined.set(secondName, second.join());
                    combined.set(thirdName, third.join());
                    combined.set(fourthName, fourth.join());
                    return combined;
                });
    }

    private void render(JsonNode body, Throwable error) {
        if (error != null) {
            pendingSuccessMessage = null;
            String message = AdminModuleApiService.userMessage(error);
            renderHeader(message, true);
            content.getChildren().add(emptyCard(
                    "The requested data could not be loaded. Retry to refresh the server data."
            ));
            showModuleError(error);
            return;
        }
        if (body == null) {
            renderHeader("The server returned an invalid response.", true);
            content.getChildren().add(emptyCard("No usable data was returned."));
            return;
        }
        lastBody = body;
        renderHeader("Loaded from the server.", false);
        try {
            renderModule(body);
        } catch (RuntimeException exception) {
            pendingSuccessMessage = null;
            LOGGER.log(Level.SEVERE,
                    "Could not render Admin module " + module,
                    exception);
            renderHeader("Could not display " + title() + ".", true);
            content.getChildren().add(emptyCard(
                    exception.getMessage() == null
                            ? exception.getClass().getName()
                            : exception.getMessage()));
            showModuleError(exception);
            return;
        }
        if (pendingSuccessMessage != null) {
            setStatus(pendingSuccessMessage, false);
            pendingSuccessMessage = null;
        }
    }

    private int lastPage(int itemCount) {
        return Math.max(0, (itemCount - 1) / PAGE_SIZE);
    }

    private HBox pageControls(
            int itemCount,
            int page,
            java.util.function.IntConsumer setPage) {
        Button previous = button("Previous", "admin-refresh-button");
        previous.setDisable(page == 0);
        previous.setOnAction(event -> {
            setPage.accept(page - 1);
            rerenderFiltered();
        });
        Button next = button("Next", "admin-refresh-button");
        next.setDisable((page + 1) * PAGE_SIZE >= itemCount);
        next.setOnAction(event -> {
            setPage.accept(page + 1);
            rerenderFiltered();
        });
        Label position = new Label(
                "Page " + (page + 1) + " of " + (lastPage(itemCount) + 1)
        );
        position.getStyleClass().add("admin-status-muted");
        HBox controls = new HBox(10, previous, position, next);
        controls.setAlignment(Pos.CENTER_RIGHT);
        return controls;
    }

    private void rerenderFiltered() {
        if (lastBody == null) return;
        searchDebounce.stop();
        Node focused = content.getScene() == null
                ? null
                : content.getScene().getFocusOwner();
        int caret = focused instanceof TextInputControl input
                ? input.getCaretPosition()
                : -1;
        renderHeader("Loaded from the server.", false);
        renderModule(lastBody);
        if (focused instanceof TextInputControl input && caret >= 0) {
            Platform.runLater(() -> {
                if (input.getScene() != null) {
                    input.requestFocus();
                    input.positionCaret(Math.min(caret, input.getLength()));
                }
            });
        }
    }

    private void scheduleFilteredRender() {
        searchDebounce.stop();
        searchDebounce.playFromStart();
    }

    private void renderHeader(String message, boolean error) {
        content.getChildren().clear();
        Label heading = new Label(title());
        heading.setId("admin-module-title");
        heading.getStyleClass().add("admin-welcome-title");

        status.setText(message);
        status.setId("admin-status");
        status.getStyleClass().removeAll(
                "admin-status-success",
                "admin-status-error"
        );
        status.getStyleClass().add(error
                ? "admin-status-error"
                : "admin-status-success");

        Button refresh = button("Refresh", "admin-refresh-button");
        refresh.setOnAction(event -> load());
        Button retry = button("Retry", "admin-retry-button");
        retry.setOnAction(event -> load());
        retry.setVisible(error);
        retry.setManaged(error);

        loadingIndicator.setId("admin-module-loading");
        loadingIndicator.setMaxSize(18, 18);
        loadingIndicator.setVisible(loadInProgress || mutationInProgress);
        loadingIndicator.setManaged(loadInProgress || mutationInProgress);
        FlowPane actions = new FlowPane(8, 8, loadingIndicator, refresh, retry);
        actions.setPrefWrapLength(900);
        content.getChildren().addAll(heading, status, actions);
    }

    private void renderModule(JsonNode body) {
        switch (module) {
            case "USER_MANAGEMENT" -> renderUsers(body);
            case "BRANCH_MANAGEMENT" -> renderBranches(body);
            case "SEMESTER_MANAGEMENT" -> renderSemesters(body);
            case "SUBJECT_MANAGEMENT" -> renderSubjects(body);
            case "CAREER_ROADMAP_MANAGEMENT" -> renderCareersAndRoadmaps(body);
            case "SKILLS_MANAGEMENT" -> renderSkills(body);
            case "LEARNING_RESOURCE_MANAGEMENT" -> renderLearningResources(body);
            case "ANALYTICS" -> renderAnalytics(body);
            case "ACTIVITY_LOGS" -> renderActivity(body);
            case "REPORTS" -> renderReport(body);
            default -> content.getChildren().add(emptyCard("Unsupported admin module."));
        }
    }

    private void renderUsers(JsonNode users) {
        userRole.getItems().setAll("ALL", "ADMIN", "STUDENT");
        if (!userRole.getItems().contains(userRole.getValue())) userRole.setValue("ALL");
        Button clear = button("Clear Filters", "admin-refresh-button");
        clear.setOnAction(event -> {
            userSearch.clear();
            userRole.setValue("ALL");
        });
        content.getChildren().add(filterRow(userSearch, userRole, clear));

        TextField name = textField("New user name", 190);
        TextField email = textField("New user email", 220);
        TextField password = textField("Temporary password", 190);
        ComboBox<String> role = choice("STUDENT", "ADMIN");
        role.setValue("STUDENT");
        Button create = button("Create user", "admin-refresh-button");
        create.setOnAction(event -> {
            if (name.getText().isBlank()
                    || email.getText().isBlank()
                    || password.getText().length() < 8) {
                setStatus("Enter a name, email, and password of at least 8 characters.", true);
                return;
            }
            api.post("users", json(
                    "name", name.getText(),
                    "email", email.getText(),
                    "password", password.getText(),
                    "role", role.getValue()
            )).whenComplete((ignored, error) -> Platform.runLater(() ->
                    completeMutation(error, "User created.", "Could not create the user.")));
        });
        content.getChildren().add(formRow(name, email, password, role, create));

        if (!users.isArray()) {
            content.getChildren().add(emptyCard("No user data was returned."));
            return;
        }
        boolean matched = false;
        for (JsonNode user : users) {
            String nameValue = user.path("name").asText();
            String emailValue = user.path("email").asText();
            String roleValue = user.path("role").asText();
            if (!AdminModuleSupport.containsAny(new String[]{nameValue, emailValue}, userSearch.getText())
                    || !AdminModuleSupport.matchesRole(roleValue, userRole.getValue())) continue;
            matched = true;
            TextField editName = textField("Name", 190);
            editName.setText(nameValue);
            TextField editEmail = textField("Email", 220);
            editEmail.setText(emailValue);
            ComboBox<String> editRole = choice("STUDENT", "ADMIN");
            editRole.setValue(roleValue);
            long userId = user.path("userId").asLong();
            Button details = button("Save details", "admin-refresh-button");
            details.setOnAction(event -> api.put("users/" + userId, json(
                    "name", editName.getText(),
                    "email", editEmail.getText()
            )).whenComplete((ignored, error) -> Platform.runLater(() ->
                    completeMutation(error, "User details updated.", "Could not update user details."))));
            Button roleButton = button("Save role", "admin-refresh-button");
            roleButton.setOnAction(event -> api.put("users/" + userId + "/role", json(
                    "role", editRole.getValue()
            )).whenComplete((ignored, error) -> Platform.runLater(() ->
                    completeMutation(error, "User role updated.", "Could not update the role."))));
            Button delete = deleteButton("user", () -> api.delete("users/" + userId));
            content.getChildren().add(card(editName, editEmail, editRole, details, roleButton, delete));
        }
        if (!matched) content.getChildren().add(emptyCard("No users match the selected filters."));
    }

    private void renderBranches(JsonNode branches) {
        Button clear = button("Clear Search", "admin-refresh-button");
        clear.setOnAction(event -> branchSearch.clear());
        content.getChildren().add(filterRow(branchSearch, clear));
        TextField name = textField("Branch name", 220);
        TextField code = textField("Branch code", 140);
        Button create = button("Add branch", "admin-refresh-button");
        create.setOnAction(event -> {
            if (name.getText().isBlank()
                    || name.getText().length() > 100
                    || code.getText().isBlank()
                    || code.getText().length() > 20) {
                setStatus("Enter a branch name up to 100 characters and a code up to 20 characters.",
                        true);
                return;
            }
            api.post("branches", json("name", name.getText(), "code", code.getText()))
                    .whenComplete((ignored, error) -> Platform.runLater(() ->
                            completeMutation(error, "Branch created.", "Could not create the branch.")));
        });
        content.getChildren().add(formRow(name, code, create));
        if (!branches.isArray()) {
            content.getChildren().add(emptyCard("No branch data was returned."));
            return;
        }
        boolean matched = false;
        for (JsonNode branch : branches) {
            if (!AdminModuleSupport.containsAny(new String[]{
                    branch.path("name").asText(),
                    branch.path("code").asText()
            }, branchSearch.getText())) continue;
            matched = true;
            TextField editName = textField("Branch name", 220);
            editName.setText(branch.path("name").asText());
            TextField editCode = textField("Branch code", 140);
            editCode.setText(branch.path("code").asText());
            int branchId = branch.path("branchId").asInt();
            Button save = button("Save", "admin-refresh-button");
            save.setOnAction(event -> api.put("branches/" + branchId, json(
                    "name", editName.getText(),
                    "code", editCode.getText()
            )).whenComplete((ignored, error) -> Platform.runLater(() ->
                    completeMutation(error, "Branch updated.", "Could not update the branch."))));
            content.getChildren().add(card(editName, editCode, save,
                    deleteButton("branch", () -> api.delete("branches/" + branchId))));
        }
        if (!matched) content.getChildren().add(emptyCard("No branches match the search."));
    }

    private void renderSemesters(JsonNode semesters) {
        Button clear = button("Clear Search", "admin-refresh-button");
        clear.setOnAction(event -> semesterSearch.clear());
        content.getChildren().add(filterRow(semesterSearch, clear));
        TextField number = textField("Semester number (1-8)", 180);
        Button create = button("Add semester", "admin-refresh-button");
        create.setOnAction(event -> {
            try {
                int value = Integer.parseInt(number.getText());
                if (value < 1 || value > 8) {
                    setStatus("Enter a semester number from 1 to 8.", true);
                    return;
                }
                if (containsSemester(semesters, value, null)) {
                    setStatus("That semester number already exists.", true);
                    return;
                }
                submitMutation(
                        create,
                        () -> api.post("semesters", json("semesterNumber", value)),
                        "Semester created.",
                        "Could not create the semester."
                );
            } catch (NumberFormatException exception) {
                setStatus("Enter a valid semester number from 1 to 8.", true);
            }
        });
        content.getChildren().add(formRow(number, create));
        if (!semesters.isArray()) {
            content.getChildren().add(emptyCard("No semester data was returned."));
            return;
        }
        java.util.List<JsonNode> matches = new java.util.ArrayList<>();
        for (JsonNode semester : semesters) {
            String value = String.valueOf(semester.path("semesterNumber").asInt());
            if (!AdminModuleSupport.contains(value, semesterSearch.getText())) continue;
            matches.add(semester);
        }
        if (matches.isEmpty()) {
            content.getChildren().add(emptyCard("No semesters match the search."));
            return;
        }
        semesterPage = Math.min(semesterPage, lastPage(matches.size()));
        int first = semesterPage * PAGE_SIZE;
        int end = Math.min(first + PAGE_SIZE, matches.size());
        for (int index = first; index < end; index++) {
            JsonNode semester = matches.get(index);
            int currentNumber = semester.path("semesterNumber").asInt();
            TextField editNumber = textField("Semester number", 180);
            editNumber.setText(String.valueOf(currentNumber));
            int semesterId = semester.path("semesterId").asInt();
            Button save = button("Save", "admin-refresh-button");
            save.setOnAction(event -> {
                try {
                    int editedValue = Integer.parseInt(editNumber.getText());
                    if (editedValue < 1 || editedValue > 8) {
                        setStatus("Enter a semester number from 1 to 8.", true);
                        return;
                    }
                    if (containsSemester(semesters, editedValue, semesterId)) {
                        setStatus("That semester number already exists.", true);
                        return;
                    }
                    submitMutation(
                            save,
                            () -> api.put("semesters/" + semesterId,
                                    json("semesterNumber", editedValue)),
                            "Semester updated.",
                            "Could not update the semester."
                    );
                } catch (NumberFormatException exception) {
                    setStatus("Enter a valid semester number from 1 to 8.", true);
                }
            });
            content.getChildren().add(card(editNumber, save,
                    deleteButton("semester", () -> api.delete("semesters/" + semesterId))));
        }
        content.getChildren().add(pageControls(
                matches.size(),
                semesterPage,
                page -> semesterPage = page
        ));
    }

    private boolean containsSemester(
            JsonNode semesters,
            int number,
            Integer excludedId) {
        if (!semesters.isArray()) return false;
        for (JsonNode semester : semesters) {
            if (semester.path("semesterNumber").asInt() == number
                    && (excludedId == null
                    || semester.path("semesterId").asInt() != excludedId)) {
                return true;
            }
        }
        return false;
    }

    private void renderSubjects(JsonNode data) {
        JsonNode subjects = data.path("subjects");
        JsonNode branches = data.path("branches");
        JsonNode semesters = data.path("semesters");
        subjectBranch.setPromptText("Filter by branch");
        subjectSemester.setPromptText("Filter by semester");
        setFilterChoices(subjectBranch, branches, "branchId", "name", "code");
        setFilterChoices(subjectSemester, semesters, "semesterId", "semesterNumber", null);
        Button clear = button("Clear Filters", "admin-refresh-button");
        clear.setOnAction(event -> {
            subjectSearch.clear();
            subjectBranch.setValue("ALL");
            subjectSemester.setValue("ALL");
        });
        content.getChildren().add(filterRow(subjectSearch, subjectBranch, subjectSemester, clear));

        ComboBox<String> branch = choiceOptions(branches, "branchId", "name", "code");
        ComboBox<String> semester = choiceOptions(semesters, "semesterId", "semesterNumber", null);
        TextField code = textField("Subject code", 140);
        TextField name = textField("Subject name", 220);
        TextField credits = textField("Credits", 90);
        TextArea description = textArea("Description", 260);
        Button create = button("Add subject", "admin-refresh-button");
        create.setOnAction(event -> createSubject(
                create,
                branch,
                semester,
                code,
                name,
                credits,
                description
        ));
        content.getChildren().add(formRow(branch, semester, code, name, credits, description, create));
        if (!subjects.isArray()) {
            content.getChildren().add(emptyCard("No subject data was returned."));
            return;
        }
        java.util.List<JsonNode> matches = new java.util.ArrayList<>();
        for (JsonNode subject : subjects) {
            String branchValue = findChoice(
                    branches,
                    subject.path("branchId").asInt(),
                    "branchId",
                    "name",
                    "code"
            );
            String semesterValue = findChoice(
                    semesters,
                    subject.path("semesterId").asInt(),
                    "semesterId",
                    "semesterNumber",
                    null
            );
            if (!AdminModuleSupport.containsAny(new String[]{
                    subject.path("name").asText(),
                    subject.path("code").asText()
            }, subjectSearch.getText())
                    || !matchesChoice(subjectBranch, branchValue)
                    || !matchesChoice(subjectSemester, semesterValue)) continue;
            matches.add(subject);
        }
        if (matches.isEmpty()) {
            content.getChildren().add(emptyCard("No subjects match the selected filters."));
            return;
        }
        subjectPage = Math.min(subjectPage, lastPage(matches.size()));
        content.getChildren().add(pageControls(
                matches.size(),
                subjectPage,
                page -> subjectPage = page
        ));
        int first = subjectPage * PAGE_SIZE;
        int end = Math.min(first + PAGE_SIZE, matches.size());
        for (int index = first; index < end; index++) {
            JsonNode subject = matches.get(index);
            String branchValue = findChoice(
                    branches,
                    subject.path("branchId").asInt(),
                    "branchId",
                    "name",
                    "code"
            );
            String semesterValue = findChoice(
                    semesters,
                    subject.path("semesterId").asInt(),
                    "semesterId",
                    "semesterNumber",
                    null
            );
            ComboBox<String> editBranch = choiceOptions(branches, "branchId", "name", "code");
            editBranch.setValue(findChoice(branches, subject.path("branchId").asInt(), "branchId", "name", "code"));
            ComboBox<String> editSemester = choiceOptions(semesters, "semesterId", "semesterNumber", null);
            editSemester.setValue(findChoice(semesters, subject.path("semesterId").asInt(), "semesterId", "semesterNumber", null));
            TextField editCode = textField("Subject code", 140);
            editCode.setText(subject.path("code").asText());
            TextField editName = textField("Subject name", 220);
            editName.setText(subject.path("name").asText());
            TextField editCredits = textField("Credits", 90);
            editCredits.setText(subject.path("credits").asText());
            TextArea editDescription = textArea("Description", 260);
            editDescription.setText(subject.path("description").asText());
            int subjectId = subject.path("subjectId").asInt();
            Button save = button("Save", "admin-refresh-button");
            save.setOnAction(event -> updateSubject(
                    save,
                    subjectId,
                    editBranch,
                    editSemester,
                    editCode,
                    editName,
                    editCredits,
                    editDescription
            ));
            content.getChildren().add(card(editBranch, editSemester, editCode, editName,
                    editCredits, editDescription, save,
                    deleteButton("subject", () -> api.delete("subjects/" + subjectId))));
        }
    }

    private void createSubject(
            Button trigger,
            ComboBox<String> branch,
            ComboBox<String> semester,
            TextField code,
            TextField name,
            TextField credits,
            TextArea description) {
        try {
            if (code.getText().isBlank() || name.getText().isBlank()
                    || credits.getText().isBlank()) {
                setStatus("Enter branch, semester, code, name, and credits.", true);
                return;
            }
            if (code.getText().trim().length() > 30
                    || name.getText().trim().length() > 150
                    || description.getText().trim().length() > 2000) {
                setStatus("Subject code must be 30 characters or fewer, name 150 or fewer, and description 2000 or fewer.", true);
                return;
            }
            BigDecimal creditValue = new BigDecimal(credits.getText().trim());
            if (creditValue.compareTo(BigDecimal.ZERO) <= 0
                    || creditValue.scale() > 1
                    || creditValue.precision() - creditValue.scale() > 2
                    || creditValue.compareTo(new BigDecimal("99.9")) > 0) {
                setStatus("Credits must be greater than 0, at most 99.9, and use no more than one decimal place.", true);
                return;
            }
            submitMutation(trigger, () -> api.post("subjects", json(
                    "branchId", choiceId(branch.getValue()),
                    "semesterId", choiceId(semester.getValue()),
                    "code", code.getText(),
                    "name", name.getText(),
                    "credits", creditValue,
                    "description", description.getText()
            )),
                    "Subject created.",
                    "Could not create the subject.");
        } catch (RuntimeException exception) {
            setStatus("Enter valid branch, semester, code, name, and credits.", true);
        }
    }

    private void updateSubject(
            Button trigger,
            int subjectId,
            ComboBox<String> branch,
            ComboBox<String> semester,
            TextField code,
            TextField name,
            TextField credits,
            TextArea description) {
        try {
            if (code.getText().isBlank() || name.getText().isBlank()
                    || credits.getText().isBlank()) {
                setStatus("Enter subject code, name, and credits.", true);
                return;
            }
            if (code.getText().trim().length() > 30
                    || name.getText().trim().length() > 150
                    || description.getText().trim().length() > 2000) {
                setStatus("Subject code must be 30 characters or fewer, name 150 or fewer, and description 2000 or fewer.", true);
                return;
            }
            BigDecimal creditValue = new BigDecimal(credits.getText().trim());
            if (creditValue.compareTo(BigDecimal.ZERO) <= 0
                    || creditValue.scale() > 1
                    || creditValue.precision() - creditValue.scale() > 2
                    || creditValue.compareTo(new BigDecimal("99.9")) > 0) {
                setStatus("Credits must be greater than 0, at most 99.9, and use no more than one decimal place.", true);
                return;
            }
            submitMutation(trigger, () -> api.put("subjects/" + subjectId, json(
                    "branchId", choiceId(branch.getValue()),
                    "semesterId", choiceId(semester.getValue()),
                    "code", code.getText(),
                    "name", name.getText(),
                    "credits", creditValue,
                    "description", description.getText()
            )),
                    "Subject updated.",
                    "Could not update the subject.");
        } catch (RuntimeException exception) {
            setStatus("Enter valid subject fields.", true);
        }
    }

    private void renderCareersAndRoadmaps(JsonNode data) {
        JsonNode careers = data.path("content").path("careers");
        JsonNode roadmaps = data.path("content").path("roadmaps");
        JsonNode roadmapItems = data.path("roadmapItems");
        JsonNode skills = data.path("content").path("skills");
        JsonNode subjects = data.path("subjects");
        JsonNode users = data.path("users");
        Button clear = button("Clear Search", "admin-refresh-button");
        clear.setOnAction(event -> {
            careerSearch.clear();
            roadmapSearch.clear();
            roadmapStatus.setValue("ALL");
            roadmapItemSearch.clear();
            roadmapItemStatus.setValue("ALL");
        });
        content.getChildren().add(filterRow(careerSearch, clear));
        TextField name = textField("Career name", 220);
        TextArea description = textArea("Career description", 280);
        Button createCareer = button("Add career", "admin-refresh-button");
        createCareer.setOnAction(event -> {
            if (name.getText().isBlank()) {
                setStatus("Enter a career name.", true);
                return;
            }
            if (name.getText().trim().length() > 100
                    || description.getText().trim().length() > 2000) {
                setStatus("Career name must be 100 characters or fewer and description 2000 or fewer.", true);
                return;
            }
            if (containsCareer(careers, name.getText(), null)) {
                setStatus("A career with this name already exists.", true);
                return;
            }
            submitMutation(createCareer, () -> api.post("content/careers", json(
                    "name", name.getText().trim(),
                    "description", description.getText().trim()
            )),
                    "Career created.",
                    "Could not create the career.");
        });
        content.getChildren().add(formRow(name, description, createCareer));
        if (careers.isArray()) {
            java.util.List<JsonNode> matches = new java.util.ArrayList<>();
            for (JsonNode career : careers) {
                if (!AdminModuleSupport.containsAny(new String[]{
                        career.path("name").asText(),
                        career.path("description").asText()
                }, careerSearch.getText())) continue;
                matches.add(career);
            }
            if (matches.isEmpty()) {
                content.getChildren().add(emptyCard("No careers match the search."));
            } else {
                careerPage = Math.min(careerPage, lastPage(matches.size()));
                content.getChildren().add(pageControls(
                        matches.size(),
                        careerPage,
                        page -> careerPage = page
                ));
                int first = careerPage * PAGE_SIZE;
                int end = Math.min(first + PAGE_SIZE, matches.size());
                for (int index = first; index < end; index++) {
                    JsonNode career = matches.get(index);
                TextField editName = textField("Career name", 220);
                editName.setText(career.path("name").asText());
                TextArea editDescription = textArea("Career description", 280);
                editDescription.setText(career.path("description").asText());
                int careerId = career.path("careerId").asInt();
                Button save = button("Save", "admin-refresh-button");
                save.setOnAction(event -> {
                    if (editName.getText().trim().isBlank()) {
                        setStatus("Enter a career name.", true);
                        return;
                    }
                    if (editName.getText().trim().length() > 100
                            || editDescription.getText().trim().length() > 2000) {
                        setStatus("Career name must be 100 characters or fewer and description 2000 or fewer.", true);
                        return;
                    }
                    if (containsCareer(careers, editName.getText(), careerId)) {
                        setStatus("A career with this name already exists.", true);
                        return;
                    }
                    submitMutation(
                            save,
                            () -> api.put("content/careers/" + careerId, json(
                                    "name", editName.getText().trim(),
                                    "description", editDescription.getText().trim()
                            )),
                            "Career updated.",
                            "Could not update the career."
                    );
                });
                content.getChildren().add(card(editName, editDescription, save,
                        deleteButton("career", () -> api.delete("content/careers/" + careerId))));
                }
            }
        }

        Label roadmapHeading = new Label("Roadmaps");
        roadmapHeading.getStyleClass().add("admin-panel-title");
        content.getChildren().add(roadmapHeading);
        roadmapStatus.setPromptText("Roadmap status");
        roadmapStatus.getItems().setAll("ALL", "ACTIVE", "PAUSED", "COMPLETED");
        setSelectedOrAll(roadmapStatus);
        content.getChildren().add(filterRow(roadmapSearch, roadmapStatus));
        ComboBox<String> owner = choiceUsers(users);
        ComboBox<String> career = choiceCareers(careers);
        TextField roadmapTitle = textField("Roadmap title", 220);
        TextArea roadmapDescription = textArea("Roadmap description", 280);
        DatePicker start = new DatePicker();
        start.setPromptText("Start date");
        DatePicker target = new DatePicker();
        target.setPromptText("Target date");
        ComboBox<String> roadmapStatusInput = choice(
                "ACTIVE", "PAUSED", "COMPLETED");
        roadmapStatusInput.setValue("ACTIVE");
        Button createRoadmap = button("Add roadmap", "admin-refresh-button");
        createRoadmap.setOnAction(event -> createRoadmap(
                createRoadmap,
                owner,
                career,
                roadmapTitle,
                roadmapDescription,
                start,
                target,
                roadmapStatusInput
        ));
        content.getChildren().add(formRow(owner, career, roadmapTitle, roadmapDescription,
                start, target, roadmapStatusInput, createRoadmap));

        if (!roadmaps.isArray() || roadmaps.isEmpty()) {
            content.getChildren().add(emptyCard("No roadmaps found."));
            renderRoadmapItems(roadmaps, roadmapItems, skills, subjects);
            return;
        }
        java.util.List<JsonNode> matchingRoadmaps = new java.util.ArrayList<>();
        for (JsonNode roadmap : roadmaps) {
            String selectedStatus = roadmapStatus.getValue();
            if (!AdminModuleSupport.containsAny(new String[]{
                    roadmap.path("title").asText(),
                    roadmap.path("careerPath").asText(),
                    roadmap.path("userName").asText(),
                    roadmap.path("description").asText(),
                    roadmap.path("status").asText()
            }, roadmapSearch.getText())
                    || (selectedStatus != null
                    && !"ALL".equalsIgnoreCase(selectedStatus)
                    && !selectedStatus.equalsIgnoreCase(
                    roadmap.path("status").asText()))) {
                continue;
            }
            matchingRoadmaps.add(roadmap);
        }
        if (matchingRoadmaps.isEmpty()) {
            content.getChildren().add(emptyCard(
                    "No roadmaps match the selected filters."));
            return;
        }
        roadmapPage = Math.min(roadmapPage, lastPage(matchingRoadmaps.size()));
        content.getChildren().add(pageControls(
                matchingRoadmaps.size(),
                roadmapPage,
                page -> roadmapPage = page
        ));
        int firstRoadmap = roadmapPage * PAGE_SIZE;
        int endRoadmap = Math.min(
                firstRoadmap + PAGE_SIZE,
                matchingRoadmaps.size()
        );
        for (int index = firstRoadmap; index < endRoadmap; index++) {
            JsonNode roadmap = matchingRoadmaps.get(index);
            ComboBox<String> editOwner = choiceUsers(users);
            editOwner.setValue(findUserChoice(users, roadmap.path("userId").asLong()));
            ComboBox<String> editCareer = choiceCareers(careers);
            editCareer.setValue(findCareerChoice(careers, roadmap.path("careerPath").asText()));
            TextField editTitle = textField("Roadmap title", 220);
            editTitle.setText(roadmap.path("title").asText());
            TextArea editDescription = textArea("Roadmap description", 280);
            editDescription.setText(roadmap.path("description").asText());
            DatePicker editStart = datePicker(roadmap.path("startDate").asText());
            DatePicker editTarget = datePicker(roadmap.path("targetDate").asText());
            ComboBox<String> editStatus = choice("ACTIVE", "PAUSED", "COMPLETED");
            editStatus.setValue(roadmap.path("status").asText());
            int roadmapId = roadmap.path("roadmapId").asInt();
            Button save = button("Save", "admin-refresh-button");
            save.setOnAction(event -> updateRoadmap(
                    save,
                    roadmapId,
                    editOwner,
                    editCareer,
                    editTitle,
                    editDescription,
                    editStart,
                    editTarget,
                    editStatus
            ));
            content.getChildren().add(card(editOwner, editCareer, editTitle, editDescription,
                    editStart, editTarget, editStatus, save,
                    deleteButton("roadmap and its generated items", () ->
                            api.delete("content/roadmaps/" + roadmapId))));
        }
        renderRoadmapItems(roadmaps, roadmapItems, skills, subjects);
    }

    private void renderRoadmapItems(
            JsonNode roadmaps,
            JsonNode roadmapItems,
            JsonNode skills,
            JsonNode subjects) {
        Label heading = new Label("Roadmap Items");
        heading.getStyleClass().add("admin-panel-title");
        content.getChildren().add(heading);
        roadmapItemStatus.getItems().setAll(
                "ALL", "PENDING", "IN_PROGRESS", "COMPLETED");
        roadmapItemStatus.setPromptText("Item status");
        if (roadmapItemStatus.getValue() == null) {
            roadmapItemStatus.setValue("ALL");
        }
        Button clear = button("Clear Item Filters", "admin-refresh-button");
        clear.setOnAction(event -> {
            roadmapItemSearch.clear();
            roadmapItemStatus.setValue("ALL");
        });
        content.getChildren().add(filterRow(roadmapItemSearch, roadmapItemStatus, clear));

        ComboBox<String> roadmap = choiceRoadmaps(roadmaps);
        ComboBox<String> skill = choiceOptions(
                skills, "skillId", "name", null, true);
        ComboBox<String> subject = choiceOptions(
                subjects, "subjectId", "name", null, true);
        TextField title = textField("Roadmap item title", 220);
        TextArea description = textArea("Description", 280);
        TextField sequence = textField("Order", 90);
        sequence.setText("1");
        ComboBox<String> statusInput = choice(
                "PENDING", "IN_PROGRESS", "COMPLETED");
        statusInput.setValue("PENDING");
        DatePicker target = new DatePicker();
        target.setPromptText("Target date");
        TextField estimate = textField("Minutes", 90);
        Button add = button("Add roadmap item", "admin-refresh-button");
        add.setOnAction(event -> submitRoadmapItem(
                add, null, roadmap, skill, title, description, sequence,
                statusInput, target, subject, estimate
        ));
        if (roadmap == null || roadmap.getItems().isEmpty()) {
            content.getChildren().add(emptyCard(
                    "Create a roadmap before adding roadmap items."));
        } else {
            content.getChildren().add(formRow(
                    roadmap, skill, subject, title, description, sequence,
                    statusInput, target, estimate, add
            ));
        }

        if (!roadmapItems.isArray() || roadmapItems.isEmpty()) {
            content.getChildren().add(emptyCard("No roadmap items found."));
            return;
        }
        java.util.List<JsonNode> matches = new java.util.ArrayList<>();
        for (JsonNode item : roadmapItems) {
            String selectedStatus = roadmapItemStatus.getValue();
            if (!AdminModuleSupport.containsAny(new String[]{
                    item.path("title").asText(),
                    item.path("description").asText(),
                    item.path("skillName").asText(),
                    item.path("subjectName").asText()
            }, roadmapItemSearch.getText())
                    || selectedStatus != null
                    && !"ALL".equalsIgnoreCase(selectedStatus)
                    && !selectedStatus.equalsIgnoreCase(
                    item.path("status").asText())) {
                continue;
            }
            matches.add(item);
        }
        if (matches.isEmpty()) {
            content.getChildren().add(emptyCard(
                    "No roadmap items match the selected filters."));
            return;
        }
        roadmapItemPage = Math.min(roadmapItemPage, lastPage(matches.size()));
        content.getChildren().add(pageControls(
                matches.size(),
                roadmapItemPage,
                page -> roadmapItemPage = page
        ));
        int first = roadmapItemPage * PAGE_SIZE;
        int end = Math.min(first + PAGE_SIZE, matches.size());
        for (int index = first; index < end; index++) {
            JsonNode item = matches.get(index);
            int itemId = item.path("itemId").asInt();
            ComboBox<String> editRoadmap = choiceRoadmaps(roadmaps);
            editRoadmap.setValue(findRoadmapChoice(
                    roadmaps, item.path("roadmapId").asInt()));
            ComboBox<String> editSkill = choiceOptions(
                    skills, "skillId", "name", null, true);
            editSkill.setValue(optionalChoiceValue(
                    skills, item.path("skillId").asInt(), "skillId", "name"));
            ComboBox<String> editSubject = choiceOptions(
                    subjects, "subjectId", "name", null, true);
            editSubject.setValue(optionalChoiceValue(
                    subjects, item.path("subjectId").asInt(), "subjectId", "name"));
            TextField editTitle = textField("Roadmap item title", 220);
            editTitle.setText(item.path("title").asText());
            TextArea editDescription = textArea("Description", 280);
            editDescription.setText(item.path("description").asText());
            TextField editSequence = textField("Order", 90);
            editSequence.setText(item.path("sequenceOrder").asText());
            ComboBox<String> editStatus = choice(
                    "PENDING", "IN_PROGRESS", "COMPLETED");
            editStatus.setValue(item.path("status").asText());
            DatePicker editTarget = datePicker(item.path("targetDate").asText());
            TextField editEstimate = textField("Minutes", 90);
            editEstimate.setText(item.path("estimatedMinutes").asText());
            Button save = button("Save", "admin-refresh-button");
            save.setOnAction(event -> submitRoadmapItem(
                    save, itemId, editRoadmap, editSkill, editTitle,
                    editDescription, editSequence, editStatus, editTarget,
                    editSubject, editEstimate
            ));
            content.getChildren().add(card(
                    editRoadmap, editSkill, editSubject, editTitle,
                    editDescription, editSequence, editStatus, editTarget,
                    editEstimate, save,
                    deleteButton("roadmap item", () ->
                            api.delete("content/roadmap-items/" + itemId))
            ));
        }
    }

    private void submitRoadmapItem(
            Button trigger,
            Integer itemId,
            ComboBox<String> roadmap,
            ComboBox<String> skill,
            TextField title,
            TextArea description,
            TextField sequence,
            ComboBox<String> status,
            DatePicker target,
            ComboBox<String> subject,
            TextField estimate) {
        try {
            String request = roadmapItemJson(
                    roadmap, skill, title, description, sequence, status,
                    target, subject, estimate);
            submitMutation(
                    trigger,
                    () -> itemId == null
                            ? api.post("content/roadmap-items", request)
                            : api.put("content/roadmap-items/" + itemId, request),
                    itemId == null
                            ? "Roadmap item created."
                            : "Roadmap item updated.",
                    itemId == null
                            ? "Could not create the roadmap item."
                            : "Could not update the roadmap item."
            );
        } catch (RuntimeException exception) {
            String message = exception.getMessage() == null
                    ? "Enter valid roadmap item fields."
                    : exception.getMessage();
            setStatus(message, true);
            showMutationAlert(Alert.AlertType.ERROR, message);
        }
    }

    private String roadmapItemJson(
            ComboBox<String> roadmap,
            ComboBox<String> skill,
            TextField title,
            TextArea description,
            TextField sequence,
            ComboBox<String> status,
            DatePicker target,
            ComboBox<String> subject,
            TextField estimate) {
        if (roadmap == null || roadmap.getValue() == null
                || title.getText().isBlank()
                || sequence.getText().isBlank()
                || status.getValue() == null) {
            throw new IllegalArgumentException(
                    "Select a roadmap and enter an item title, order, and status.");
        }
        int sequenceOrder = Integer.parseInt(sequence.getText().trim());
        Integer minutes = estimate.getText().isBlank()
                ? null
                : Integer.parseInt(estimate.getText().trim());
        if (sequenceOrder < 1 || minutes != null && minutes < 1
                || title.getText().trim().length() > 150
                || description.getText().trim().length() > 2000) {
            throw new IllegalArgumentException(
                    "Use a positive order and estimate; title and description are too long.");
        }
        return json(
                "roadmapId", choiceId(roadmap.getValue()),
                "skillId", optionalChoiceId(skill.getValue()),
                "title", title.getText().trim(),
                "description", description.getText().trim(),
                "sequenceOrder", sequenceOrder,
                "status", status.getValue(),
                "targetDate", target.getValue() == null
                        ? null
                        : target.getValue().toString(),
                "subjectId", optionalChoiceId(subject.getValue()),
                "estimatedMinutes", minutes
        );
    }

    private static ComboBox<String> choiceRoadmaps(JsonNode roadmaps) {
        ComboBox<String> choice = new ComboBox<>();
        choice.setPromptText("Select roadmap");
        if (roadmaps.isArray()) {
            for (JsonNode roadmap : roadmaps) {
                choice.getItems().add(choiceValue(
                        roadmap.path("roadmapId").asLong(),
                        roadmap.path("title").asText(),
                        null
                ));
            }
        }
        if (!choice.getItems().isEmpty()) choice.setValue(choice.getItems().get(0));
        return choice;
    }

    private static String findRoadmapChoice(JsonNode roadmaps, int roadmapId) {
        if (!roadmaps.isArray()) return null;
        for (JsonNode roadmap : roadmaps) {
            if (roadmap.path("roadmapId").asInt() == roadmapId) {
                return choiceValue(
                        roadmapId,
                        roadmap.path("title").asText(),
                        null
                );
            }
        }
        return null;
    }

    private static String optionalChoiceValue(
            JsonNode rows,
            int id,
            String idField,
            String labelField) {
        if (id <= 0 || !rows.isArray()) return "NONE";
        String selection = findChoice(rows, id, idField, labelField, null);
        return selection == null ? "NONE" : selection;
    }

    private boolean containsCareer(
            JsonNode careers,
            String name,
            Integer excludedId) {
        if (!careers.isArray()) return false;
        for (JsonNode career : careers) {
            if (career.path("name").asText().equalsIgnoreCase(name.trim())
                    && (excludedId == null
                    || career.path("careerId").asInt() != excludedId)) {
                return true;
            }
        }
        return false;
    }

    private void createRoadmap(
            Button trigger,
            ComboBox<String> owner,
            ComboBox<String> career,
            TextField title,
            TextArea description,
            DatePicker start,
            DatePicker target,
            ComboBox<String> status) {
        try {
            submitMutation(
                    trigger,
                    () -> api.post("content/roadmaps", roadmapJson(
                            owner,
                            career,
                            title,
                            description,
                            start,
                            target,
                            status
                    )),
                    "Roadmap created.",
                    "Could not create the roadmap."
            );
        } catch (RuntimeException exception) {
            setStatus("Select a student and career, and enter valid roadmap dates.", true);
        }
    }

    private void updateRoadmap(
            Button trigger,
            int roadmapId,
            ComboBox<String> owner,
            ComboBox<String> career,
            TextField title,
            TextArea description,
            DatePicker start,
            DatePicker target,
            ComboBox<String> status) {
        try {
            submitMutation(
                    trigger,
                    () -> api.put(
                            "content/roadmaps/" + roadmapId,
                            roadmapJson(
                                    owner,
                                    career,
                                    title,
                                    description,
                                    start,
                                    target,
                                    status
                            )
                    ),
                    "Roadmap updated.",
                    "Could not update the roadmap."
            );
        } catch (RuntimeException exception) {
            setStatus("Select valid roadmap fields and dates.", true);
        }
    }

    private String roadmapJson(
            ComboBox<String> owner,
            ComboBox<String> career,
            TextField title,
            TextArea description,
            DatePicker start,
            DatePicker target,
            ComboBox<String> status) {
        if (owner.getValue() == null || career.getValue() == null
                || title.getText().isBlank() || status.getValue() == null
                || start.getValue() != null && target.getValue() != null
                        && target.getValue().isBefore(start.getValue())) {
            throw new IllegalArgumentException("Invalid roadmap");
        }
        return json(
                "userId", choiceId(owner.getValue()),
                "title", title.getText(),
                "careerPath", choiceLabel(career.getValue()),
                "description", description.getText(),
                "startDate", start.getValue() == null ? null : start.getValue().toString(),
                "targetDate", target.getValue() == null ? null : target.getValue().toString(),
                "status", status.getValue()
        );
    }

    private void renderSkills(JsonNode skills) {
        skillCategory.getItems().setAll("ALL");
        if (skills.isArray()) {
            for (JsonNode skill : skills) {
                String category = skill.path("category").asText();
                if (!category.isBlank() && !skillCategory.getItems().contains(category)) {
                    skillCategory.getItems().add(category);
                }
            }
        }
        setSelectedOrAll(skillCategory);
        Button clear = button("Clear Filters", "admin-refresh-button");
        clear.setOnAction(event -> {
            skillSearch.clear();
            skillCategory.setValue("ALL");
        });
        content.getChildren().add(filterRow(skillSearch, skillCategory, clear));
        TextField name = textField("Skill name", 220);
        TextField category = textField("Category", 170);
        TextArea description = textArea("Description", 280);
        Button create = button("Add skill", "admin-refresh-button");
        create.setOnAction(event -> {
            if (name.getText().isBlank()) {
                setStatus("Enter a skill name.", true);
                return;
            }
            if (!validSkillFields(name, category, description)) return;
            if (containsSkill(skills, name.getText(), null)) {
                setStatus("A skill with this name already exists.", true);
                return;
            }
            submitMutation(
                    create,
                    () -> api.post("skills", json(
                            "name", name.getText().trim(),
                            "category", category.getText().trim(),
                            "description", description.getText().trim()
                    )),
                    "Skill created.",
                    "Could not create the skill."
            );
        });
        content.getChildren().add(formRow(name, category, description, create));
        if (!skills.isArray()) {
            content.getChildren().add(emptyCard("No skill data was returned."));
            return;
        }
        java.util.List<JsonNode> matches = new java.util.ArrayList<>();
        for (JsonNode skill : skills) {
            String categoryValue = skill.path("category").asText();
            if (!AdminModuleSupport.containsAny(new String[]{
                    skill.path("name").asText(),
                    categoryValue,
                    skill.path("description").asText()
            }, skillSearch.getText()) || !("ALL".equals(skillCategory.getValue())
                    || categoryValue.equalsIgnoreCase(skillCategory.getValue()))) continue;
            matches.add(skill);
        }
        if (matches.isEmpty()) {
            content.getChildren().add(emptyCard(
                    "No skills match the selected filters."));
            return;
        }
        skillPage = Math.min(skillPage, lastPage(matches.size()));
        int first = skillPage * PAGE_SIZE;
        int end = Math.min(first + PAGE_SIZE, matches.size());
        for (int index = first; index < end; index++) {
            JsonNode skill = matches.get(index);
            String categoryValue = skill.path("category").asText();
            TextField editName = textField("Skill name", 220);
            editName.setText(skill.path("name").asText());
            TextField editCategory = textField("Category", 170);
            editCategory.setText(categoryValue);
            TextArea editDescription = textArea("Description", 280);
            editDescription.setText(skill.path("description").asText());
            int skillId = skill.path("skillId").asInt();
            Button save = button("Save", "admin-refresh-button");
            save.setOnAction(event -> {
                if (editName.getText().isBlank()) {
                    setStatus("Enter a skill name.", true);
                    return;
                }
                if (!validSkillFields(editName, editCategory, editDescription)) {
                    return;
                }
                if (containsSkill(skills, editName.getText(), skillId)) {
                    setStatus("A skill with this name already exists.", true);
                    return;
                }
                submitMutation(
                        save,
                        () -> api.put("skills/" + skillId, json(
                                "name", editName.getText().trim(),
                                "category", editCategory.getText().trim(),
                                "description", editDescription.getText().trim()
                        )),
                        "Skill updated.",
                        "Could not update the skill."
                );
            });
            content.getChildren().add(card(editName, editCategory, editDescription, save,
                    deleteButton("skill", () -> api.delete("skills/" + skillId))));
        }
        content.getChildren().add(pageControls(
                matches.size(),
                skillPage,
                page -> skillPage = page
        ));
    }

    private boolean validSkillFields(
            TextField name,
            TextField category,
            TextArea description) {
        if (name.getText().trim().length() > 100
                || category.getText().trim().length() > 100
                || description.getText().trim().length() > 2000) {
            setStatus("Skill name and category are limited to 100 characters; description is limited to 2000.",
                    true);
            return false;
        }
        return true;
    }

    private boolean containsSkill(JsonNode skills, String name, Integer excludedId) {
        if (!skills.isArray()) return false;
        for (JsonNode skill : skills) {
            if (skill.path("name").asText().equalsIgnoreCase(name.trim())
                    && (excludedId == null
                    || skill.path("skillId").asInt() != excludedId)) {
                return true;
            }
        }
        return false;
    }

    private void renderLearningResources(JsonNode data) {
        JsonNode resources = data.path("content").path("resources");
        JsonNode skills = data.path("content").path("skills");
        JsonNode subjects = data.path("subjects");
        resourceSkill.setPromptText("Filter by skill");
        resourceSubject.setPromptText("Filter by subject");
        resourceSkill.getItems().setAll("ALL");
        resourceSubject.getItems().setAll("ALL");
        addChoices(resourceSkill, skills, "skillId", "name", "category");
        addChoices(resourceSubject, subjects, "subjectId", "name", "code");
        setSelectedOrAll(resourceSkill);
        setSelectedOrAll(resourceSubject);
        Button clear = button("Clear Filters", "admin-refresh-button");
        clear.setOnAction(event -> {
            resourceSearch.clear();
            resourceSkill.setValue("ALL");
            resourceSubject.setValue("ALL");
        });
        content.getChildren().add(filterRow(resourceSearch, resourceSkill, resourceSubject, clear));

        TextField title = textField("Resource title", 220);
        ComboBox<String> type = choice(
                "VIDEO", "PDF", "BOOK", "WEBSITE", "COURSE", "DOCUMENTATION");
        type.setPromptText("Type");
        TextField url = textField("URL", 260);
        TextArea description = textArea("Description", 280);
        ComboBox<String> difficulty = choice(
                "BEGINNER", "INTERMEDIATE", "ADVANCED");
        difficulty.setPromptText("Difficulty");
        difficulty.setValue("BEGINNER");
        ComboBox<String> skill = choiceOptions(
                skills, "skillId", "name", "category", true);
        ComboBox<String> subject = choiceOptions(
                subjects, "subjectId", "name", "code", true);
        ComboBox<String> verified = choice("false", "true");
        verified.setValue("false");
        Button create = button("Add resource", "admin-refresh-button");
        create.setOnAction(event -> createResource(create, title, type, url, description,
                difficulty, skill, subject, verified));
        content.getChildren().add(formRow(title, type, url, description, difficulty,
                skill, subject, verified, create));
        if (!resources.isArray()) {
            content.getChildren().add(emptyCard("No learning resource data was returned."));
            return;
        }
        java.util.List<JsonNode> matches = new java.util.ArrayList<>();
        for (JsonNode resource : resources) {
            String skillChoice = findChoice(skills, resource.path("skillId").asInt(),
                    "skillId", "name", "category");
            String subjectChoice = findChoice(subjects, resource.path("subjectId").asInt(),
                    "subjectId", "name", "code");
            if (!AdminModuleSupport.containsAny(new String[]{
                    resource.path("title").asText(),
                    resource.path("description").asText()
            }, resourceSearch.getText())
                    || !matchesChoice(resourceSkill, skillChoice)
                    || !matchesChoice(resourceSubject, subjectChoice)) continue;
            matches.add(resource);
        }
        if (matches.isEmpty()) {
            content.getChildren().add(emptyCard(
                    "No learning resources match the selected filters."));
            return;
        }
        resourcePage = Math.min(resourcePage, lastPage(matches.size()));
        content.getChildren().add(pageControls(
                matches.size(),
                resourcePage,
                page -> resourcePage = page
        ));
        int first = resourcePage * PAGE_SIZE;
        int end = Math.min(first + PAGE_SIZE, matches.size());
        for (int index = first; index < end; index++) {
            JsonNode resource = matches.get(index);
            String skillChoice = findChoice(skills, resource.path("skillId").asInt(),
                    "skillId", "name", "category");
            String subjectChoice = findChoice(subjects, resource.path("subjectId").asInt(),
                    "subjectId", "name", "code");
            TextField editTitle = textField("Resource title", 220);
            editTitle.setText(resource.path("title").asText());
            ComboBox<String> editType = choice(
                    "VIDEO", "PDF", "BOOK", "WEBSITE", "COURSE", "DOCUMENTATION");
            editType.setValue(resource.path("type").asText());
            TextField editUrl = textField("URL", 260);
            editUrl.setText(resource.path("url").asText());
            TextArea editDescription = textArea("Description", 280);
            editDescription.setText(resource.path("description").asText());
            ComboBox<String> editDifficulty = choice(
                    "BEGINNER", "INTERMEDIATE", "ADVANCED");
            editDifficulty.setValue(resource.path("difficulty").asText());
            ComboBox<String> editSkill = choiceOptions(
                    skills, "skillId", "name", "category", true);
            editSkill.setValue(skillChoice == null ? "NONE" : skillChoice);
            ComboBox<String> editSubject = choiceOptions(
                    subjects, "subjectId", "name", "code", true);
            editSubject.setValue(subjectChoice == null ? "NONE" : subjectChoice);
            ComboBox<String> editVerified = choice("false", "true");
            editVerified.setValue(String.valueOf(resource.path("verified").asBoolean()));
            int resourceId = resource.path("resourceId").asInt();
            Button save = button("Save", "admin-refresh-button");
            save.setOnAction(event -> updateResource(save, resourceId, editTitle, editType, editUrl,
                    editDescription, editDifficulty, editSkill, editSubject, editVerified));
            content.getChildren().add(card(editTitle, editType, editUrl, editDescription,
                    editDifficulty, editSkill, editSubject, editVerified, save,
                    deleteButton("learning resource", () ->
                            api.delete("content/resources/" + resourceId))));
        }
    }

    private void createResource(
            Button trigger,
            TextField title,
            ComboBox<String> type,
            TextField url,
            TextArea description,
            ComboBox<String> difficulty,
            ComboBox<String> skill,
            ComboBox<String> subject,
            ComboBox<String> verified) {
        if (title.getText().isBlank()
                || type.getValue() == null
                || difficulty.getValue() == null) {
            setStatus("Enter title, type, and difficulty.", true);
            return;
        }
        if (!validResourceFields(title, type, url, description, difficulty)) return;
        if (containsResource(
                lastBody.path("content").path("resources"),
                title.getText(),
                url.getText(),
                null)) {
            setStatus("A learning resource with this title and URL already exists.",
                    true);
            return;
        }
        submitMutation(trigger, () -> api.post("content/resources",
                resourceJson(title, type, url, description,
                        difficulty, skill, subject, verified)),
                "Learning resource created.",
                "Could not create the resource.");
    }

    private void updateResource(
            Button trigger,
            int resourceId,
            TextField title,
            ComboBox<String> type,
            TextField url,
            TextArea description,
            ComboBox<String> difficulty,
            ComboBox<String> skill,
            ComboBox<String> subject,
            ComboBox<String> verified) {
        if (title.getText().isBlank()
                || type.getValue() == null
                || difficulty.getValue() == null) {
            setStatus("Enter title, type, and difficulty.", true);
            return;
        }
        if (!validResourceFields(title, type, url, description, difficulty)) return;
        if (containsResource(
                lastBody.path("content").path("resources"),
                title.getText(),
                url.getText(),
                resourceId)) {
            setStatus("A learning resource with this title and URL already exists.",
                    true);
            return;
        }
        submitMutation(trigger, () -> api.put("content/resources/" + resourceId,
                resourceJson(title, type, url, description,
                        difficulty, skill, subject, verified)),
                "Learning resource updated.",
                "Could not update the resource.");
    }

    private boolean containsResource(
            JsonNode resources,
            String title,
            String url,
            Integer excludedId) {
        if (!resources.isArray()) return false;
        String normalizedUrl = url == null ? "" : url.trim();
        for (JsonNode resource : resources) {
            String existingUrl = resource.path("url").asText().trim();
            if (resource.path("title").asText().trim()
                    .equalsIgnoreCase(title.trim())
                    && existingUrl.equals(normalizedUrl)
                    && (excludedId == null
                    || resource.path("resourceId").asInt() != excludedId)) {
                return true;
            }
        }
        return false;
    }

    private boolean validResourceFields(
            TextField title,
            ComboBox<String> type,
            TextField url,
            TextArea description,
            ComboBox<String> difficulty) {
        if (type.getValue() == null || difficulty.getValue() == null) {
            setStatus("Select a resource type and difficulty.", true);
            return false;
        }
        if (title.getText().trim().length() > 200
                || description.getText().trim().length() > 2000
                || url.getText().trim().length() > 500) {
            setStatus("Resource title is limited to 200 characters, URL to 500, and description to 2000.", true);
            return false;
        }
        String value = url.getText().trim();
        if (!value.isBlank()) {
            try {
                URI uri = new URI(value);
                String scheme = uri.getScheme();
                if (scheme == null
                        || (!"http".equalsIgnoreCase(scheme)
                        && !"https".equalsIgnoreCase(scheme))
                        || uri.getHost() == null) {
                    setStatus("Enter a valid HTTP or HTTPS resource URL.", true);
                    return false;
                }
            } catch (URISyntaxException exception) {
                setStatus("Enter a valid HTTP or HTTPS resource URL.", true);
                return false;
            }
        }
        return true;
    }

    private String resourceJson(
            TextField title,
            ComboBox<String> type,
            TextField url,
            TextArea description,
            ComboBox<String> difficulty,
            ComboBox<String> skill,
            ComboBox<String> subject,
            ComboBox<String> verified) {
        return json(
                "title", title.getText(),
                "type", type.getValue(),
                "url", url.getText(),
                "description", description.getText(),
                "difficulty", difficulty.getValue(),
                "verified", Boolean.parseBoolean(verified.getValue()),
                "skillId", optionalChoiceId(skill.getValue()),
                "subjectId", optionalChoiceId(subject.getValue())
        );
    }

    private void renderAnalytics(JsonNode analytics) {
        addMetric("Users", analytics.path("totalUsers").asLong());
        addMetric("Students", analytics.path("studentUsers").asLong());
        addMetric("Administrators", analytics.path("adminUsers").asLong());
        addMetric("Active sessions", analytics.path("activeSessions").asLong());
        addMetric("Student profiles", analytics.path("totalProfiles").asLong());
        addMetric("Roadmaps", analytics.path("totalRoadmaps").asLong());
        addMetric("Tasks completed", analytics.path("completedTasks").asLong()
                + " / " + analytics.path("totalTasks").asLong());
        addMetric("Resources", analytics.path("totalResources").asLong()
                + " (" + analytics.path("completedResources").asLong() + " completed)");
        addMetric("Bookmarked resources", analytics.path("bookmarkedResources").asLong());
        addMetric("Careers", analytics.path("totalCareers").asLong());
        addMetric("Skills", analytics.path("totalSkills").asLong());
        Button download = button("Download analytics CSV", "admin-refresh-button");
        download.setOnAction(event -> downloadCsv(
                "reports/analytics.csv",
                "smart-engineering-analytics.csv"
        ));
        content.getChildren().add(download);
    }

    private void renderActivity(JsonNode events) {
        activityType.getItems().setAll("ALL");
        if (events.isArray()) {
            for (JsonNode event : events) {
                String type = event.path("type").asText();
                if (!type.isBlank() && !activityType.getItems().contains(type)) {
                    activityType.getItems().add(type);
                }
            }
        }
        setSelectedOrAll(activityType);
        Button clear = button("Clear Filters", "admin-refresh-button");
        clear.setOnAction(event -> {
            activitySearch.clear();
            activityType.setValue("ALL");
        });
        content.getChildren().add(filterRow(activitySearch, activityType, clear));
        if (!events.isArray() || events.isEmpty()) {
            content.getChildren().add(emptyCard("No recorded activity found."));
            return;
        }
        boolean matched = false;
        for (JsonNode event : events) {
            if (!AdminModuleSupport.containsAny(new String[]{
                    event.path("type").asText(),
                    event.path("description").asText(),
                    event.path("occurredAt").asText()
            }, activitySearch.getText()) || !("ALL".equals(activityType.getValue())
                    || activityType.getValue().equals(event.path("type").asText()))) continue;
            matched = true;
            FlowPane card = card();
            Label type = new Label(event.path("type").asText());
            type.getStyleClass().add("admin-compact-title");
            Label description = new Label(event.path("description").asText());
            description.getStyleClass().add("admin-panel-title");
            description.setWrapText(true);
            Label time = new Label(event.path("occurredAt").asText());
            time.getStyleClass().add("admin-status-muted");
            card.getChildren().addAll(type, description, time);
            content.getChildren().add(card);
        }
        if (!matched) content.getChildren().add(emptyCard("No activity matches the selected filters."));
    }

    private void renderReport(JsonNode report) {
        JsonNode analytics = report.path("analytics");
        addMetric("Generated at", report.path("generatedAt").asText());
        addMetric("Registered users", analytics.path("totalUsers").asLong());
        addMetric("Student profiles", analytics.path("totalProfiles").asLong());
        addMetric("Learning resources", analytics.path("totalResources").asLong());
        addMetric("Completed tasks", analytics.path("completedTasks").asLong());
        addMetric("Completed resource progress", analytics.path("completedResources").asLong());
        Button download = button("Download users CSV", "admin-refresh-button");
        download.setOnAction(event -> downloadCsv(
                "reports/users.csv",
                "smart-engineering-users.csv"
        ));
        content.getChildren().add(download);
    }

    private void downloadCsv(String path, String initialFileName) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Download report");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("CSV files", "*.csv")
        );
        chooser.setInitialFileName(initialFileName);
        var window = root.getScene() == null ? null : root.getScene().getWindow();
        var file = chooser.showSaveDialog(window);
        if (file == null) return;
        api.getCsv(path).whenComplete((csv, error) ->
                Platform.runLater(() -> {
                    if (error != null) {
                        setStatus("Could not download the report: "
                                + AdminModuleApiService.userMessage(error), true);
                        return;
                    }
                    try {
                        Files.writeString(file.toPath(), csv, StandardCharsets.UTF_8);
                        setStatus("User report downloaded.", false);
                    } catch (IOException exception) {
                        setStatus("Could not save the report to the selected location.", true);
                    }
                }));
    }

    private void addMetric(String title, Object value) {
        FlowPane card = card();
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("admin-compact-title");
        Label valueLabel = new Label(String.valueOf(value));
        valueLabel.getStyleClass().add("admin-compact-value");
        card.getChildren().addAll(titleLabel, valueLabel);
        content.getChildren().add(card);
    }

    private void completeMutation(Throwable error, String success, String failure) {
        if (error == null) {
            pendingSuccessMessage = success;
            showMutationAlert(Alert.AlertType.INFORMATION, success);
            load();
        } else {
            String message = failure + " " + AdminModuleApiService.userMessage(error);
            setStatus(message, true);
            showMutationAlert(Alert.AlertType.ERROR, message);
        }
    }

    private void submitMutation(
            Button trigger,
            Callable<CompletableFuture<JsonNode>> request,
            String success,
            String failure) {
        if (mutationInProgress) return;
        LOGGER.fine(() -> "Admin handler click module=" + module
                + " action=" + trigger.getText());
        mutationInProgress = true;
        trigger.setDisable(true);
        loadingIndicator.setVisible(true);
        loadingIndicator.setManaged(true);
        setStatus("Saving changes...", false);
        try {
            request.call().whenComplete((ignored, error) ->
                    Platform.runLater(() -> {
                        mutationInProgress = false;
                        trigger.setDisable(false);
                        loadingIndicator.setVisible(false);
                        loadingIndicator.setManaged(false);
                        completeMutation(error, success, failure);
                    }));
        } catch (Exception exception) {
            mutationInProgress = false;
            trigger.setDisable(false);
            loadingIndicator.setVisible(false);
            loadingIndicator.setManaged(false);
            String message = failure + " " + (exception.getMessage() == null
                    ? "The request could not be submitted."
                    : exception.getMessage());
            setStatus(message, true);
            showMutationAlert(Alert.AlertType.ERROR, message);
        }
    }

    private void showMutationAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(type == Alert.AlertType.INFORMATION
                ? "Admin update complete"
                : "Admin update failed");
        alert.setHeaderText(null);
        alert.setContentText(message);
        if (root.getScene() != null) {
            alert.initOwner(root.getScene().getWindow());
        }
        alert.show();
    }

    private void showModuleError(Throwable error) {
        String message = error.getMessage();
        if (message == null || message.isBlank()) {
            message = AdminModuleApiService.userMessage(error);
        }
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Admin screen error");
        alert.setHeaderText(title());
        alert.setContentText(message);
        if (root.getScene() != null) {
            alert.initOwner(root.getScene().getWindow());
        }
        alert.show();
    }

    private void setStatus(String message, boolean error) {
        status.setText(message);
        status.getStyleClass().removeAll(
                "admin-status-success",
                "admin-status-error"
        );
        status.getStyleClass().add(error
                ? "admin-status-error"
                : "admin-status-success");
    }

    private Button deleteButton(String label, java.util.concurrent.Callable<CompletableFuture<JsonNode>> request) {
        Button delete = button("Delete", "admin-retry-button");
        delete.setOnAction(event -> {
            Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
            confirmation.setTitle("Confirm deletion");
            confirmation.setHeaderText("Delete this " + label + "?");
            confirmation.setContentText("This action cannot be undone.");
            if (root.getScene() != null) {
                confirmation.initOwner(root.getScene().getWindow());
            }
            if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
            try {
                submitMutation(
                        delete,
                        request,
                        "Record deleted.",
                        "Could not delete the record."
                );
            } catch (Exception exception) {
                setStatus("Could not delete the record.", true);
            }
        });
        return delete;
    }

    private FlowPane filterRow(javafx.scene.Node... nodes) {
        FlowPane row = new FlowPane(10, 8);
        row.setPrefWrapLength(900);
        row.setMaxWidth(Double.MAX_VALUE);
        row.getChildren().addAll(nodes);
        return row;
    }

    private FlowPane formRow(javafx.scene.Node... nodes) {
        FlowPane row = card();
        row.getChildren().addAll(nodes);
        return row;
    }

    private FlowPane card(javafx.scene.Node... nodes) {
        FlowPane row = new FlowPane(10, 8);
        row.setPrefWrapLength(900);
        row.setMaxWidth(Double.MAX_VALUE);
        row.getStyleClass().add("admin-compact-card");
        row.getChildren().addAll(nodes);
        return row;
    }

    private VBox emptyCard(String message) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(20));
        card.getStyleClass().add("admin-data-panel");
        Label label = new Label(message);
        label.setWrapText(true);
        card.getChildren().add(label);
        return card;
    }

    private static TextField textField(String prompt, double width) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.setPrefWidth(width);
        field.setMinWidth(0);
        return field;
    }

    private static TextArea textArea(String prompt, double width) {
        TextArea field = new TextArea();
        field.setPromptText(prompt);
        field.setPrefWidth(width);
        field.setMinWidth(0);
        field.setPrefRowCount(2);
        field.setWrapText(true);
        return field;
    }

    private static Button button(String text, String style) {
        Button button = new Button(text);
        button.getStyleClass().add(style);
        return button;
    }

    private static ComboBox<String> choice(String... values) {
        ComboBox<String> choice = new ComboBox<>();
        choice.getItems().addAll(values);
        choice.setMinWidth(0);
        return choice;
    }

    private static void setSelectedOrAll(ComboBox<String> choice) {
        if (!choice.getItems().contains(choice.getValue())) choice.setValue("ALL");
    }

    private static void setFilterChoices(
            ComboBox<String> target,
            JsonNode rows,
            String idField,
            String labelField,
            String secondaryField) {
        java.util.List<String> options = new java.util.ArrayList<>();
        options.add("ALL");
        if (rows.isArray()) {
            for (JsonNode row : rows) {
                String value = choiceValue(
                        row.path(idField).asLong(),
                        row.path(labelField).asText(),
                        secondaryField == null
                                ? null
                                : row.path(secondaryField).asText()
                );
                if (!options.contains(value)) options.add(value);
            }
        }
        if (target.getItems().equals(options)) return;

        String selected = target.getValue();
        target.getItems().setAll(options);
        target.setValue(options.contains(selected) ? selected : "ALL");
    }

    private static void addChoices(
            ComboBox<String> target,
            JsonNode rows,
            String idField,
            String labelField,
            String secondaryField) {
        if (!rows.isArray()) return;
        for (JsonNode row : rows) {
            String value = choiceValue(row.path(idField).asLong(),
                    row.path(labelField).asText(),
                    secondaryField == null ? null : row.path(secondaryField).asText());
            if (!target.getItems().contains(value)) target.getItems().add(value);
        }
    }

    private static ComboBox<String> choiceOptions(
            JsonNode rows,
            String idField,
            String labelField,
            String secondaryField) {
        return choiceOptions(
                rows,
                idField,
                labelField,
                secondaryField,
                false
        );
    }

    private static ComboBox<String> choiceOptions(
            JsonNode rows,
            String idField,
            String labelField,
            String secondaryField,
            boolean allowNone) {
        ComboBox<String> choice = new ComboBox<>();
        choice.setPromptText("Select");
        if (allowNone) choice.getItems().add("NONE");
        addChoices(choice, rows, idField, labelField, secondaryField);
        if (!choice.getItems().isEmpty()) choice.setValue(choice.getItems().get(0));
        return choice;
    }

    private static ComboBox<String> choiceUsers(JsonNode users) {
        ComboBox<String> choice = new ComboBox<>();
        choice.setPromptText("Select student");
        if (users.isArray()) {
            for (JsonNode user : users) {
                if (!"STUDENT".equalsIgnoreCase(user.path("role").asText())) continue;
                choice.getItems().add(choiceValue(
                        user.path("userId").asLong(),
                        user.path("name").asText(),
                        user.path("email").asText()
                ));
            }
        }
        if (!choice.getItems().isEmpty()) choice.setValue(choice.getItems().get(0));
        return choice;
    }

    private static ComboBox<String> choiceCareers(JsonNode careers) {
        ComboBox<String> choice = new ComboBox<>();
        choice.setPromptText("Select career");
        if (careers.isArray()) {
            for (JsonNode career : careers) {
                choice.getItems().add(choiceValue(
                        career.path("careerId").asInt(),
                        career.path("name").asText(),
                        null
                ));
            }
        }
        if (!choice.getItems().isEmpty()) choice.setValue(choice.getItems().get(0));
        return choice;
    }

    private static String findChoice(
            JsonNode rows,
            long id,
            String idField,
            String labelField,
            String secondaryField) {
        if (!rows.isArray()) return null;
        for (JsonNode row : rows) {
            if (row.path(idField).asLong() == id) {
                return choiceValue(id, row.path(labelField).asText(),
                        secondaryField == null ? null : row.path(secondaryField).asText());
            }
        }
        return null;
    }

    private static String findUserChoice(JsonNode users, long userId) {
        return findChoice(users, userId, "userId", "name", "email");
    }

    private static String findCareerChoice(JsonNode careers, String name) {
        if (!careers.isArray()) return null;
        for (JsonNode career : careers) {
            if (name.equals(career.path("name").asText())) {
                return choiceValue(career.path("careerId").asLong(), name, null);
            }
        }
        return null;
    }

    private static String choiceValue(long id, String label) {
        return choiceValue(id, label, null);
    }

    private static String choiceValue(long id, String label, String secondary) {
        String display = label == null || label.isBlank() ? String.valueOf(id) : label;
        if (secondary != null && !secondary.isBlank()) display += " (" + secondary + ")";
        return id + "|" + display;
    }

    private static int choiceId(String choice) {
        if (choice == null || !choice.contains("|")) {
            throw new IllegalArgumentException("A selection is required.");
        }
        return Integer.parseInt(choice.substring(0, choice.indexOf('|')));
    }

    private static Integer optionalChoiceId(String choice) {
        return "NONE".equals(choice) ? null : choiceId(choice);
    }

    private static String choiceLabel(String choice) {
        if (choice == null || !choice.contains("|")) {
            throw new IllegalArgumentException("A selection is required.");
        }
        String label = choice.substring(choice.indexOf('|') + 1);
        int secondaryStart = label.lastIndexOf(" (");
        return secondaryStart < 0 ? label : label.substring(0, secondaryStart);
    }

    private static boolean matchesChoice(ComboBox<String> filter, String choice) {
        return "ALL".equals(filter.getValue()) || choice != null
                && choice.equals(filter.getValue());
    }

    private static DatePicker datePicker(String value) {
        DatePicker picker = new DatePicker();
        picker.setPromptText("Date");
        if (value != null && !value.isBlank() && !"null".equals(value)) {
            picker.setValue(java.time.LocalDate.parse(value));
        }
        return picker;
    }

    private String json(Object... pairs) {
        if (pairs.length % 2 != 0) throw new IllegalArgumentException("JSON pairs are incomplete.");
        ObjectNode node = mapper.createObjectNode();
        for (int index = 0; index < pairs.length; index += 2) {
            String key = String.valueOf(pairs[index]);
            Object value = pairs[index + 1];
            if (value == null) node.putNull(key);
            else if (value instanceof String text) node.put(key, text);
            else if (value instanceof Integer number) node.put(key, number);
            else if (value instanceof Long number) node.put(key, number);
            else if (value instanceof Boolean bool) node.put(key, bool);
            else if (value instanceof BigDecimal number) node.put(key, number);
            else node.put(key, String.valueOf(value));
        }
        try {
            return mapper.writeValueAsString(node);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not serialize the admin request.", exception);
        }
    }

    private String title() {
        return switch (module) {
            case "USER_MANAGEMENT" -> "User Management";
            case "BRANCH_MANAGEMENT" -> "Branch Management";
            case "SEMESTER_MANAGEMENT" -> "Semester Management";
            case "SUBJECT_MANAGEMENT" -> "Subject Management";
            case "CAREER_ROADMAP_MANAGEMENT" -> "Career & Roadmap Management";
            case "SKILLS_MANAGEMENT" -> "Skills Management";
            case "LEARNING_RESOURCE_MANAGEMENT" -> "Learning Resource Management";
            case "ANALYTICS" -> "Analytics";
            case "ACTIVITY_LOGS" -> "Activity Logs";
            case "REPORTS" -> "Reports";
            default -> "Admin Module";
        };
    }
}
