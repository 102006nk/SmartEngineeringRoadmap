package com.smartengineering.desktop.screens;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.AdminModuleApiService;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

public final class AdminManagementModuleView {

    private static final int PAGE_SIZE = 20;
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final ButtonType SAVE_BUTTON =
            new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
    private static final ButtonType DELETE_BUTTON =
            new ButtonType("Delete", ButtonBar.ButtonData.OK_DONE);

    private final AdminModuleApiService api;
    private final Module module;
    private final Predicate<JsonNode> deleteConfirmation;
    private final BorderPane root = new BorderPane();
    private final TextField search = new TextField();
    private final ComboBox<String> filterField = new ComboBox<>();
    private final ComboBox<String> filterValue = new ComboBox<>();
    private final TableView<JsonNode> table = new TableView<>();
    private final javafx.collections.ObservableList<JsonNode> pageRows =
            javafx.collections.FXCollections.observableArrayList();
    private final Label status = new Label("Loading records...");
    private final ProgressIndicator progress = new ProgressIndicator();
    private final Button refresh = new Button("Refresh");
    private final Button add = new Button("Add record");
    private final Button manageCareerSkills = new Button("Manage skills");
    private final Button previous = new Button("Previous");
    private final Button next = new Button("Next");
    private final Label pageLabel = new Label();

    private Map<String, JsonNode> data = Map.of();
    private Map<String, String> activeFilterFields = Map.of();
    private List<JsonNode> records = List.of();
    private int page;
    private long loadGeneration;
    private boolean requestInProgress;
    private String pendingSuccess;

    public AdminManagementModuleView(AuthSession session, String moduleKey) {
        this(requireAdminSession(session), moduleKey);
    }

    AdminManagementModuleView(
            AdminModuleApiService api,
            String moduleKey) {
        this(api, moduleKey, AdminManagementModuleView::confirmDelete);
    }

    AdminManagementModuleView(
            AdminModuleApiService api,
            String moduleKey,
            Predicate<JsonNode> deleteConfirmation) {
        this.api = Objects.requireNonNull(api, "api");
        this.module = Module.fromKey(moduleKey);
        this.deleteConfirmation = Objects.requireNonNull(
                deleteConfirmation,
                "deleteConfirmation"
        );
        buildView();
        load();
    }

    public Parent getView() {
        return root;
    }

    private static AdminModuleApiService requireAdminSession(
            AuthSession session) {
        Objects.requireNonNull(session, "session");
        if (!"ADMIN".equalsIgnoreCase(session.role())) {
            throw new IllegalArgumentException(
                    "Admin management pages require an ADMIN session."
            );
        }
        return new AdminModuleApiService(session);
    }

