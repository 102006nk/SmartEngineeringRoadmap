package com.smartengineering.roadmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class RoadmapApplication extends Application {
    private static final String[] BRANCHES = {
        "Computer Engineering",
        "Electronics & Communication",
        "Mechanical Engineering",
        "Civil Engineering"
    };

    private final List<StudyTask> studyTasks = new ArrayList<>(List.of(
        new StudyTask("Review graph algorithms", "Data Structures", "09:30", "45 min", false),
        new StudyTask("Complete SQL practice set", "Database Systems", "11:00", "30 min", false),
        new StudyTask("Watch network protocols lecture", "Computer Networks", "14:00", "40 min", true)
    ));

    private BorderPane shell;
    private VBox pageContent;
    private Label pageTitle;
    private Label pageSubtitle;
    private ComboBox<String> branchSelector;
    private ComboBox<Integer> yearSelector;
    private ComboBox<Integer> semesterSelector;
    private TextField resourceSearch;
    private ComboBox<String> resourceType;
    private String currentPage = "Dashboard";

    @Override
    public void start(Stage stage) {
        shell = new BorderPane();
        shell.getStyleClass().add("app-root");
        shell.setLeft(createSidebar());

        VBox main = new VBox(0);
        main.getStyleClass().add("main-area");
        main.getChildren().addAll(createHeader(), createPageViewport());
        shell.setCenter(main);

        Scene scene = new Scene(shell, 1440, 900);
        scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
        stage.setTitle("Smart Engineering Roadmap");
        stage.setMinWidth(1120);
        stage.setMinHeight(740);
        stage.setScene(scene);
        stage.show();
        showPage("Dashboard");
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(0);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(244);
        sidebar.setMinWidth(224);

        HBox brand = new HBox(12);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.getStyleClass().add("brand");
        StackPane brandMark = new StackPane(new Label("S"));
        brandMark.getStyleClass().add("brand-mark");
        Label brandName = new Label("Pathfinder");
        brandName.getStyleClass().add("brand-name");
        brand.getChildren().addAll(brandMark, brandName);

        VBox profile = new VBox(4,
            new Label("STUDENT WORKSPACE"),
            new Label("Your engineering journey"));
        profile.getStyleClass().add("sidebar-profile");
        profile.getChildren().get(0).getStyleClass().add("eyebrow");
        profile.getChildren().get(1).getStyleClass().add("sidebar-profile-name");

        Label navLabel = new Label("LEARNING");
        navLabel.getStyleClass().addAll("eyebrow", "nav-label");
        VBox navigation = new VBox(7);
        navigation.getChildren().addAll(
            navButton("Dashboard", "▦"),
            navButton("My roadmap", "⌁"),
            navButton("Skills", "◇"),
            navButton("Resources", "▤"),
            navButton("Study progress", "◷")
        );

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        VBox sidebarFoot = new VBox(8,
            new Separator(),
            new Label("BUILT FOR YOUR NEXT MILESTONE"),
            new Label("Plan with purpose. Learn with direction."));
        sidebarFoot.getStyleClass().add("sidebar-foot");
        sidebarFoot.getChildren().get(1).getStyleClass().add("eyebrow");
        sidebarFoot.getChildren().get(2).getStyleClass().add("sidebar-foot-note");

        sidebar.getChildren().addAll(brand, profile, navLabel, navigation, spacer, sidebarFoot);
        return sidebar;
    }

    private Button navButton(String title, String icon) {
        Label glyph = new Label(icon);
        glyph.getStyleClass().add("nav-icon");
        Label text = new Label(title);
        text.getStyleClass().add("nav-text");
        HBox content = new HBox(13, glyph, text);
        content.setAlignment(Pos.CENTER_LEFT);
        Button button = new Button();
        button.setGraphic(content);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.getStyleClass().add("nav-button");
        if (title.equals(currentPage)) {
            button.getStyleClass().add("nav-button-active");
        }
        button.setOnAction(event -> showPage(title));
        return button;
    }

    private VBox createHeader() {
        pageTitle = new Label();
        pageTitle.getStyleClass().add("page-title");
        pageSubtitle = new Label();
        pageSubtitle.getStyleClass().add("page-subtitle");
        VBox pageHeading = new VBox(4, pageTitle, pageSubtitle);

        branchSelector = new ComboBox<>();
        branchSelector.getItems().addAll(BRANCHES);
        branchSelector.setValue(BRANCHES[0]);
        branchSelector.setPrefWidth(214);
        branchSelector.setPromptText("Engineering branch");
        branchSelector.setTooltip(new Tooltip("Select your engineering branch"));

        yearSelector = new ComboBox<>();
        yearSelector.getItems().addAll(1, 2, 3, 4);
        yearSelector.setValue(3);
        yearSelector.setPrefWidth(96);

        semesterSelector = new ComboBox<>();
        semesterSelector.getItems().addAll(1, 2);
        semesterSelector.setValue(1);
        semesterSelector.setPrefWidth(118);

        branchSelector.setOnAction(event -> refreshPage());
        yearSelector.setOnAction(event -> refreshPage());
        semesterSelector.setOnAction(event -> refreshPage());

        Label branchLabel = new Label("BRANCH");
        branchLabel.getStyleClass().add("selector-label");
        VBox branchPicker = new VBox(5, branchLabel, branchSelector);
        Label yearLabel = new Label("YEAR");
        yearLabel.getStyleClass().add("selector-label");
        VBox yearPicker = new VBox(5, yearLabel, yearSelector);
        Label semesterLabel = new Label("SEMESTER");
        semesterLabel.getStyleClass().add("selector-label");
        VBox semesterPicker = new VBox(5, semesterLabel, semesterSelector);

        Label demoBadge = new Label("●  DEMO DATA");
        demoBadge.getStyleClass().add("demo-badge");
        demoBadge.setTooltip(new Tooltip(
            "This screen uses local sample data. Live backend API integration has not been verified."));

        HBox controls = new HBox(12, branchPicker, yearPicker, semesterPicker, demoBadge);
        controls.setAlignment(Pos.CENTER_RIGHT);

        HBox header = new HBox(24, pageHeading, controls);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(pageHeading, Priority.ALWAYS);
        header.getStyleClass().add("topbar");
        return new VBox(header, new Separator());
    }

    private ScrollPane createPageViewport() {
        pageContent = new VBox(22);
        pageContent.getStyleClass().add("page-content");
        ScrollPane scrollPane = new ScrollPane(pageContent);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("page-scroll");
        return scrollPane;
    }

    private void showPage(String page) {
        currentPage = page;
        pageTitle.setText(page);
        pageSubtitle.setText("Computer Engineering  ·  Year 3  ·  Semester 1");
        refreshPage();
    }

    private void refreshPage() {
        if (pageContent == null) {
            return;
        }
        String branch = branchSelector.getValue();
        int year = yearSelector.getValue();
        int semester = (year - 1) * 2 + semesterSelector.getValue();
        pageSubtitle.setText(branch + "  ·  Year " + year + "  ·  Semester " + semester);
        pageContent.getChildren().setAll(switch (currentPage) {
            case "My roadmap" -> roadmapPage();
            case "Skills" -> skillsPage();
            case "Resources" -> resourcesPage();
            case "Study progress" -> progressPage();
            default -> dashboardPage();
        });
        if (currentPage.equals("Resources")) {
            renderResourceList();
        }
        shell.setLeft(createSidebar());
    }

    private List<javafx.scene.Node> dashboardPage() {
        List<javafx.scene.Node> nodes = new ArrayList<>();

        HBox welcome = new HBox(16);
        welcome.setAlignment(Pos.CENTER_LEFT);
        VBox welcomeText = new VBox(5,
            new Label("Good morning, Alex"),
            new Label("A clear plan turns ambitious goals into daily progress."));
        welcomeText.getChildren().get(0).getStyleClass().add("welcome-title");
        welcomeText.getChildren().get(1).getStyleClass().add("welcome-subtitle");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button roadmapButton = primaryButton("View my roadmap");
        roadmapButton.setOnAction(event -> showPage("My roadmap"));
        welcome.getChildren().addAll(welcomeText, spacer, roadmapButton);
        nodes.add(welcome);

        GridPane metrics = new GridPane();
        metrics.setHgap(16);
        metrics.setVgap(16);
        setEqualColumnWidths(metrics, 4);
        metrics.add(statCard("ROADMAP COMPLETION", "68%", "↑ 8% this month", "mint", "↗"), 0, 0);
        metrics.add(statCard("SKILLS IN PROGRESS", "12", "4 ready to showcase", "blue", "◇"), 1, 0);
        metrics.add(statCard("STUDY HOURS", "18.5", "of 24 hours this week", "violet", "◷"), 2, 0);
        metrics.add(statCard("RESOURCES SAVED", "07", "Keep your best finds close", "amber", "▤"), 3, 0);
        nodes.add(metrics);

        HBox overview = new HBox(18, semesterOverviewCard(), weeklyPlanCard());
        HBox.setHgrow(overview.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(overview.getChildren().get(1), Priority.ALWAYS);
        ((Region) overview.getChildren().get(0)).setMaxWidth(Double.MAX_VALUE);
        ((Region) overview.getChildren().get(1)).setMaxWidth(Double.MAX_VALUE);
        nodes.add(overview);

        HBox subjectsHeading = sectionHeading("Your subject roadmap", "Explore the semester at a glance");
        Button seeAll = textButton("See full roadmap  →");
        seeAll.setOnAction(event -> showPage("My roadmap"));
        ((Region) subjectsHeading.getChildren().get(0)).setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(subjectsHeading.getChildren().get(0), Priority.ALWAYS);
        subjectsHeading.getChildren().add(seeAll);
        nodes.add(subjectsHeading);
        nodes.add(subjectCards());
        return nodes;
    }

    private VBox semesterOverviewCard() {
        VBox card = card();
        card.setSpacing(18);
        card.getChildren().addAll(
            cardHeading("Semester snapshot", "Your learning, in focus"),
            new Separator()
        );
        HBox completion = new HBox(16);
        completion.setAlignment(Pos.CENTER_LEFT);
        StackPane ring = new StackPane();
        ring.getStyleClass().add("progress-ring");
        Label percent = new Label("68%");
        percent.getStyleClass().add("ring-label");
        ring.getChildren().add(percent);
        VBox details = new VBox(8,
            new Label("On a strong learning streak"),
            new Label("You're ahead of your weekly target. Keep the momentum going."));
        details.getChildren().get(0).getStyleClass().add("body-strong");
        details.getChildren().get(1).getStyleClass().add("body-muted");
        ((Label) details.getChildren().get(1)).setWrapText(true);
        completion.getChildren().addAll(ring, details);

        HBox streak = new HBox(10,
            chip("5 DAY STREAK", "chip-mint"),
            chip("NEXT: DATABASES", "chip-blue"));
        card.getChildren().addAll(completion, streak);
        return card;
    }

    private VBox weeklyPlanCard() {
        VBox card = card();
        card.setSpacing(13);
        card.getChildren().add(cardHeading("Today's study plan", "3 sessions · 1h 55m"));
        int index = 0;
        for (StudyTask task : studyTasks) {
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            Label time = new Label(task.time);
            time.getStyleClass().add("task-time");
            VBox taskInfo = new VBox(4, new Label(task.title), new Label(task.subject));
            taskInfo.getChildren().get(0).getStyleClass().add("body-strong");
            taskInfo.getChildren().get(1).getStyleClass().add("body-muted");
            HBox.setHgrow(taskInfo, Priority.ALWAYS);
            Label duration = new Label(task.duration);
            duration.getStyleClass().add("task-duration");
            row.getChildren().addAll(taskMarker(index++), time, taskInfo, duration);
            card.getChildren().add(row);
        }
        Button openSchedule = textButton("Open study progress  →");
        openSchedule.setOnAction(event -> showPage("Study progress"));
        card.getChildren().add(openSchedule);
        return card;
    }

    private VBox subjectCards() {
        VBox list = new VBox(12);
        for (SubjectData subject : subjectsForBranch()) {
            HBox row = new HBox(16);
            row.setAlignment(Pos.CENTER_LEFT);
            Label badge = new Label(subject.code);
            badge.getStyleClass().addAll("subject-badge", subject.colorClass);
            VBox details = new VBox(5, new Label(subject.name), new Label(subject.subtitle));
            details.getChildren().get(0).getStyleClass().add("body-strong");
            details.getChildren().get(1).getStyleClass().add("body-muted");
            HBox.setHgrow(details, Priority.ALWAYS);
            VBox progress = new VBox(5, progressBar(subject.progress, subject.colorClass),
                new Label(subject.progress + "% complete"));
            progress.getChildren().get(1).getStyleClass().add("progress-caption");
            progress.setPrefWidth(190);
            row.getChildren().addAll(badge, details, progress, chip(subject.status, "chip-neutral"));
            row.getStyleClass().add("subject-row");
            list.getChildren().add(row);
        }
        return list;
    }

    private List<javafx.scene.Node> roadmapPage() {
        List<javafx.scene.Node> nodes = new ArrayList<>();
        nodes.add(pageIntro("A roadmap built around your degree",
            "Follow subject milestones and connect every course to practical skills."));

        FlowPane highlights = new FlowPane(12, 12);
        highlights.getChildren().addAll(
            chip("4 SUBJECTS THIS SEMESTER", "chip-blue"),
            chip("12 SKILLS MAPPED", "chip-mint"),
            chip("3 MILESTONES LEFT", "chip-violet")
        );
        nodes.add(highlights);
        nodes.add(sectionHeading("Semester learning path", "Subject milestones and completion"));

        for (SubjectData subject : subjectsForBranch()) {
            VBox subjectCard = card();
            HBox head = new HBox(14);
            head.setAlignment(Pos.CENTER_LEFT);
            Label badge = new Label(subject.code);
            badge.getStyleClass().addAll("subject-badge", subject.colorClass);
            VBox title = new VBox(4, new Label(subject.name), new Label(subject.subtitle));
            title.getChildren().get(0).getStyleClass().add("card-title");
            title.getChildren().get(1).getStyleClass().add("body-muted");
            HBox.setHgrow(title, Priority.ALWAYS);
            head.getChildren().addAll(badge, title, chip(subject.progress + "% COMPLETE", "chip-neutral"));
            subjectCard.getChildren().addAll(head, new Separator());
            for (Milestone milestone : subject.milestones) {
                HBox milestoneRow = new HBox(12);
                milestoneRow.setAlignment(Pos.CENTER_LEFT);
                Label mark = new Label(milestone.complete ? "✓" : "○");
                mark.getStyleClass().add(milestone.complete ? "milestone-done" : "milestone-pending");
                Label milestoneText = new Label(milestone.name);
                milestoneText.getStyleClass().add(milestone.complete ? "milestone-complete-text" : "body-strong");
                HBox.setHgrow(milestoneText, Priority.ALWAYS);
                milestoneRow.getChildren().addAll(mark, milestoneText,
                    chip(milestone.skill, "chip-neutral"));
                subjectCard.getChildren().add(milestoneRow);
            }
            subjectCard.setSpacing(13);
            nodes.add(subjectCard);
        }
        return nodes;
    }

    private List<javafx.scene.Node> skillsPage() {
        List<javafx.scene.Node> nodes = new ArrayList<>();
        nodes.add(pageIntro("Build skills that travel with you",
            "Track technical strengths and the next practical capability to develop."));

        HBox summary = new HBox(16,
            statCard("SKILLS TRACKED", "12", "Across your current roadmap", "blue", "◇"),
            statCard("IN PROGRESS", "08", "Keep making steady progress", "mint", "↗"),
            statCard("READY TO SHOWCASE", "04", "Add these to your portfolio", "violet", "✦"));
        for (javafx.scene.Node node : summary.getChildren()) {
            HBox.setHgrow(node, Priority.ALWAYS);
        }
        nodes.add(summary);
        nodes.add(sectionHeading("Your skill portfolio", "Core competencies for " + branchSelector.getValue()));

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        setEqualColumnWidths(grid, 2);
        List<SkillData> skills = skillsForBranch();
        for (int i = 0; i < skills.size(); i++) {
            SkillData skill = skills.get(i);
            VBox skillCard = card();
            HBox head = new HBox(10, skillGlyph(skill.icon, skill.colorClass), new Label(skill.name));
            head.setAlignment(Pos.CENTER_LEFT);
            head.getChildren().get(1).getStyleClass().add("card-title");
            Label description = new Label(skill.description);
            description.getStyleClass().add("body-muted");
            description.setWrapText(true);
            HBox foot = new HBox(8, progressBar(skill.progress, skill.colorClass),
                new Label(skill.progress + "%"));
            foot.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(foot.getChildren().get(0), Priority.ALWAYS);
            foot.getChildren().get(1).getStyleClass().add("progress-caption");
            skillCard.getChildren().addAll(head, description, foot, chip(skill.level, "chip-neutral"));
            skillCard.setSpacing(14);
            grid.add(skillCard, i % 2, i / 2);
        }
        nodes.add(grid);
        return nodes;
    }

    private List<javafx.scene.Node> resourcesPage() {
        List<javafx.scene.Node> nodes = new ArrayList<>();
        nodes.add(pageIntro("A curated library for your next step",
            "Find quality learning material connected to your subjects and skills."));

        resourceSearch = new TextField();
        resourceSearch.setPromptText("Search resources, subjects, or skills...");
        resourceSearch.getStyleClass().add("resource-search");
        resourceType = new ComboBox<>();
        resourceType.getItems().addAll("All types", "Course", "Video", "Documentation", "Practice");
        resourceType.setValue("All types");
        resourceType.setPrefWidth(180);
        HBox filters = new HBox(12, resourceSearch, resourceType);
        HBox.setHgrow(resourceSearch, Priority.ALWAYS);
        resourceSearch.textProperty().addListener((observable, oldValue, newValue) -> renderResourceList());
        resourceType.setOnAction(event -> renderResourceList());
        nodes.add(filters);
        nodes.add(sectionHeading("Recommended for your semester", "Sample resources · external links"));

        VBox resourceList = new VBox(12);
        resourceList.setId("resource-list");
        nodes.add(resourceList);
        return nodes;
    }

    private List<javafx.scene.Node> progressPage() {
        List<javafx.scene.Node> nodes = new ArrayList<>();
        nodes.add(pageIntro("Small consistent steps add up",
            "A snapshot of your study rhythm, completed tasks, and upcoming sessions."));

        HBox stats = new HBox(16,
            statCard("THIS WEEK", "18.5 h", "Goal: 24 hours", "blue", "◷"),
            statCard("TASKS COMPLETED", "16", "4 more than last week", "mint", "✓"),
            statCard("CURRENT STREAK", "5 days", "Your best: 12 days", "violet", "✦"));
        for (javafx.scene.Node node : stats.getChildren()) {
            HBox.setHgrow(node, Priority.ALWAYS);
        }
        nodes.add(stats);

        VBox plan = card();
        plan.setSpacing(14);
        plan.getChildren().add(cardHeading("Your study sessions", "A balanced week of focused learning"));
        for (int i = 0; i < studyTasks.size(); i++) {
            StudyTask task = studyTasks.get(i);
            HBox row = new HBox(14);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getChildren().addAll(taskMarker(i), new Label(task.time));
            row.getChildren().get(1).getStyleClass().add("task-time");
            VBox info = new VBox(4, new Label(task.title), new Label(task.subject + "  ·  " + task.duration));
            info.getChildren().get(0).getStyleClass().add("body-strong");
            info.getChildren().get(1).getStyleClass().add("body-muted");
            HBox.setHgrow(info, Priority.ALWAYS);
            Button toggle = textButton(task.complete ? "Completed ✓" : "Mark complete");
            toggle.setOnAction(event -> {
                task.complete = !task.complete;
                refreshPage();
            });
            row.getChildren().addAll(info, toggle);
            plan.getChildren().add(row);
            if (i < studyTasks.size() - 1) {
                plan.getChildren().add(new Separator());
            }
        }
        nodes.add(plan);

        VBox goals = card();
        goals.setSpacing(14);
        goals.getChildren().add(cardHeading("Weekly focus", "Make your study time count"));
        goals.getChildren().add(goalRow("Complete 20 focused study hours", 0.77, "18.5 / 24 hours"));
        goals.getChildren().add(goalRow("Finish 3 subject milestones", 0.66, "2 / 3 milestones"));
        goals.getChildren().add(goalRow("Review 5 saved learning resources", 0.40, "2 / 5 resources"));
        nodes.add(goals);
        return nodes;
    }

    private void renderResourceList() {
        if (pageContent == null || !currentPage.equals("Resources")) {
            return;
        }
        VBox list = (VBox) pageContent.lookup("#resource-list");
        if (list == null) {
            return;
        }
        String query = resourceSearch.getText() == null
            ? ""
            : resourceSearch.getText().trim().toLowerCase(Locale.ROOT);
        String type = resourceType.getValue();
        List<ResourceData> filtered = resources().stream()
            .filter(resource -> type == null || type.equals("All types") || resource.type.equals(type))
            .filter(resource -> query.isEmpty()
                || (resource.title + " " + resource.subject + " " + resource.description + " " + resource.skill)
                    .toLowerCase(Locale.ROOT).contains(query))
            .toList();

        list.getChildren().clear();
        if (filtered.isEmpty()) {
            Label empty = new Label("No matching resources. Try a different search or type.");
            empty.getStyleClass().add("body-muted");
            list.getChildren().add(empty);
            return;
        }
        for (ResourceData resource : filtered) {
            HBox row = new HBox(16);
            row.setAlignment(Pos.CENTER_LEFT);
            Label icon = new Label(resource.icon);
            icon.getStyleClass().addAll("resource-icon", resource.colorClass);
            VBox details = new VBox(6,
                new Label(resource.title),
                new Label(resource.description),
                new Label(resource.subject + "  ·  " + resource.skill));
            details.getChildren().get(0).getStyleClass().add("body-strong");
            details.getChildren().get(1).getStyleClass().add("body-muted");
            ((Label) details.getChildren().get(1)).setWrapText(true);
            details.getChildren().get(2).getStyleClass().add("resource-meta");
            HBox.setHgrow(details, Priority.ALWAYS);
            VBox info = new VBox(6, chip(resource.type.toUpperCase(Locale.ROOT), "chip-neutral"),
                new Label(resource.duration));
            info.setAlignment(Pos.CENTER_RIGHT);
            info.getChildren().get(1).getStyleClass().add("body-muted");
            Button open = primaryButton("Open");
            open.setOnAction(event -> getHostServices().showDocument(resource.url));
            row.getChildren().addAll(icon, details, info, open);
            row.getStyleClass().add("resource-row");
            list.getChildren().add(row);
        }
    }

    private VBox statCard(String title, String value, String note, String colorClass, String icon) {
        VBox card = card();
        HBox top = new HBox(8, new Label(title), skillGlyph(icon, colorClass));
        top.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(top.getChildren().get(0), Priority.ALWAYS);
        top.getChildren().get(0).getStyleClass().add("stat-label");
        Label number = new Label(value);
        number.getStyleClass().add("stat-value");
        Label helper = new Label(note);
        helper.getStyleClass().add("stat-note");
        card.getChildren().addAll(top, number, helper);
        card.setSpacing(12);
        return card;
    }

    private VBox goalRow(String title, double value, String detail) {
        VBox row = new VBox(8);
        HBox labels = new HBox(new Label(title), new Region(), new Label(detail));
        labels.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(labels.getChildren().get(1), Priority.ALWAYS);
        labels.getChildren().get(0).getStyleClass().add("body-strong");
        labels.getChildren().get(2).getStyleClass().add("body-muted");
        row.getChildren().addAll(labels, progressBar(value, "mint"));
        return row;
    }

    private HBox sectionHeading(String title, String subtitle) {
        Label heading = new Label(title);
        heading.getStyleClass().add("section-title");
        Label helper = new Label(subtitle);
        helper.getStyleClass().add("body-muted");
        VBox text = new VBox(4, heading, helper);
        HBox row = new HBox(text);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private VBox cardHeading(String title, String subtitle) {
        Label heading = new Label(title);
        heading.getStyleClass().add("card-title");
        Label helper = new Label(subtitle);
        helper.getStyleClass().add("body-muted");
        return new VBox(4, heading, helper);
    }

    private VBox pageIntro(String title, String subtitle) {
        Label heading = new Label(title);
        heading.getStyleClass().add("welcome-title");
        Label helper = new Label(subtitle);
        helper.getStyleClass().add("welcome-subtitle");
        return new VBox(5, heading, helper);
    }

    private VBox card() {
        VBox card = new VBox(12);
        card.getStyleClass().add("surface-card");
        return card;
    }

    private ProgressBar progressBar(double value, String colorClass) {
        ProgressBar bar = new ProgressBar(value / 100.0);
        bar.getStyleClass().addAll("progress-bar", "progress-" + colorClass);
        bar.setMaxWidth(Double.MAX_VALUE);
        return bar;
    }

    private Label chip(String text, String colorClass) {
        Label chip = new Label(text);
        chip.getStyleClass().addAll("chip", colorClass);
        return chip;
    }

    private Label skillGlyph(String text, String colorClass) {
        Label glyph = new Label(text);
        glyph.getStyleClass().addAll("skill-glyph", colorClass);
        return glyph;
    }

    private Label taskMarker(int index) {
        Label marker = new Label("•");
        marker.getStyleClass().addAll("task-marker", "marker-" + (index % 3));
        return marker;
    }

    private Button primaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("primary-button");
        return button;
    }

    private Button textButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("text-button");
        return button;
    }

    private void setEqualColumnWidths(GridPane grid, int count) {
        for (int i = 0; i < count; i++) {
            ColumnConstraints constraints = new ColumnConstraints();
            constraints.setPercentWidth(100.0 / count);
            constraints.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(constraints);
        }
    }

    private List<SubjectData> subjectsForBranch() {
        String branch = branchSelector == null ? BRANCHES[0] : branchSelector.getValue();
        if (branch == null || branch.equals(BRANCHES[0])) {
            return List.of(
                new SubjectData("CS", "Data Structures & Algorithms", "Core subject  ·  4 credits", 76, "IN PROGRESS", "blue",
                    List.of(new Milestone("Arrays, lists & complexity", "FOUNDATIONS", true),
                        new Milestone("Trees and graph traversal", "ALGORITHMS", true),
                        new Milestone("Dynamic programming practice", "PROBLEM SOLVING", false))),
                new SubjectData("DB", "Database Systems", "Core subject  ·  3 credits", 54, "IN PROGRESS", "mint",
                    List.of(new Milestone("Relational model and SQL", "SQL", true),
                        new Milestone("Normalization and indexing", "DATABASES", false),
                        new Milestone("Transactions and concurrency", "SYSTEMS", false))),
                new SubjectData("CN", "Computer Networks", "Core subject  ·  3 credits", 42, "UP NEXT", "violet",
                    List.of(new Milestone("Network layers and protocols", "NETWORKING", true),
                        new Milestone("Routing and addressing", "NETWORKING", false),
                        new Milestone("Transport and application layer", "PROTOCOLS", false))),
                new SubjectData("OS", "Operating Systems", "Core subject  ·  4 credits", 31, "UP NEXT", "amber",
                    List.of(new Milestone("Processes and threads", "SYSTEMS", true),
                        new Milestone("Memory management", "SYSTEMS", false),
                        new Milestone("File systems and scheduling", "SYSTEMS", false)))
            );
        }
        if (branch.equals(BRANCHES[1])) {
            return List.of(
                new SubjectData("DSP", "Digital Signal Processing", "Core subject  ·  4 credits", 71, "IN PROGRESS", "blue",
                    List.of(new Milestone("Discrete-time signals", "SIGNALS", true), new Milestone("Digital filters", "DSP", true), new Milestone("Spectral analysis", "DSP", false))),
                new SubjectData("EM", "Embedded Systems", "Core subject  ·  3 credits", 58, "IN PROGRESS", "mint",
                    List.of(new Milestone("Microcontroller architecture", "EMBEDDED", true), new Milestone("Peripheral interfaces", "HARDWARE", false), new Milestone("Real-time systems", "EMBEDDED", false))),
                new SubjectData("CM", "Communication Systems", "Core subject  ·  3 credits", 43, "UP NEXT", "violet",
                    List.of(new Milestone("Analog modulation", "COMMUNICATIONS", true), new Milestone("Digital modulation", "SIGNALS", false), new Milestone("Error control coding", "COMMUNICATIONS", false))),
                new SubjectData("VLSI", "VLSI Design", "Core subject  ·  4 credits", 32, "UP NEXT", "amber",
                    List.of(new Milestone("CMOS fundamentals", "VLSI", true), new Milestone("Combinational design", "DIGITAL", false), new Milestone("Physical design flow", "VLSI", false)))
            );
        }
        if (branch.equals(BRANCHES[2])) {
            return List.of(
                new SubjectData("TD", "Thermodynamics", "Core subject  ·  4 credits", 72, "IN PROGRESS", "blue",
                    List.of(new Milestone("First-law applications", "ENERGY", true), new Milestone("Second-law analysis", "THERMAL", true), new Milestone("Power cycles", "THERMAL", false))),
                new SubjectData("FM", "Fluid Mechanics", "Core subject  ·  3 credits", 56, "IN PROGRESS", "mint",
                    List.of(new Milestone("Fluid statics", "FLUIDS", true), new Milestone("Control-volume analysis", "FLUIDS", false), new Milestone("Pipe flow and losses", "FLUIDS", false))),
                new SubjectData("MD", "Machine Design", "Core subject  ·  3 credits", 44, "UP NEXT", "violet",
                    List.of(new Milestone("Failure theories", "DESIGN", true), new Milestone("Shaft and gear design", "DESIGN", false), new Milestone("Design project", "CAD", false))),
                new SubjectData("MFG", "Manufacturing Processes", "Core subject  ·  4 credits", 33, "UP NEXT", "amber",
                    List.of(new Milestone("Casting and forming", "MANUFACTURING", true), new Milestone("Machining processes", "MANUFACTURING", false), new Milestone("Quality systems", "QUALITY", false)))
            );
        }
        return List.of(
            new SubjectData("SA", "Structural Analysis", "Core subject  ·  4 credits", 73, "IN PROGRESS", "blue",
                List.of(new Milestone("Indeterminate structures", "STRUCTURES", true), new Milestone("Influence lines", "ANALYSIS", true), new Milestone("Matrix methods", "STRUCTURES", false))),
            new SubjectData("GT", "Geotechnical Engineering", "Core subject  ·  3 credits", 55, "IN PROGRESS", "mint",
                List.of(new Milestone("Soil classification", "GEOTECH", true), new Milestone("Shear strength", "SOILS", false), new Milestone("Foundation design", "GEOTECH", false))),
            new SubjectData("TE", "Transportation Engineering", "Core subject  ·  3 credits", 43, "UP NEXT", "violet",
                List.of(new Milestone("Highway geometric design", "TRANSPORT", true), new Milestone("Pavement materials", "MATERIALS", false), new Milestone("Traffic engineering", "TRANSPORT", false))),
            new SubjectData("ENV", "Environmental Engineering", "Core subject  ·  4 credits", 34, "UP NEXT", "amber",
                List.of(new Milestone("Water quality", "ENVIRONMENT", true), new Milestone("Treatment processes", "WATER", false), new Milestone("Waste management", "ENVIRONMENT", false)))
        );
    }

    private List<SkillData> skillsForBranch() {
        String branch = branchSelector == null ? BRANCHES[0] : branchSelector.getValue();
        if (branch == null || branch.equals(BRANCHES[0])) {
            return List.of(
                new SkillData("Problem solving", "Break down complex challenges into clear steps.", "Core", 82, "blue", "◇"),
                new SkillData("Java programming", "Build object-oriented applications with confidence.", "In progress", 74, "mint", "{ }"),
                new SkillData("SQL & data modeling", "Design relational data and query it effectively.", "In progress", 61, "violet", "▤"),
                new SkillData("Algorithms", "Choose efficient approaches and analyze complexity.", "Developing", 48, "amber", "↗"),
                new SkillData("Version control", "Collaborate on projects with Git workflows.", "Core", 88, "blue", "⑂"),
                new SkillData("Technical communication", "Explain engineering decisions with clarity.", "Growing", 57, "mint", "✦")
            );
        }
        String[] names = branch.equals(BRANCHES[1])
            ? new String[] {"Signal analysis", "Embedded C", "Circuit design", "PCB prototyping", "Digital systems", "Technical communication"}
            : branch.equals(BRANCHES[2])
                ? new String[] {"CAD modeling", "Thermal analysis", "Manufacturing", "Materials selection", "Design thinking", "Technical communication"}
                : new String[] {"Structural analysis", "CAD drafting", "Surveying", "Geotechnical methods", "Sustainable design", "Technical communication"};
        String[] icons = {"◇", "{ }", "▤", "↗", "⑂", "✦"};
        String[] colors = {"blue", "mint", "violet", "amber", "blue", "mint"};
        List<SkillData> skills = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            skills.add(new SkillData(names[i], "Develop practical capability through guided coursework and project work.",
                i < 2 ? "Core" : "In progress", 82 - i * 7, colors[i], icons[i]));
        }
        return skills;
    }

    private List<ResourceData> resources() {
        return List.of(
            new ResourceData("Algorithms, Part I", "Structured video course covering core algorithms and data structures.",
                "Data Structures", "Problem solving", "Course", "8h 30m", "▶", "blue",
                "https://www.coursera.org/learn/algorithms-part1"),
            new ResourceData("Java Documentation", "Official guides and API documentation for the Java platform.",
                "Programming", "Java programming", "Documentation", "Self-paced", "▤", "mint",
                "https://dev.java/learn/"),
            new ResourceData("SQLBolt: Learn SQL", "Interactive lessons and exercises for practical SQL fundamentals.",
                "Database Systems", "SQL & data modeling", "Practice", "2h 15m", "⌘", "violet",
                "https://sqlbolt.com/"),
            new ResourceData("Computer Networks", "A visual introduction to how the internet and network protocols work.",
                "Computer Networks", "Networking", "Video", "24 min", "▶", "amber",
                "https://www.khanacademy.org/computing/computer-science/internet-intro"),
            new ResourceData("Operating Systems: Three Easy Pieces", "A free online book about virtualization, concurrency, and persistence.",
                "Operating Systems", "Systems thinking", "Documentation", "Self-paced", "▤", "blue",
                "https://pages.cs.wisc.edu/~remzi/OSTEP/"),
            new ResourceData("Data Structures Practice", "Practice coding interview patterns with guided explanations.",
                "Data Structures", "Algorithms", "Practice", "1h 45m", "⌘", "mint",
                "https://leetcode.com/explore/learn/")
        );
    }

    private record SubjectData(String code, String name, String subtitle, int progress,
                               String status, String colorClass, List<Milestone> milestones) {}

    private record Milestone(String name, String skill, boolean complete) {}

    private record SkillData(String name, String description, String level, int progress,
                             String colorClass, String icon) {}

    private record ResourceData(String title, String description, String subject, String skill,
                                String type, String duration, String icon, String colorClass, String url) {}

    private static final class StudyTask {
        private final String title;
        private final String subject;
        private final String time;
        private final String duration;
        private boolean complete;

        private StudyTask(String title, String subject, String time, String duration, boolean complete) {
            this.title = title;
            this.subject = subject;
            this.time = time;
            this.duration = duration;
            this.complete = complete;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