    private void buildView() {
        root.getStyleClass().add("admin-v2-module");

        Label heading = new Label(module.title);
        heading.getStyleClass().add("admin-v2-module-heading");
        Label description = new Label(module.description);
        description.setWrapText(true);
        description.getStyleClass().add("admin-v2-muted-text");
        VBox intro = new VBox(5, heading, description);
        intro.getStyleClass().add("admin-v2-module-intro");

        search.setId("admin-module-search");
        search.setPromptText("Search records...");
        search.getStyleClass().add("admin-v2-search");
        search.textProperty().addListener((observable, oldValue, newValue) -> {
            page = 0;
            updatePage();
        });

        filterField.setId("admin-module-filter-field");
        filterField.setPromptText("Filter by");
        filterField.setVisible(false);
        filterField.setManaged(false);
        filterField.setOnAction(event -> updateFilterValues());
        filterValue.setId("admin-module-filter-value");
        filterValue.setPromptText("All values");
        filterValue.setVisible(false);
        filterValue.setManaged(false);
        filterValue.setOnAction(event -> {
            page = 0;
            updatePage();
        });

        Button clear = new Button("Clear filters");
        clear.getStyleClass().add("admin-v2-secondary-button");
        clear.setOnAction(event -> {
            search.clear();
            if (!filterField.getItems().isEmpty()) {
                filterField.getSelectionModel().selectFirst();
            }
            if (!filterValue.getItems().isEmpty()) {
                filterValue.getSelectionModel().selectFirst();
            }
        });

        refresh.setId("admin-module-refresh");
        refresh.getStyleClass().add("admin-v2-secondary-button");
        refresh.setOnAction(event -> load());
        add.setId("admin-module-add");
        add.getStyleClass().add("admin-v2-primary-button");
        add.setOnAction(event -> showForm(null));
        manageCareerSkills.setId("admin-career-manage-skills");
        manageCareerSkills.getStyleClass().add("admin-v2-secondary-button");
        manageCareerSkills.setDisable(true);
        manageCareerSkills.setOnAction(
                event -> showCareerSkillMappingDialog()
        );

        FlowPane actions = new FlowPane(10, 10);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.getStyleClass().add("admin-v2-module-toolbar");
        actions.getChildren().addAll(
                search,
                filterField,
                filterValue,
                clear
        );
        if (module.writable) {
            if (module == Module.CAREERS) {
                actions.getChildren().add(manageCareerSkills);
            }
            actions.getChildren().add(add);
        }
        actions.getChildren().add(refresh);

        table.setId("admin-module-table");
        table.getStyleClass().add("admin-v2-data-table");
        table.setItems(pageRows);
        table.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) ->
                        manageCareerSkills.setDisable(newValue == null)
        );
        table.setPlaceholder(new Label("No records found."));
        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );
        table.setSortPolicy(ignored -> {
            updatePage();
            return true;
        });
        table.setMinHeight(300);
        table.setPrefHeight(520);
        buildColumns();
        VBox.setVgrow(table, Priority.ALWAYS);

        previous.setId("admin-module-previous");
        next.setId("admin-module-next");
        pageLabel.setId("admin-module-page-label");
        previous.getStyleClass().add("admin-v2-secondary-button");
        next.getStyleClass().add("admin-v2-secondary-button");
        previous.setOnAction(event -> {
            if (page > 0) {
                page--;
                updatePage();
            }
        });
        next.setOnAction(event -> {
            if ((page + 1) * PAGE_SIZE < filteredRecords().size()) {
                page++;
                updatePage();
            }
        });
        HBox pagination = new HBox(10, previous, pageLabel, next);
        pagination.setAlignment(Pos.CENTER_RIGHT);
        pagination.getStyleClass().add("admin-v2-pagination");

        status.setId("admin-module-status");
        status.getStyleClass().add("admin-v2-status");
        progress.setId("admin-module-progress");
        progress.setMaxSize(20, 20);
        progress.setVisible(false);
        progress.setManaged(false);
        HBox feedback = new HBox(10, progress, status);
        feedback.setAlignment(Pos.CENTER_LEFT);

        VBox body = new VBox(16);
        body.getStyleClass().add("admin-v2-module-body");
        body.setPadding(new Insets(0, 0, 4, 0));
        if (module == Module.REPORTS) {
            Button exportUsers = new Button("Export users CSV");
            exportUsers.getStyleClass().add("admin-v2-secondary-button");
            exportUsers.setOnAction(event ->
                    downloadCsv("reports/users.csv", "smart-engineering-users.csv"));
            Button exportAnalytics = new Button("Export analytics CSV");
            exportAnalytics.getStyleClass().add("admin-v2-secondary-button");
            exportAnalytics.setOnAction(event ->
                    downloadCsv("reports/analytics.csv",
                            "smart-engineering-analytics.csv"));
            body.getChildren().add(new HBox(10, exportUsers, exportAnalytics));
        }
        body.getChildren().add(table);
        body.getChildren().add(pagination);

        VBox content = new VBox(18, intro, actions, feedback, body);
        content.getStyleClass().add("admin-v2-module-content");
        content.setPadding(new Insets(8, 0, 18, 0));
        root.setCenter(content);
        configureFilters();
    }

    private void buildColumns() {
        table.getColumns().clear();
        for (Column column : module.columns) {
            TableColumn<JsonNode, String> viewColumn =
                    new TableColumn<>(column.title);
            viewColumn.setId("admin-module-column-" + column.key);
            viewColumn.setCellValueFactory(value ->
                    new ReadOnlyStringWrapper(displayValue(
                            value.getValue(),
                            column.key
                    )));
            viewColumn.setComparator(AdminManagementModuleView::compareValues);
            viewColumn.setMinWidth(column.minWidth);
            viewColumn.setPrefWidth(column.width);
            table.getColumns().add(viewColumn);
        }
        if (module.writable) {
            TableColumn<JsonNode, Void> actions = new TableColumn<>("Actions");
            actions.setId("admin-module-column-actions");
            actions.setSortable(false);
            actions.setMinWidth(150);
            actions.setPrefWidth(160);
            actions.setCellFactory(ignored -> new javafx.scene.control.TableCell<>() {
                private final Button edit = new Button("Edit");
                private final Button delete = new Button("Delete");
                private final HBox buttons = new HBox(6, edit, delete);

                {
                    edit.getStyleClass().add("admin-v2-row-action");
                    delete.getStyleClass().addAll(
                            "admin-v2-row-action",
                            "admin-v2-row-delete"
                    );
                    edit.setOnAction(event -> showForm(getTableRow().getItem()));
                    delete.setOnAction(event ->
                            deleteRecord(getTableRow().getItem()));
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    setGraphic(empty ? null : buttons);
                }
            });
            table.getColumns().add(actions);
        }
    }

    private void configureFilters() {
        Map<String, String> options = module.filterFields();
        activeFilterFields = options;
        filterField.getItems().setAll("All fields");
        filterField.getItems().addAll(options.values());
        filterField.getSelectionModel().selectFirst();
        boolean available = !options.isEmpty();
        filterField.setVisible(available);
        filterField.setManaged(available);
        filterValue.setVisible(available);
        filterValue.setManaged(available);
        updateFilterValues();
    }

    private void updateFilterValues() {
        String label = filterField.getValue();
        String key = activeFilterFields.entrySet().stream()
                .filter(entry -> entry.getValue().equals(label))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
        TreeSet<String> values = new TreeSet<>(
                String.CASE_INSENSITIVE_ORDER
        );
        if (key != null) {
            for (JsonNode record : records) {
                String value = displayValue(record, key);
                if (!value.isBlank()) {
                    values.add(value);
                }
            }
        }
        filterValue.getItems().setAll("All values");
        filterValue.getItems().addAll(values);
        filterValue.getSelectionModel().selectFirst();
        page = 0;
        updatePage();
    }

    private void load() {
        if (requestInProgress) {
            return;
        }
        requestInProgress = true;
        long generation = ++loadGeneration;
        status.setText("Loading " + module.title.toLowerCase(Locale.ROOT) + "...");
        status.getStyleClass().removeAll(
                "admin-v2-status-error",
                "admin-v2-status-success"
        );
        progress.setVisible(true);
        progress.setManaged(true);
        refresh.setDisable(true);
        add.setDisable(true);
        try {
            Map<String, CompletableFuture<JsonNode>> requests = requestsFor();
            CompletableFuture<?>[] futures =
                    requests.values().toArray(CompletableFuture[]::new);
            CompletableFuture.allOf(futures).whenComplete((ignored, error) -> {
                Map<String, JsonNode> response = new LinkedHashMap<>();
                if (error == null) {
                    requests.forEach((key, future) ->
                            response.put(key, future.join()));
                }
                Platform.runLater(() -> {
                    if (generation != loadGeneration) {
                        return;
                    }
                    requestInProgress = false;
                    progress.setVisible(false);
                    progress.setManaged(false);
                    refresh.setDisable(false);
                    add.setDisable(false);
                    if (error != null) {
                        setStatus(AdminModuleApiService.userMessage(error), true);
                        return;
                    }
                    try {
                        data = Map.copyOf(response);
                        records = recordsFrom(data);
                    } catch (IllegalStateException invalidResponse) {
                        data = Map.of();
                        records = List.of();
                        configureFilters();
                        updatePage();
                        setStatus(invalidResponse.getMessage(), true);
                        return;
                    }
                    configureFilters();
                    updatePage();
                    String success = pendingSuccess;
                    pendingSuccess = null;
                    setStatus(success == null
                            ? records.size() + " records loaded."
                            : success, false);
                });
            });
        } catch (RuntimeException error) {
            requestInProgress = false;
            progress.setVisible(false);
            progress.setManaged(false);
            refresh.setDisable(false);
            add.setDisable(false);
            setStatus(AdminModuleApiService.userMessage(error), true);
        }
    }

    private Map<String, CompletableFuture<JsonNode>> requestsFor() {
        Map<String, CompletableFuture<JsonNode>> requests =
                new LinkedHashMap<>();
        for (RequestSpec request : module.requests) {
            requests.put(request.key, api.get(request.path));
        }
        return requests;
    }

    private List<JsonNode> recordsFrom(Map<String, JsonNode> response) {
        JsonNode primary = response.get("primary");
        if (primary == null) {
            throw invalidResponse();
        }
        if (module == Module.REPORTS) {
            JsonNode analytics = primary.path("analytics");
            if (!analytics.isObject()) {
                throw invalidResponse();
            }
            List<JsonNode> metrics = new ArrayList<>();
            analytics.fields().forEachRemaining(field -> {
                if (field.getValue().isNumber()) {
                    ObjectNode row = MAPPER.createObjectNode();
                    row.put("metric", field.getKey());
                    row.put("value", field.getValue().asText());
                    metrics.add(row);
                }
            });
            return metrics;
        }
        String arrayName = switch (module) {
            case CAREERS, RESOURCES -> module == Module.CAREERS
                    ? "careers" : "resources";
            default -> null;
        };
        JsonNode list = arrayName == null
                ? primary
                : primary.path(arrayName);
        if (list == null || !list.isArray()) {
            throw invalidResponse();
        }
        List<JsonNode> result = new ArrayList<>();
        list.forEach(result::add);
        return List.copyOf(result);
    }

    private IllegalStateException invalidResponse() {
        return new IllegalStateException(
                "The server returned invalid " + module.title + " data."
        );
    }

    private List<JsonNode> filteredRecords() {
        String query = search.getText() == null
                ? ""
                : search.getText().trim().toLowerCase(Locale.ROOT);
        String selectedLabel = filterField.getValue();
        String selectedKey = activeFilterFields.entrySet().stream()
                .filter(entry -> entry.getValue().equals(selectedLabel))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
        String selectedValue = filterValue.getValue();
        List<JsonNode> matches = records.stream()
                .filter(record -> query.isBlank()
                        || searchableText(record).contains(query))
                .filter(record -> selectedKey == null
                        || selectedValue == null
                        || "All values".equals(selectedValue)
                        || displayValue(record, selectedKey)
                                .equalsIgnoreCase(selectedValue))
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        Comparator<JsonNode> comparator = table.getComparator();
        if (comparator != null) {
            matches.sort(comparator);
        }
        return matches;
    }

    private void updatePage() {
        List<JsonNode> filtered = filteredRecords();
        int pages = Math.max(1, (filtered.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.max(0, Math.min(page, pages - 1));
        int start = Math.min(page * PAGE_SIZE, filtered.size());
        int end = Math.min(start + PAGE_SIZE, filtered.size());
        pageRows.setAll(filtered.subList(start, end));
        pageLabel.setText("Page " + (page + 1) + " of " + pages
                + " · " + filtered.size() + " records");
        previous.setDisable(page == 0);
        next.setDisable(page + 1 >= pages);
    }

    private String searchableText(JsonNode record) {
        StringBuilder text = new StringBuilder();
        for (Column column : module.columns) {
            text.append(displayValue(record, column.key)).append(' ');
        }
        text.append(record);
        return text.toString().toLowerCase(Locale.ROOT);
    }

    private String displayValue(JsonNode row, String key) {
        JsonNode value = row == null ? null : row.get(key);
        if (value == null || value.isNull()) {
            return "";
        }
        if (key.equals("branchId")) {
            return lookupName("branches", "branchId", value.asText());
        }
        if (key.equals("semesterId")) {
            return lookupName("semesters", "semesterId", value.asText());
        }
        if (key.equals("skillId")) {
            return lookupName("skills", "skillId", value.asText());
        }
        if (key.equals("subjectId")) {
            return lookupName("subjects", "subjectId", value.asText());
        }
        if (key.equals("roadmapId") && row.has("roadmapId")) {
            return lookupName("roadmaps", "roadmapId", value.asText());
        }
        if (value.isBoolean()) {
            return value.asBoolean() ? "Yes" : "No";
        }
        return value.asText();
    }

    private String lookupName(String listKey, String idKey, String id) {
        if (id == null || id.isBlank()) {
            return "";
        }
        JsonNode list = data.get(listKey);
        if (list == null && "subjects".equals(listKey)
                && module == Module.SUBJECTS) {
            list = data.get("primary");
        }
        if (list == null && "skills".equals(listKey)) {
            list = data.get("skills");
        }
        if (list == null && "subjects".equals(listKey)) {
            list = data.get("subjects");
        }
        if (list == null && "roadmaps".equals(listKey)) {
            list = data.get("roadmaps");
        }
        if (list == null) {
            JsonNode content = data.get("content");
            if (content != null) {
                list = content.path(listKey);
            }
        }
        if (list != null && list.isArray()) {
            for (JsonNode item : list) {
                if (item.path(idKey).asText().equals(id)) {
                    return switch (listKey) {
                        case "branches" -> item.path("name").asText();
                        case "semesters" -> "Semester "
                                + item.path("semesterNumber").asText();
                        case "skills" -> item.path("name").asText();
                        case "subjects" -> item.path("name").asText();
                        case "roadmaps" -> item.path("title").asText();
                        default -> id;
                    };
                }
            }
        }
        return id;
    }

    private void showCareerSkillMappingDialog() {
        JsonNode career = table.getSelectionModel().getSelectedItem();
        if (career == null) {
            setStatus("Select a career before managing its skills.", true);
            return;
        }
        String careerId = career.path("careerId").asText();
        String careerName = career.path("name").asText("career");
        if (careerId.isBlank()) {
            setStatus("The selected career record has no ID.", true);
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Manage Career Skills");
        dialog.setHeaderText("Skills associated with " + careerName);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().getStyleClass().add("admin-v2-form-dialog");

        ListView<CareerSkillOption> associatedSkills = new ListView<>();
        associatedSkills.setId("admin-career-skills-list");
        associatedSkills.setPrefHeight(240);
        ComboBox<CareerSkillOption> availableSkills = new ComboBox<>();
        availableSkills.setId("admin-career-skill-choice");
        availableSkills.setPromptText("Select a skill to add");
        availableSkills.setMaxWidth(Double.MAX_VALUE);
        Button addSkill = new Button("Add skill");
        addSkill.setId("admin-career-skill-add");
        addSkill.getStyleClass().add("admin-v2-secondary-button");
        Button removeSkill = new Button("Remove selected");
        removeSkill.setId("admin-career-skill-remove");
        removeSkill.getStyleClass().add("admin-v2-secondary-button");
        removeSkill.setDisable(true);
        Button saveSkills = new Button("Save mapping");
        saveSkills.setId("admin-career-skill-save");
        saveSkills.getStyleClass().add("admin-v2-primary-button");
        saveSkills.setDisable(true);
        Label feedback = new Label("Loading career skills...");
        feedback.setId("admin-career-skill-status");
        feedback.setWrapText(true);
        feedback.getStyleClass().add("admin-v2-muted-text");

        associatedSkills.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) ->
                        removeSkill.setDisable(newValue == null)
        );
        addSkill.setOnAction(event -> {
            CareerSkillOption selected = availableSkills.getValue();
            if (selected == null) {
                setMappingDialogStatus(
                        feedback,
                        "Select a skill to add.",
                        true
                );
                return;
            }
            boolean alreadyAssociated = associatedSkills.getItems().stream()
                    .anyMatch(item -> item.skillId() == selected.skillId());
            if (alreadyAssociated) {
                setMappingDialogStatus(
                        feedback,
                        "That skill is already associated with this career.",
                        true
                );
                return;
            }
            associatedSkills.getItems().add(selected);
            associatedSkills.getItems().sort(
                    Comparator.comparing(CareerSkillOption::name,
                            String.CASE_INSENSITIVE_ORDER)
            );
            setMappingDialogStatus(
                    feedback,
                    "Unsaved mapping changes.",
                    false
            );
        });
        removeSkill.setOnAction(event -> {
            CareerSkillOption selected = associatedSkills.getSelectionModel()
                    .getSelectedItem();
            if (selected == null) {
                setMappingDialogStatus(
                        feedback,
                        "Select an associated skill to remove.",
                        true
                );
                return;
            }
            associatedSkills.getItems().remove(selected);
            setMappingDialogStatus(
                    feedback,
                    "Unsaved mapping changes.",
                    false
            );
        });
        saveSkills.setOnAction(event -> {
            com.fasterxml.jackson.databind.node.ObjectNode payload =
                    MAPPER.createObjectNode();
            com.fasterxml.jackson.databind.node.ArrayNode skillIds =
                    payload.putArray("skillIds");
            associatedSkills.getItems().forEach(
                    skill -> skillIds.add(skill.skillId())
            );
            addSkill.setDisable(true);
            removeSkill.setDisable(true);
            saveSkills.setDisable(true);
            setMappingDialogStatus(feedback, "Saving career skills...", false);
            api.put(
                    "content/careers/" + careerId + "/skills",
                    payload.toString()
            ).whenComplete((ignored, error) -> Platform.runLater(() -> {
                if (error != null) {
                    setMappingDialogStatus(
                            feedback,
                            AdminModuleApiService.userMessage(error),
                            true
                    );
                    addSkill.setDisable(false);
                    removeSkill.setDisable(
                            associatedSkills.getSelectionModel()
                                    .getSelectedItem() == null
                    );
                    saveSkills.setDisable(false);
                    return;
                }
                dialog.close();
                setStatus("Career skills saved.", false);
            }));
        });

        HBox editActions = new HBox(10, availableSkills, addSkill, removeSkill);
        editActions.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(availableSkills, Priority.ALWAYS);
        VBox content = new VBox(
                12,
                associatedSkills,
                editActions,
                feedback,
                saveSkills
        );
        content.setPadding(new Insets(16));
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefWidth(620);
        Window owner = root.getScene() == null ? null : root.getScene().getWindow();
        if (owner != null) {
            dialog.initOwner(owner);
        }

        CompletableFuture<JsonNode> associations = api.get(
                "content/careers/" + careerId + "/skills"
        );
        CompletableFuture<JsonNode> skills = api.get("skills");
        CompletableFuture.allOf(associations, skills)
                .whenComplete((ignored, error) -> Platform.runLater(() -> {
                    if (error != null) {
                        setMappingDialogStatus(
                                feedback,
                                AdminModuleApiService.userMessage(error),
                                true
                        );
                        return;
                    }
                    JsonNode associationsData = associations.join();
                    JsonNode skillsData = skills.join();
                    if (!associationsData.isArray() || !skillsData.isArray()) {
                        setMappingDialogStatus(
                                feedback,
                                "The backend returned an invalid career skill list.",
                                true
                        );
                        return;
                    }
                    Map<Integer, CareerSkillOption> optionsById =
                            new LinkedHashMap<>();
                    for (JsonNode skill : skillsData) {
                        int id = skill.path("skillId").asInt();
                        String name = skill.path("name").asText();
                        if (id <= 0 || name.isBlank()) {
                            setMappingDialogStatus(
                                    feedback,
                                    "The backend returned an invalid skill record.",
                                    true
                            );
                            return;
                        }
                        optionsById.put(id, new CareerSkillOption(id, name));
                    }
                    availableSkills.getItems().setAll(optionsById.values());
                    availableSkills.getSelectionModel().selectFirst();
                    for (JsonNode association : associationsData) {
                        int id = association.path("skillId").asInt();
                        CareerSkillOption option = optionsById.get(id);
                        if (option == null) {
                            setMappingDialogStatus(
                                    feedback,
                                    "A mapped skill is missing from the skill catalogue.",
                                    true
                            );
                            associatedSkills.getItems().clear();
                            return;
                        }
                        associatedSkills.getItems().add(option);
                    }
                    associatedSkills.getItems().sort(
                            Comparator.comparing(CareerSkillOption::name,
                                    String.CASE_INSENSITIVE_ORDER)
                    );
                    addSkill.setDisable(optionsById.isEmpty());
                    saveSkills.setDisable(false);
                    setMappingDialogStatus(
                            feedback,
                            associatedSkills.getItems().isEmpty()
                                    ? "No skills are currently associated."
                                    : "Select skills to add or remove, then save.",
                            false
                    );
                }));
        dialog.showAndWait();
    }

    private void setMappingDialogStatus(
            Label feedback,
            String message,
            boolean error) {
        feedback.setText(message);
        feedback.getStyleClass().removeAll(
                "admin-v2-status-error",
                "admin-v2-status-success"
        );
        feedback.getStyleClass().add(error
                ? "admin-v2-status-error"
                : "admin-v2-status-success");
    }

    private void showForm(JsonNode existing) {
        boolean creating = existing == null;
        Dialog<ObjectNode> dialog = new Dialog<>();
        dialog.setTitle((creating ? "Add " : "Edit ") + module.singular);
        dialog.setHeaderText(creating
                ? "Enter the " + module.singular.toLowerCase(Locale.ROOT) + " details."
                : "Update the selected " + module.singular.toLowerCase(Locale.ROOT) + ".");
        dialog.getDialogPane().getButtonTypes().addAll(SAVE_BUTTON,
                ButtonType.CANCEL);
        dialog.getDialogPane().getStyleClass().add("admin-v2-form-dialog");

        GridPane form = new GridPane();
        form.setHgap(16);
        form.setVgap(12);
        form.setPadding(new Insets(18));
        Label validation = new Label();
        validation.setWrapText(true);
        validation.getStyleClass().add("admin-v2-status-error");
        Map<FieldSpec, Control> controls = new LinkedHashMap<>();
        int row = 0;
        for (FieldSpec field : module.fields(creating)) {
            Label label = new Label(field.label + (field.required ? " *" : ""));
            label.getStyleClass().add("admin-v2-form-label");
            Control control = createControl(field, existing);
            control.setId("admin-field-" + field.key);
            control.setMaxWidth(Double.MAX_VALUE);
            controls.put(field, control);
            form.add(label, 0, row);
            form.add(control, 1, row);
            GridPane.setHgrow(control, Priority.ALWAYS);
            row++;
        }
        form.add(validation, 0, row, 2, 1);
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().setPrefWidth(600);
        Window owner = root.getScene() == null ? null : root.getScene().getWindow();
        if (owner != null) {
            dialog.initOwner(owner);
        }

        Button save = (Button) dialog.getDialogPane().lookupButton(SAVE_BUTTON);
        ObjectNode[] payload = new ObjectNode[1];
        save.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                payload[0] = readForm(controls);
                validation.setText("");
            } catch (IllegalArgumentException error) {
                validation.setText(error.getMessage());
                event.consume();
            }
        });
        dialog.setResultConverter(button ->
                button == SAVE_BUTTON ? payload[0] : null);
        dialog.showAndWait().ifPresent(value -> saveRecord(existing, value));
    }

    private Control createControl(FieldSpec field, JsonNode existing) {
        if (field.type == InputType.SELECT) {
            ComboBox<Option> choice = new ComboBox<>();
            choice.setMaxWidth(Double.MAX_VALUE);
            if (!field.required) {
                choice.getItems().add(new Option(null, "Not assigned"));
            }
            for (Option option : optionsFor(field)) {
                choice.getItems().add(option);
            }
            String selected = existing == null
                    ? field.defaultValue
                    : valueOf(existing, field.key);
            Option match = choice.getItems().stream()
                    .filter(option -> Objects.equals(option.value, selected))
                    .findFirst()
                    .orElse(null);
            if (match == null && !choice.getItems().isEmpty()) {
                match = choice.getItems().get(0);
            }
            choice.getSelectionModel().select(match);
            return choice;
        }
        if (field.type == InputType.BOOLEAN) {
            CheckBox checkBox = new CheckBox(field.label);
            checkBox.setSelected(existing == null
                    ? Boolean.parseBoolean(field.defaultValue)
                    : existing.path(field.key).asBoolean());
            return checkBox;
        }
        if (field.type == InputType.DATE) {
            DatePicker picker = new DatePicker();
            String value = existing == null
                    ? field.defaultValue
                    : valueOf(existing, field.key);
            if (value != null && !value.isBlank()) {
                try {
                    picker.setValue(LocalDate.parse(value));
                } catch (DateTimeParseException ignored) {
                    picker.setValue(null);
                }
            }
            return picker;
        }
        if (field.type == InputType.PASSWORD) {
            PasswordField password = new PasswordField();
            password.setPromptText(field.prompt);
            return password;
        }
        String value = existing == null
                ? field.defaultValue
                : valueOf(existing, field.key);
        if (field.type == InputType.TEXTAREA) {
            TextArea area = new TextArea(value);
            area.setWrapText(true);
            area.setPrefRowCount(3);
            return area;
        }
        TextField text = new TextField(value);
        text.setPromptText(field.prompt);
        return text;
    }

    private static String valueOf(JsonNode record, String field) {
        JsonNode value = record.get(field);
        return value == null || value.isNull() ? "" : value.asText();
    }

    private List<Option> optionsFor(FieldSpec field) {
        if (!field.options.isEmpty()) {
            return field.options.stream()
                    .map(value -> new Option(value, value))
                    .toList();
        }
        JsonNode list = data.get(field.lookupKey);
        if (list == null && "content".equals(field.lookupKey)) {
            list = data.get("content");
        }
        if (list != null && !list.isArray() && field.lookupArray != null) {
            list = list.path(field.lookupArray);
        }
        if (list == null || !list.isArray()) {
            return List.of();
        }
        List<Option> result = new ArrayList<>();
        for (JsonNode item : list) {
            if (field.studentsOnly && !"STUDENT".equals(item.path("role").asText())) {
                continue;
            }
            String value = item.path(field.lookupValueKey).asText();
            String label = item.path(field.lookupLabelKey).asText();
            if (!value.isBlank() && !label.isBlank()) {
                result.add(new Option(value, label));
            }
        }
        return result;
    }

    private ObjectNode readForm(Map<FieldSpec, Control> controls) {
        ObjectNode payload = MAPPER.createObjectNode();
        for (Map.Entry<FieldSpec, Control> entry : controls.entrySet()) {
            FieldSpec field = entry.getKey();
            Control control = entry.getValue();
            if (control instanceof ComboBox<?> combo) {
                Object selected = combo.getValue();
                if (!(selected instanceof Option option)) {
                    if (field.required) {
                        throw new IllegalArgumentException(
                                field.label + " is required."
                        );
                    }
                    payload.putNull(field.payloadKey);
                    continue;
                }
                writeValue(payload, field, option.value);
            } else if (control instanceof CheckBox checkBox) {
                payload.put(field.payloadKey, checkBox.isSelected());
            } else if (control instanceof DatePicker picker) {
                if (picker.getValue() == null) {
                    if (field.required) {
                        throw new IllegalArgumentException(
                                field.label + " is required."
                        );
                    }
                    payload.putNull(field.payloadKey);
                } else {
                    payload.put(field.payloadKey,
                            picker.getValue().toString());
                }
            } else if (control instanceof TextInputControl text) {
                String value = text.getText() == null
                        ? "" : text.getText().trim();
                if (field.required && value.isBlank()) {
                    throw new IllegalArgumentException(
                            field.label + " is required."
                    );
                }
                if (value.length() > field.maxLength) {
                    throw new IllegalArgumentException(
                            field.label + " must be no more than "
                                    + field.maxLength + " characters."
                    );
                }
                if (field.type == InputType.PASSWORD && value.length() < 8) {
                    throw new IllegalArgumentException(
                            field.label + " must contain at least 8 characters."
                    );
                }
                if (field.type == InputType.EMAIL && !value.matches(
                        "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                    throw new IllegalArgumentException(
                            "Enter a valid email address."
                    );
                }
                writeValue(payload, field, value);
            }
        }
        return payload;
    }

    private void writeValue(
            ObjectNode payload,
            FieldSpec field,
            String value) {
        if (value == null || value.isBlank()) {
            payload.putNull(field.payloadKey);
            return;
        }
        try {
            switch (field.type) {
                case INTEGER, SELECT_ID -> {
                    int number = Integer.parseInt(value);
                    if (number < field.minimum || number > field.maximum) {
                        throw new IllegalArgumentException(
                                field.label + " is outside the allowed range."
                        );
                    }
                    payload.put(field.payloadKey, number);
                }
                case DECIMAL -> {
                    BigDecimal number = new BigDecimal(value);
                    if (number.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new IllegalArgumentException(
                                field.label + " must be greater than zero."
                        );
                    }
                    payload.put(field.payloadKey, number);
                }
                default -> payload.put(field.payloadKey, value);
            }
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException(
                    field.label + " must be a valid number."
            );
        }
    }

    private void saveRecord(JsonNode existing, ObjectNode payload) {
        boolean creating = existing == null;
        String itemEndpoint = module.itemEndpoint;
        String id = creating ? null : existing.path(module.idField).asText();
        CompletableFuture<JsonNode> operation;
        if (creating) {
            operation = api.post(module.collectionEndpoint,
                    payload.toString());
        } else if (module == Module.USERS) {
            String previousRole = existing.path("role").asText();
            String updatedRole = payload.path("role").asText();
            payload.remove("role");
            operation = api.put(itemEndpoint + "/" + id, payload.toString())
                    .thenCompose(ignored -> previousRole.equals(updatedRole)
                            ? CompletableFuture.completedFuture(
                                    MAPPER.createObjectNode())
                            : api.put(itemEndpoint + "/" + id + "/role",
                                    MAPPER.createObjectNode()
                                            .put("role", updatedRole)
                                            .toString()));
        } else {
            operation = api.put(itemEndpoint + "/" + id, payload.toString());
        }
        mutate(operation, creating
                ? module.singular + " created."
                : module.singular + " updated.");
    }

    private void deleteRecord(JsonNode record) {
        if (record == null || !deleteConfirmation.test(record)) {
            return;
        }
        String id = record.path(module.idField).asText();
        mutate(api.delete(module.itemEndpoint + "/" + id),
                module.singular + " deleted.");
    }

    private void mutate(CompletableFuture<JsonNode> operation, String success) {
        if (requestInProgress) {
            return;
        }
        requestInProgress = true;
        progress.setVisible(true);
        progress.setManaged(true);
        refresh.setDisable(true);
        add.setDisable(true);
        setStatus("Saving changes...", false);
        operation.whenComplete((ignored, error) -> Platform.runLater(() -> {
            requestInProgress = false;
            progress.setVisible(false);
            progress.setManaged(false);
            refresh.setDisable(false);
            add.setDisable(false);
            if (error != null) {
                setStatus(AdminModuleApiService.userMessage(error), true);
                return;
            }
            pendingSuccess = success;
            page = 0;
            load();
        }));
    }

    private void setStatus(String message, boolean error) {
        status.setText(message);
        status.getStyleClass().removeAll(
                "admin-v2-status-error",
                "admin-v2-status-success"
        );
        status.getStyleClass().add(error
                ? "admin-v2-status-error"
                : "admin-v2-status-success");
    }

    private static boolean confirmDelete(JsonNode record) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm deletion");
        alert.setHeaderText("Delete this " + record.path("title")
                .asText(record.path("name").asText("record")) + "?");
        alert.setContentText(
                "This action cannot be undone. Related records may prevent deletion."
        );
        alert.getButtonTypes().setAll(DELETE_BUTTON, ButtonType.CANCEL);
        return alert.showAndWait().filter(DELETE_BUTTON::equals).isPresent();
    }

    private void downloadCsv(String path, String filename) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save report");
        chooser.setInitialFileName(filename);
        java.io.File target = chooser.showSaveDialog(
                root.getScene() == null ? null : root.getScene().getWindow()
        );
        if (target == null) {
            return;
        }
        setStatus("Downloading report...", false);
        api.getCsv(path).whenComplete((csv, error) -> Platform.runLater(() -> {
            if (error != null) {
                setStatus(AdminModuleApiService.userMessage(error), true);
                return;
            }
            try {
                Files.writeString(target.toPath(), csv, StandardCharsets.UTF_8);
                setStatus("Report saved to " + target.getName() + ".", false);
            } catch (IOException writeError) {
                setStatus("Could not save the report: "
                        + writeError.getMessage(), true);
            }
        }));
    }

    private static int compareValues(String left, String right) {
        try {
            return new BigDecimal(left).compareTo(new BigDecimal(right));
        } catch (NumberFormatException ignored) {
            return left.compareToIgnoreCase(right);
        }
    }

    private record Option(String value, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record CareerSkillOption(int skillId, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    private record RequestSpec(String key, String path) {}

    private record Column(String key, String title, double width, double minWidth) {}

    private enum InputType {
        TEXT,
        TEXTAREA,
        PASSWORD,
        EMAIL,
        INTEGER,
        DECIMAL,
        SELECT,
        SELECT_ID,
        DATE,
        BOOLEAN
    }

    private record FieldSpec(
            String key,
            String payloadKey,
            String label,
            InputType type,
            boolean required,
            int maxLength,
            String prompt,
            String defaultValue,
            int minimum,
            int maximum,
            List<String> options,
            String lookupKey,
            String lookupArray,
            String lookupValueKey,
            String lookupLabelKey,
            boolean studentsOnly
    ) {
        static FieldSpec text(
                String key, String label, int maxLength, boolean required) {
            return new FieldSpec(key, key, label, InputType.TEXT, required,
                    maxLength, "", "", Integer.MIN_VALUE, Integer.MAX_VALUE,
                    List.of(), null, null, null, null, false);
        }

        static FieldSpec area(String key, String label, int maxLength) {
            return new FieldSpec(key, key, label, InputType.TEXTAREA, false,
                    maxLength, "", "", Integer.MIN_VALUE, Integer.MAX_VALUE,
                    List.of(), null, null, null, null, false);
        }

        static FieldSpec email() {
            return new FieldSpec("email", "email", "Email", InputType.EMAIL,
                    true, 150, "name@example.com", "",
                    Integer.MIN_VALUE, Integer.MAX_VALUE, List.of(),
                    null, null, null, null, false);
        }

        static FieldSpec password() {
            return new FieldSpec("password", "password", "Temporary password",
                    InputType.PASSWORD, true, 72, "At least 8 characters", "",
                    Integer.MIN_VALUE, Integer.MAX_VALUE, List.of(),
                    null, null, null, null, false);
        }

        static FieldSpec integer(
                String key, String label, boolean required,
                int minimum, int maximum, String defaultValue) {
            return new FieldSpec(key, key, label, InputType.INTEGER, required,
                    20, "", defaultValue, minimum, maximum, List.of(),
                    null, null, null, null, false);
        }

        static FieldSpec decimal(String key, String label) {
            return new FieldSpec(key, key, label, InputType.DECIMAL, true,
                    20, "0.1", "", Integer.MIN_VALUE, Integer.MAX_VALUE,
                    List.of(), null, null, null, null, false);
        }

        static FieldSpec select(
                String key, String label, boolean required,
                String defaultValue, String... options) {
            return new FieldSpec(key, key, label, InputType.SELECT, required,
                    100, "", defaultValue, Integer.MIN_VALUE, Integer.MAX_VALUE,
                    List.of(options), null, null, null, null, false);
        }

        static FieldSpec lookup(
                String key, String label, boolean required,
                String source, String valueKey, String labelKey,
                String arrayName, boolean studentsOnly) {
            return new FieldSpec(key, key, label, InputType.SELECT_ID,
                    required, 100, "", "", Integer.MIN_VALUE,
                    Integer.MAX_VALUE, List.of(), source, arrayName,
                    valueKey, labelKey, studentsOnly);
        }

        static FieldSpec mappedLookup(
                String key, String payloadKey, String label, boolean required,
                String source, String valueKey, String labelKey,
                String arrayName) {
            return new FieldSpec(key, payloadKey, label, InputType.SELECT,
                    required, 100, "", "", Integer.MIN_VALUE,
                    Integer.MAX_VALUE, List.of(), source, arrayName,
                    valueKey, labelKey, false);
        }

        static FieldSpec date(String key, String label) {
            return new FieldSpec(key, key, label, InputType.DATE, false,
                    30, "", "", Integer.MIN_VALUE, Integer.MAX_VALUE,
                    List.of(), null, null, null, null, false);
        }

        static FieldSpec bool(String key, String label, String defaultValue) {
            return new FieldSpec(key, key, label, InputType.BOOLEAN, false,
                    5, "", defaultValue, Integer.MIN_VALUE, Integer.MAX_VALUE,
                    List.of(), null, null, null, null, false);
        }
    }

    private enum Module {
        USERS(
                "USER_MANAGEMENT", "User Management", "Manage accounts and assigned access roles.",
                "User", "userId", "users", "users", true,
                List.of(new RequestSpec("primary", "users")),
                columns("userId:ID:75", "name:Name:160", "email:Email:230",
                        "role:Role:100", "createdAt:Created:170")),
        BRANCHES(
                "BRANCH_MANAGEMENT", "Branch Management", "Manage engineering branches used by student profiles.",
                "Branch", "branchId", "branches", "branches", true,
                List.of(new RequestSpec("primary", "branches")),
                columns("branchId:ID:75", "name:Branch:230", "code:Code:130")),
        SEMESTERS(
                "SEMESTER_MANAGEMENT", "Semester Management", "Manage the semester catalogue used by subjects and student profiles.",
                "Semester", "semesterId", "semesters", "semesters", true,
                List.of(new RequestSpec("primary", "semesters")),
                columns("semesterId:ID:75", "semesterNumber:Semester:150")),
        SUBJECTS(
                "SUBJECT_MANAGEMENT", "Subject Management", "Manage subjects and their branch, semester, and credit details.",
                "Subject", "subjectId", "subjects", "subjects", true,
                List.of(new RequestSpec("primary", "subjects"),
                        new RequestSpec("branches", "branches"),
                        new RequestSpec("semesters", "semesters")),
                columns("subjectId:ID:75", "code:Code:120", "name:Subject:230",
                        "branchId:Branch:170", "semesterId:Semester:130",
                        "credits:Credits:95")),
        CAREERS(
                "CAREER_MANAGEMENT", "Career Management", "Maintain career paths available to roadmap planning.",
                "Career", "careerId", "content/careers", "content/careers", true,
                List.of(new RequestSpec("primary", "content")),
                columns("careerId:ID:75", "name:Career path:230",
                        "description:Description:360")),
        ROADMAPS(
                "ROADMAP_MANAGEMENT", "Roadmap Management", "Manage student roadmaps, career targets, and schedules.",
                "Roadmap", "roadmapId", "content/roadmaps",
                "content/roadmaps", true,
                List.of(new RequestSpec("primary", "content/roadmaps"),
                        new RequestSpec("users", "users"),
                        new RequestSpec("content", "content")),
                columns("roadmapId:ID:75", "userName:Student:160",
                        "title:Title:220", "careerPath:Career:180",
                        "targetDate:Target date:130", "status:Status:110")),
        ROADMAP_ITEMS(
                "ROADMAP_ITEMS_MANAGEMENT", "Roadmap Items Management",
                "Manage ordered learning steps and their target dates, subjects, and estimates.",
                "Roadmap item", "itemId", "content/roadmap-items",
                "content/roadmap-items", true,
                List.of(new RequestSpec("primary", "content/roadmap-items"),
                        new RequestSpec("roadmaps", "content/roadmaps"),
                        new RequestSpec("skills", "skills"),
                        new RequestSpec("subjects", "subjects")),
                columns("itemId:ID:70", "roadmapId:Roadmap:170",
                        "title:Learning step:220", "skillName:Skill:150",
                        "sequenceOrder:Order:80", "status:Status:115",
                        "targetDate:Target date:130",
                        "estimatedMinutes:Minutes:95")),
        SKILLS(
                "SKILLS_MANAGEMENT", "Skills Management", "Maintain skills associated with careers and learning resources.",
                "Skill", "skillId", "skills", "skills", true,
                List.of(new RequestSpec("primary", "skills")),
                columns("skillId:ID:75", "name:Skill:190",
                        "category:Category:160", "description:Description:360")),
        RESOURCES(
                "LEARNING_RESOURCE_MANAGEMENT", "Learning Resources Management",
                "Manage learning links, resource types, difficulty, and catalogue mappings.",
                "Learning resource", "resourceId", "content/resources",
                "content/resources", true,
                List.of(new RequestSpec("primary", "content"),
                        new RequestSpec("skills", "skills"),
                        new RequestSpec("subjects", "subjects")),
                columns("resourceId:ID:70", "title:Title:220", "type:Type:115",
                        "difficulty:Difficulty:130", "verified:Verified:90",
                        "skillId:Skill:150", "subjectId:Subject:170")),
        STUDENT_PROGRESS(
                "STUDENT_PROGRESS", "Student Progress", "Monitor student profiles, completed tasks, learning resources, and recent resource activity.",
                "Student", "userId", null, null, false,
                List.of(new RequestSpec("primary", "progress")),
                columns("userId:ID:75", "name:Student:170", "email:Email:220",
                        "branchName:Branch:150", "semesterNumber:Semester:100",
                        "careerGoal:Career goal:180", "completedTasks:Tasks done:100",
                        "totalTasks:Tasks:85", "completedResources:Resources done:130",
                        "trackedResources:Resources:110",
                        "lastResourceAccessed:Last resource activity:190")),
        ACTIVITY(
                "ACTIVITY_LOGS", "Activity Logs", "Review recent account and learning-resource activity from the backend.",
                "Activity", "type", null, null, false,
                List.of(new RequestSpec("primary", "activity")),
                columns("occurredAt:Date and time:190", "type:Event:170",
                        "description:Activity:460")),
        REPORTS(
                "REPORTS", "Reports", "Review database-backed platform metrics and export reports.",
                "Report metric", "metric", null, null, false,
                List.of(new RequestSpec("primary", "reports/summary")),
                columns("metric:Metric:240", "value:Value:150"));

        private final String key;
        private final String title;
        private final String description;
        private final String singular;
        private final String idField;
        private final String collectionEndpoint;
        private final String itemEndpoint;
        private final boolean writable;
        private final List<RequestSpec> requests;
        private final List<Column> columns;

        Module(
                String key,
                String title,
                String description,
                String singular,
                String idField,
                String collectionEndpoint,
                String itemEndpoint,
                boolean writable,
                List<RequestSpec> requests,
                List<Column> columns) {
            this.key = key;
            this.title = title;
            this.description = description;
            this.singular = singular;
            this.idField = idField;
            this.collectionEndpoint = collectionEndpoint;
            this.itemEndpoint = itemEndpoint;
            this.writable = writable;
            this.requests = requests;
            this.columns = columns;
        }

        static Module fromKey(String key) {
            for (Module module : values()) {
                if (module.key.equals(key)) {
                    return module;
                }
            }
            throw new IllegalArgumentException(
                    "Unknown admin module: " + key
            );
        }

        Map<String, String> filterFields() {
            Map<String, String> filters = new LinkedHashMap<>();
            switch (this) {
                case USERS -> filters.put("role", "Role");
                case SUBJECTS -> {
                    filters.put("branchId", "Branch");
                    filters.put("semesterId", "Semester");
                }
                case ROADMAPS -> filters.put("status", "Status");
                case ROADMAP_ITEMS -> filters.put("status", "Status");
                case SKILLS -> filters.put("category", "Category");
                case RESOURCES -> {
                    filters.put("type", "Type");
                    filters.put("difficulty", "Difficulty");
                    filters.put("verified", "Verified");
                }
                case STUDENT_PROGRESS -> filters.put("branchName", "Branch");
                case ACTIVITY -> filters.put("type", "Event");
                default -> { }
            }
            return filters;
        }

        List<FieldSpec> fields(boolean creating) {
            return switch (this) {
                case USERS -> {
                    List<FieldSpec> fields = new ArrayList<>(List.of(
                            FieldSpec.text("name", "Name", 100, true),
                            FieldSpec.email(),
                            FieldSpec.select("role", "Role", true, "STUDENT",
                                    "STUDENT", "ADMIN")
                    ));
                    if (creating) {
                        fields.add(2, FieldSpec.password());
                    }
                    yield fields;
                }
                case BRANCHES -> List.of(
                        FieldSpec.text("name", "Branch name", 100, true),
                        FieldSpec.text("code", "Branch code", 20, true));
                case SEMESTERS -> List.of(
                        FieldSpec.integer("semesterNumber", "Semester number",
                                true, 1, 8, "1"));
                case SUBJECTS -> List.of(
                        FieldSpec.lookup("branchId", "Branch", true,
                                "branches", "branchId", "name", null, false),
                        FieldSpec.lookup("semesterId", "Semester", true,
                                "semesters", "semesterId", "semesterNumber",
                                null, false),
                        FieldSpec.text("code", "Subject code", 30, true),
                        FieldSpec.text("name", "Subject name", 150, true),
                        FieldSpec.decimal("credits", "Credits"),
                        FieldSpec.area("description", "Description", 2000));
                case CAREERS -> List.of(
                        FieldSpec.text("name", "Career path", 100, true),
                        FieldSpec.area("description", "Description", 2000));
                case ROADMAPS -> List.of(
                        FieldSpec.lookup("userId", "Student", true,
                                "users", "userId", "name", null, true),
                        FieldSpec.text("title", "Roadmap title", 150, true),
                        FieldSpec.mappedLookup("careerPath", "careerPath",
                                "Career path", true, "content", "name",
                                "name", "careers"),
                        FieldSpec.area("description", "Description", 2000),
                        FieldSpec.date("startDate", "Start date"),
                        FieldSpec.date("targetDate", "Target date"),
                        FieldSpec.select("status", "Status", true, "ACTIVE",
                                "ACTIVE", "PAUSED", "COMPLETED"));
                case ROADMAP_ITEMS -> List.of(
                        FieldSpec.lookup("roadmapId", "Roadmap", true,
                                "roadmaps", "roadmapId", "title", null, false),
                        FieldSpec.lookup("skillId", "Skill", false,
                                "skills", "skillId", "name", null, false),
                        FieldSpec.text("title", "Learning step", 150, true),
                        FieldSpec.area("description", "Description", 2000),
                        FieldSpec.integer("sequenceOrder", "Order", true,
                                1, Integer.MAX_VALUE, "1"),
                        FieldSpec.select("status", "Status", true, "PENDING",
                                "PENDING", "IN_PROGRESS", "COMPLETED"),
                        FieldSpec.date("targetDate", "Target date"),
                        FieldSpec.lookup("subjectId", "Subject", false,
                                "subjects", "subjectId", "name", null, false),
                        FieldSpec.integer("estimatedMinutes", "Estimated minutes",
                                false, 1, Integer.MAX_VALUE, ""));
                case SKILLS -> List.of(
                        FieldSpec.text("name", "Skill name", 100, true),
                        FieldSpec.text("category", "Category", 100, false),
                        FieldSpec.area("description", "Description", 2000));
                case RESOURCES -> List.of(
                        FieldSpec.text("title", "Resource title", 200, true),
                        FieldSpec.select("type", "Resource type", true, "WEBSITE",
                                "VIDEO", "PDF", "BOOK", "WEBSITE", "COURSE",
                                "DOCUMENTATION"),
                        FieldSpec.text("url", "URL", 500, false),
                        FieldSpec.area("description", "Description", 2000),
                        FieldSpec.select("difficulty", "Difficulty", true,
                                "BEGINNER", "BEGINNER", "INTERMEDIATE",
                                "ADVANCED"),
                        FieldSpec.bool("verified", "Verified", "false"),
                        FieldSpec.lookup("skillId", "Skill", false,
                                "skills", "skillId", "name", null, false),
                        FieldSpec.lookup("subjectId", "Subject", false,
                                "subjects", "subjectId", "name", null, false));
                default -> List.of();
            };
        }

        private static List<Column> columns(String... definitions) {
            List<Column> columns = new ArrayList<>();
            for (String definition : definitions) {
                String[] parts = definition.split(":", 3);
                double width = Double.parseDouble(parts[2]);
                columns.add(new Column(
                        parts[0],
                        parts[1],
                        width,
                        Math.min(75, width)
                ));
            }
            return List.copyOf(columns);
        }
    }
}
