package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.Career;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.AiApiService;
import com.smartengineering.desktop.service.CareerApiService;
import com.smartengineering.desktop.service.CareerApiService.RequiredSkill;
import com.smartengineering.desktop.service.RoadmapApiService;
import com.smartengineering.desktop.screens.CareerExplorationSupport.Category;
import com.smartengineering.desktop.screens.CareerExplorationSupport.QuizAnswer;
import com.smartengineering.desktop.screens.CareerExplorationSupport.QuizQuestion;
import com.smartengineering.desktop.screens.CareerExplorationSupport.Recommendation;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;

public class CareerExplorationView {

    private static final int FEATURED_CAREER_COUNT = 4;
    private static final int CAREER_PAGE_SIZE = 12;
    private final CareerApiService apiService;
    private final RoadmapApiService roadmapApiService;
    private final AiApiService aiApi;
    private final AuthSession session;
    private final BorderPane root;
    private final VBox browseView;
    private final ScrollPane browseScrollPane;
    private final FlowPane careerCards;
    private final Label statusLabel;
    private final Button refreshButton;
    private final Button viewAllButton;
    private final Button quizButton;
    private final TextField searchField;
    private final Button clearSearchButton;
    private final FlowPane categoryFilters;
    private final Map<Category, Button> categoryButtons =
            new EnumMap<>(Category.class);
    private final Label resultCountLabel = new Label();
    private final Label noResultsLabel = new Label();
    private final HBox paginationControls = new HBox(10);
    private final Button previousPageButton = new Button("← Previous");
    private final Button nextPageButton = new Button("Next →");
    private final Label pageLabel = new Label();
    private final Label detailsStatus = new Label();
    private final VBox requiredSkillList = new VBox(8);
    private final List<QuizQuestion> quizQuestions =
            CareerExplorationSupport.quizQuestions();
    private final Map<Integer, QuizAnswer> quizAnswers =
            new LinkedHashMap<>();
    private Label quizProgressLabel;
    private ProgressBar quizProgressBar;
    private Label quizQuestionLabel;
    private Label quizErrorLabel;
    private VBox quizAnswerChoices;
    private VBox quizContent;
    private Button quizBackButton;
    private Button quizNextButton;
    private Button quizSubmitButton;
    private Button generateRoadmapButton;
    private Button refreshSkillsButton;
    private boolean roadmapGenerationInProgress;
    private boolean showingAllCareers;
    private boolean careerLoadError;
    private boolean loadingCareers;
    private Category selectedCategory = Category.ALL_CAREERS;
    private int currentCareerPage;
    private int currentQuizQuestion;
    private long detailsVersion;

    private List<Career> careers = List.of();

    public CareerExplorationView(AuthSession session) {
        this.session = session;
        apiService = new CareerApiService();
        roadmapApiService = new RoadmapApiService(session);
        aiApi = new AiApiService(session);
        root = new BorderPane();
        root.getStyleClass().add("screen-root");

        browseView = new VBox(20);
        browseView.setPadding(new Insets(24, 28, 32, 28));
        browseView.getStyleClass().addAll("page-content", "career-page-content");

        careerCards = new FlowPane();
        careerCards.setHgap(16);
        careerCards.setVgap(16);
        careerCards.setMaxWidth(Double.MAX_VALUE);
        careerCards.getStyleClass().add("career-card-grid");
        searchField = new TextField();
        searchField.setPromptText(
                "Search careers (e.g., Software Engineer, Data Scientist)..."
        );
        searchField.getStyleClass().add("career-search-field");
        searchField.textProperty().addListener(
                (observable, oldValue, newValue) -> {
                    currentCareerPage = 0;
                    if (!loadingCareers) {
                        renderCareerCards();
                    }
                }
        );
        clearSearchButton = new Button("✕");
        clearSearchButton.getStyleClass().add("career-search-clear");
        clearSearchButton.setOnAction(event -> searchField.clear());
        categoryFilters = new FlowPane();
        categoryFilters.setHgap(8);
        categoryFilters.setVgap(8);
        categoryFilters.getStyleClass().add("career-category-filters");
        statusLabel = new Label("Loading careers...");
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("body-muted");

        refreshButton = new Button("Refresh");
        refreshButton.getStyleClass().add("secondary-button");
        refreshButton.setOnAction(event -> loadCareers());
        viewAllButton = new Button("View All →");
        viewAllButton.getStyleClass().add("career-view-all");
        viewAllButton.setVisible(false);
        viewAllButton.setManaged(false);
        viewAllButton.setOnAction(event -> {
            showingAllCareers = !showingAllCareers;
            currentCareerPage = 0;
            renderCareerCards();
        });
        quizButton = new Button("Take Career Quiz →");
        quizButton.getStyleClass().add("career-quiz-button");
        quizButton.setDisable(true);
        quizButton.setOnAction(event -> openCareerQuiz());
        previousPageButton.getStyleClass().add("career-pagination-button");
        nextPageButton.getStyleClass().add("career-pagination-button");
        previousPageButton.setOnAction(event -> {
            currentCareerPage--;
            renderCareerCards();
        });
        nextPageButton.setOnAction(event -> {
            currentCareerPage++;
            renderCareerCards();
        });
        paginationControls.setAlignment(javafx.geometry.Pos.CENTER);
        paginationControls.getStyleClass().add("career-pagination");
        paginationControls.getChildren().addAll(
                previousPageButton,
                pageLabel,
                nextPageButton
        );
        noResultsLabel.getStyleClass().add("career-empty-state");
        noResultsLabel.setWrapText(true);
        noResultsLabel.setVisible(false);
        noResultsLabel.setManaged(false);

        buildBrowseView();
        browseScrollPane = new ScrollPane(browseView);
        browseScrollPane.setFitToWidth(true);
        browseScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        browseScrollPane.getStyleClass().add("career-page-scroll");
        root.setCenter(browseScrollPane);
        loadCareers();
    }

    public Parent getView() {
        return root;
    }

    private void buildBrowseView() {
        Label icon = new Label("⌖");
        icon.getStyleClass().add("career-heading-icon");
        Label heading = new Label("Career Exploration");
        heading.getStyleClass().add("career-page-title");
        Label description = new Label("Discover your ideal career path in Engineering");
        description.setWrapText(true);
        description.getStyleClass().add("career-page-subtitle");

        HBox titleBlock = new HBox(12, icon, new VBox(4, heading, description));
        titleBlock.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(titleBlock, Priority.ALWAYS);
        HBox assistantCard = createAssistantGreetingCard();
        HBox pageHeader = new HBox(18, titleBlock, assistantCard);
        pageHeader.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        pageHeader.getStyleClass().add("career-page-header");

        HBox statusRow = new HBox(12, statusLabel, refreshButton);
        statusRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);

        Label sectionTitle = new Label("Popular Career Paths");
        sectionTitle.getStyleClass().add("career-section-title");
        HBox sectionHeader = new HBox(12, sectionTitle, viewAllButton);
        sectionHeader.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(sectionTitle, Priority.ALWAYS);

        Label searchIcon = new Label("⌕");
        searchIcon.getStyleClass().add("career-search-icon");
        HBox searchControls = new HBox(8, searchIcon, searchField,
                clearSearchButton);
        searchControls.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        searchControls.getStyleClass().add("career-search-controls");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        buildCategoryFilters();
        HBox resultsRow = new HBox(resultCountLabel);
        resultsRow.getStyleClass().add("career-result-row");

        VBox mainContainer = new VBox(16,
                createHeroBanner(),
                searchControls,
                categoryFilters,
                sectionHeader,
                statusRow,
                resultsRow,
                careerCards,
                noResultsLabel,
                paginationControls
        );
        mainContainer.getStyleClass().add("career-main-container");
        browseView.getChildren().addAll(pageHeader, mainContainer);
    }

    private HBox createAssistantGreetingCard() {
        Label bot = new Label("AI");
        bot.getStyleClass().add("career-assistant-bot");
        Label greeting = new Label(
                "Hello " + displayOr(session.name(), "Student") + "! "
        );
        greeting.getStyleClass().add("career-assistant-greeting");
        Label prompt = new Label("Need career guidance?");
        prompt.getStyleClass().add("career-assistant-prompt");
        Button ask = new Button("Ask AI →");
        ask.getStyleClass().add("career-assistant-button");
        ask.setOnAction(event ->
                AiFeatureDialogs.showAssistantDialog(
                        root,
                        aiApi,
                        null,
                        session.name()
                ));
        VBox text = new VBox(2, greeting, prompt, ask);
        HBox card = new HBox(10, bot, text);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("career-assistant-card");
        card.setOnMouseClicked(event -> {
            if (event.getTarget() != ask) {
                AiFeatureDialogs.showAssistantDialog(
                        root,
                        aiApi,
                        null,
                        session.name()
                );
            }
        });
        return card;
    }

    private void buildCategoryFilters() {
        for (Category category : Category.values()) {
            Button chip = new Button(category.label());
            chip.getStyleClass().add("career-filter-chip");
            chip.setOnAction(event -> {
                selectedCategory = category;
                currentCareerPage = 0;
                updateCategorySelection();
                renderCareerCards();
            });
            categoryButtons.put(category, chip);
            categoryFilters.getChildren().add(chip);
        }
        updateCategorySelection();
    }

    private void updateCategorySelection() {
        categoryButtons.forEach((category, button) -> {
            button.getStyleClass().remove("career-filter-chip-selected");
            if (category == selectedCategory) {
                button.getStyleClass().add("career-filter-chip-selected");
            }
        });
    }

    private HBox createHeroBanner() {
        Label title = new Label("Explore Your\nEngineering Career");
        title.setWrapText(true);
        title.getStyleClass().add("career-hero-title");
        Label subtitle = new Label(
                "Find the right career, know the required skills and plan your journey."
        );
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("career-hero-subtitle");
        VBox copy = new VBox(10, title, subtitle, quizButton);
        copy.setMaxWidth(470);

        StackPane illustration = createCareerIllustration();
        HBox hero = new HBox(copy, illustration);
        hero.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(copy, Priority.ALWAYS);
        HBox.setHgrow(illustration, Priority.ALWAYS);
        hero.getStyleClass().add("career-hero-banner");
        return hero;
    }

    private StackPane createCareerIllustration() {
        HBox skyline = new HBox(8);
        skyline.setAlignment(javafx.geometry.Pos.BOTTOM_CENTER);
        skyline.getStyleClass().add("career-hero-skyline");
        skyline.getChildren().addAll(
                building(38, 72),
                building(48, 108),
                building(35, 83),
                building(52, 126),
                building(36, 92)
        );
        StackPane.setAlignment(skyline, javafx.geometry.Pos.BOTTOM_CENTER);

        Circle head = new Circle(17);
        head.getStyleClass().add("career-hero-head");
        Rectangle torso = new Rectangle(42, 72);
        torso.getStyleClass().add("career-hero-body");
        VBox person = new VBox(-2, head, torso);
        person.setAlignment(javafx.geometry.Pos.CENTER);
        person.getStyleClass().add("career-hero-person");
        StackPane.setAlignment(person, javafx.geometry.Pos.BOTTOM_CENTER);
        StackPane.setMargin(person, new Insets(0, 0, 2, 0));

        Rectangle signPost = new Rectangle(5, 107);
        signPost.getStyleClass().add("career-hero-signpost");
        Polygon signTop = new Polygon(
                0, 0, 77, 0, 90, 14, 77, 28, 0, 28
        );
        signTop.getStyleClass().add("career-hero-sign");
        Polygon signBottom = new Polygon(
                0, 0, 61, 0, 74, 14, 61, 28, 0, 28
        );
        signBottom.getStyleClass().add("career-hero-sign");
        VBox signs = new VBox(8, signTop, signBottom);
        StackPane signAssembly = new StackPane(signPost, signs);
        StackPane.setAlignment(signAssembly, javafx.geometry.Pos.TOP_RIGHT);
        StackPane.setMargin(signAssembly, new Insets(14, 10, 0, 0));

        StackPane illustration = new StackPane(skyline, person, signAssembly);
        illustration.setMinWidth(250);
        illustration.setPrefWidth(350);
        illustration.setMinHeight(190);
        illustration.getStyleClass().add("career-hero-illustration");
        return illustration;
    }

    private Rectangle building(double width, double height) {
        Rectangle building = new Rectangle(width, height);
        building.getStyleClass().add("career-hero-building");
        return building;
    }

    private void loadCareers() {
        loadingCareers = true;
        careerLoadError = false;
        quizButton.setDisable(true);
        statusLabel.setText("Loading careers...");
        statusLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #64748B;"
        );
        careerCards.getChildren().clear();
        careers = List.of();
        noResultsLabel.setVisible(false);
        noResultsLabel.setManaged(false);
        paginationControls.setVisible(false);
        paginationControls.setManaged(false);
        resultCountLabel.setText("");
        showingAllCareers = false;
        currentCareerPage = 0;
        viewAllButton.setVisible(false);
        viewAllButton.setManaged(false);
        refreshButton.setDisable(true);

        apiService.getCareers().whenComplete((loadedCareers, error) ->
                Platform.runLater(() -> {
                    loadingCareers = false;
                    refreshButton.setDisable(false);
                    quizButton.setDisable(false);

                    if (error != null) {
                        careerLoadError = true;
                        statusLabel.setText(
                                "Could not load careers. Check the backend " +
                                        "connection and try again."
                        );
                        statusLabel.setStyle(
                                "-fx-font-size: 13px;" +
                                "-fx-text-fill: #DC2626;"
                        );
                        renderCareerCards();
                        return;
                    }

                    careers = loadedCareers == null ? List.of() : loadedCareers;
                    if (careers.isEmpty()) {
                        statusLabel.setText(
                                "No careers are currently available."
                        );
                        renderCareerCards();
                        return;
                    }

                    statusLabel.setText(
                            "Available careers: " + careers.size()
                    );
                    renderCareerCards();
                })
        );
    }

    private void renderCareerCards() {
        if (loadingCareers) {
            return;
        }
        List<Career> filtered = CareerExplorationSupport.filterCareers(
                careers,
                selectedCategory,
                searchField.getText()
        );
        int filteredCount = filtered.size();
        if (filteredCount == 0) {
            careerCards.getChildren().clear();
            careerCards.setVisible(false);
            careerCards.setManaged(false);
            resultCountLabel.setText("Showing 0 careers");
            noResultsLabel.setText(careerLoadError
                    ? "The career catalogue could not be loaded. Use Refresh to try again."
                    : careers.isEmpty()
                            ? "No careers are currently available."
                            : "No careers match your search and category. Try a different keyword or choose All Careers.");
            noResultsLabel.setVisible(true);
            noResultsLabel.setManaged(true);
            viewAllButton.setVisible(false);
            viewAllButton.setManaged(false);
            paginationControls.setVisible(false);
            paginationControls.setManaged(false);
            return;
        }

        careerCards.setVisible(true);
        careerCards.setManaged(true);
        noResultsLabel.setVisible(false);
        noResultsLabel.setManaged(false);
        int pageSize = showingAllCareers
                ? CAREER_PAGE_SIZE
                : FEATURED_CAREER_COUNT;
        int pageCount = (filteredCount + pageSize - 1) / pageSize;
        currentCareerPage = Math.max(0, Math.min(currentCareerPage, pageCount - 1));
        int start = currentCareerPage * pageSize;
        int end = Math.min(start + pageSize, filteredCount);
        careerCards.getChildren().setAll(filtered.subList(start, end).stream()
                .map(this::createCareerCard)
                .toList());
        resultCountLabel.setText(
                "Showing " + (start + 1) + "–" + end + " of "
                        + filteredCount + " careers"
        );

        boolean hasMoreThanFeatured = filteredCount > FEATURED_CAREER_COUNT;
        viewAllButton.setVisible(hasMoreThanFeatured);
        viewAllButton.setManaged(hasMoreThanFeatured);
        viewAllButton.setText(showingAllCareers
                ? "Show Featured ↑"
                : "View All →");

        boolean showPagination = showingAllCareers
                && filteredCount > CAREER_PAGE_SIZE;
        paginationControls.setVisible(showPagination);
        paginationControls.setManaged(showPagination);
        previousPageButton.setDisable(currentCareerPage == 0);
        nextPageButton.setDisable(currentCareerPage >= pageCount - 1);
        pageLabel.setText("Page " + (currentCareerPage + 1) + " of " + pageCount);
    }

    private VBox createCareerCard(Career career) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(16));
        card.setMinWidth(185);
        card.setPrefWidth(220);
        card.setMaxWidth(245);
        card.setMinHeight(185);
        card.getStyleClass().addAll("surface-card", "career-card");

        Label icon = new Label(careerIcon(career));
        icon.getStyleClass().add("career-card-icon");

        Label careerName = new Label(career.careerName());
        careerName.setWrapText(true);
        careerName.getStyleClass().add("career-card-title");

        Label careerDescription = new Label(descriptionOrFallback(career));
        careerDescription.setWrapText(true);
        careerDescription.getStyleClass().add("body-muted");
        Label category = new Label(
                CareerExplorationSupport.categoryOf(career).label()
        );
        category.getStyleClass().add("career-card-category");

        Button detailsButton = new Button("View Details →");
        detailsButton.getStyleClass().add("career-details-button");
        detailsButton.setOnAction(event -> showCareerDetails(career));

        card.getChildren().addAll(
                icon,
                careerName,
                category,
                careerDescription,
                detailsButton
        );
        return card;
    }

    private String careerIcon(Career career) {
        String name = career.careerName() == null
                ? ""
                : career.careerName().toLowerCase(java.util.Locale.ROOT);
        if (name.contains("data")) {
            return "▥";
        }
        if (name.contains("ai") || name.contains("machine learning")) {
            return "▦";
        }
        if (name.contains("software") || name.contains("developer")
                || name.contains("full stack")) {
            return "</>";
        }
        return "⚙";
    }

    private void openCareerQuiz() {
        quizAnswers.clear();
        currentQuizQuestion = 0;
        if (careers.isEmpty()) {
            root.setCenter(createQuizUnavailableView());
            return;
        }
        root.setCenter(createQuizQuestionView());
        renderQuizQuestion();
    }

    private ScrollPane createQuizUnavailableView() {
        Label title = new Label("Career Interest Quiz");
        title.getStyleClass().add("career-page-title");
        Label message = new Label(careerLoadError
                ? "The career catalogue could not be loaded, so recommendations are unavailable."
                : "There are no careers available to recommend right now.");
        message.setWrapText(true);
        message.getStyleClass().add("body-muted");
        Button back = new Button("← Back to Career Exploration");
        back.getStyleClass().add("secondary-button");
        back.setOnAction(event -> root.setCenter(browseScrollPane));
        Button retry = new Button("Refresh Careers");
        retry.getStyleClass().add("primary-button");
        retry.setOnAction(event -> {
            root.setCenter(browseScrollPane);
            loadCareers();
        });
        VBox content = new VBox(16, title, message, retry, back);
        content.getStyleClass().add("career-quiz-page");
        return createQuizScrollPane(content);
    }

    private ScrollPane createQuizQuestionView() {
        Label title = new Label("Career Interest Quiz");
        title.getStyleClass().add("career-page-title");
        Label subtitle = new Label(
                "Answer a few questions to find career paths that align with your interests."
        );
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("career-page-subtitle");

        Button backToCareers = new Button("← Back to careers");
        backToCareers.getStyleClass().add("career-quiz-back");
        backToCareers.setOnAction(event -> root.setCenter(browseScrollPane));

        HBox heading = new HBox(12, new VBox(4, title, subtitle), backToCareers);
        heading.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(heading.getChildren().get(0), Priority.ALWAYS);

        quizProgressLabel = new Label();
        quizProgressLabel.getStyleClass().add("career-quiz-progress-label");
        quizProgressBar = new ProgressBar(0);
        quizProgressBar.setMaxWidth(Double.MAX_VALUE);
        quizProgressBar.getStyleClass().add("career-quiz-progress");
        quizQuestionLabel = new Label();
        quizQuestionLabel.setWrapText(true);
        quizQuestionLabel.getStyleClass().add("career-quiz-question");
        quizAnswerChoices = new VBox(8);
        quizErrorLabel = new Label();
        quizErrorLabel.getStyleClass().add("career-quiz-error");

        VBox questionCard = new VBox(14,
                quizProgressLabel,
                quizProgressBar,
                quizQuestionLabel,
                quizAnswerChoices,
                quizErrorLabel
        );
        questionCard.getStyleClass().addAll(
                "surface-card",
                "career-quiz-question-card"
        );

        quizBackButton = new Button("← Back");
        quizBackButton.getStyleClass().add("secondary-button");
        quizBackButton.setOnAction(event -> {
            if (currentQuizQuestion > 0) {
                currentQuizQuestion--;
                renderQuizQuestion();
            }
        });
        quizNextButton = new Button("Next →");
        quizNextButton.getStyleClass().add("primary-button");
        quizNextButton.setOnAction(event -> moveToNextQuizQuestion());
        quizSubmitButton = new Button("Submit Quiz");
        quizSubmitButton.getStyleClass().add("primary-button");
        quizSubmitButton.setOnAction(event -> submitCareerQuiz());
        HBox actions = new HBox(10,
                quizBackButton,
                quizNextButton,
                quizSubmitButton
        );
        actions.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);

        quizContent = new VBox(18, heading, questionCard, actions);
        quizContent.setPadding(new Insets(24, 28, 32, 28));
        quizContent.getStyleClass().add("career-quiz-page");
        return createQuizScrollPane(quizContent);
    }

    private ScrollPane createQuizScrollPane(VBox content) {
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("career-page-scroll");
        return scrollPane;
    }

    private void renderQuizQuestion() {
        QuizQuestion question = quizQuestions.get(currentQuizQuestion);
        quizProgressLabel.setText(
                "Question " + (currentQuizQuestion + 1) + " of "
                        + quizQuestions.size()
        );
        quizProgressBar.setProgress(
                (double) (currentQuizQuestion + 1) / quizQuestions.size()
        );
        quizQuestionLabel.setText(question.prompt());
        quizErrorLabel.setText("");
        quizAnswerChoices.getChildren().clear();

        ToggleGroup answerGroup = new ToggleGroup();
        QuizAnswer selectedAnswer = quizAnswers.get(currentQuizQuestion);
        for (QuizAnswer answer : question.answers()) {
            RadioButton option = new RadioButton(answer.label());
            option.setWrapText(true);
            option.setToggleGroup(answerGroup);
            option.setUserData(answer);
            option.getStyleClass().add("career-quiz-answer");
            if (answer.equals(selectedAnswer)) {
                option.setSelected(true);
            }
            option.setOnAction(event -> {
                quizAnswers.put(currentQuizQuestion, answer);
                quizErrorLabel.setText("");
            });
            quizAnswerChoices.getChildren().add(option);
        }

        boolean lastQuestion = currentQuizQuestion == quizQuestions.size() - 1;
        quizBackButton.setDisable(currentQuizQuestion == 0);
        quizNextButton.setVisible(!lastQuestion);
        quizNextButton.setManaged(!lastQuestion);
        quizSubmitButton.setVisible(lastQuestion);
        quizSubmitButton.setManaged(lastQuestion);
    }

    private void moveToNextQuizQuestion() {
        if (quizAnswers.get(currentQuizQuestion) == null) {
            quizErrorLabel.setText("Choose an answer before continuing.");
            return;
        }
        if (currentQuizQuestion < quizQuestions.size() - 1) {
            currentQuizQuestion++;
            renderQuizQuestion();
        }
    }

    private void submitCareerQuiz() {
        if (!CareerExplorationSupport.hasAllAnswers(
                quizQuestions.size(),
                quizAnswers
        )) {
            quizErrorLabel.setText(
                    "Please answer every question before submitting."
            );
            return;
        }
        renderQuizResults();
    }

    private void renderQuizResults() {
        List<Recommendation> recommendations =
                CareerExplorationSupport.recommend(careers, quizAnswers);
        Label title = new Label("Your Top Career Matches");
        title.getStyleClass().add("career-page-title");
        Label scoringNote = new Label(
                "Matches use your selected interests and keyword overlap in career titles and descriptions. "
                        + "Category matches score 3 points; each answer can add up to 2 keyword points."
        );
        scoringNote.setWrapText(true);
        scoringNote.getStyleClass().add("career-page-subtitle");
        VBox resultCards = new VBox(12);

        if (recommendations.isEmpty()) {
            Label empty = new Label(
                    "Your answers did not strongly match any careers in the current catalogue. "
                            + "Browse the available paths or retake the quiz with different answers."
            );
            empty.setWrapText(true);
            empty.getStyleClass().add("career-empty-state");
            resultCards.getChildren().add(empty);
        } else {
            for (Recommendation recommendation : recommendations) {
                resultCards.getChildren().add(
                        createRecommendationCard(recommendation)
                );
            }
        }

        Button retake = new Button("Retake Quiz");
        retake.getStyleClass().add("primary-button");
        retake.setOnAction(event -> openCareerQuiz());
        Button back = new Button("Back to careers");
        back.getStyleClass().add("secondary-button");
        back.setOnAction(event -> root.setCenter(browseScrollPane));
        HBox actions = new HBox(10, retake, back);
        quizContent.getChildren().setAll(title, scoringNote, resultCards, actions);
    }

    private VBox createRecommendationCard(Recommendation recommendation) {
        Career career = recommendation.career();
        VBox card = new VBox(9);
        card.setPadding(new Insets(16));
        card.getStyleClass().addAll("surface-card", "career-quiz-result-card");

        Label careerName = new Label(career.careerName());
        careerName.setWrapText(true);
        careerName.getStyleClass().add("career-card-title");
        int maxScore = quizQuestions.size() * 5;
        int matchPercent = Math.round(
                recommendation.score() * 100f / maxScore
        );
        Label match = new Label("Match score: " + matchPercent + "%");
        match.getStyleClass().add("career-card-category");
        Label why = new Label("Matches your answers: "
                + String.join(", ", recommendation.reasons()));
        why.setWrapText(true);
        why.getStyleClass().add("body-muted");
        Button details = new Button("View Details →");
        details.getStyleClass().add("career-details-button");
        details.setOnAction(event -> showCareerDetails(career));
        card.getChildren().addAll(careerName, match, why, details);
        return card;
    }

    private void showCareerDetails(Career career) {
        long currentDetailsVersion = ++detailsVersion;
        VBox details = new VBox(20);
        details.setPadding(new Insets(27, 30, 36, 30));
        details.getStyleClass().addAll("page-content", "career-details-page");

        Button backButton = new Button("Back to careers");
        backButton.setOnAction(event -> root.setCenter(browseScrollPane));

        Label heading = new Label(career.careerName());
        heading.setWrapText(true);
        heading.getStyleClass().add("page-title");

        VBox descriptionCard = new VBox(12);
        descriptionCard.setPadding(new Insets(22));
        descriptionCard.getStyleClass().addAll(
                "surface-card",
                "career-description-card"
        );

        Label descriptionHeading = new Label("Career description");
        descriptionHeading.getStyleClass().add("section-title");

        Label careerDescription = new Label(descriptionOrFallback(career));
        careerDescription.setWrapText(true);
        careerDescription.getStyleClass().add("body-muted");

        descriptionCard.getChildren().addAll(
                descriptionHeading,
                careerDescription
        );

        Label skillsHeading = new Label("Required skills");
        skillsHeading.getStyleClass().add("section-title");
        detailsStatus.setText("Loading required skills...");
        detailsStatus.getStyleClass().add("body-muted");
        requiredSkillList.getChildren().clear();
        refreshSkillsButton = new Button("Retry skills");
        refreshSkillsButton.getStyleClass().add("secondary-button");
        refreshSkillsButton.setVisible(false);
        refreshSkillsButton.setManaged(false);
        refreshSkillsButton.setOnAction(event -> loadRequiredSkills(career));
        generateRoadmapButton = new Button("Generate personalized roadmap");
        generateRoadmapButton.getStyleClass().add("primary-button");
        generateRoadmapButton.setOnAction(
                event -> generateRoadmap(career)
        );
        Button aiGuidanceButton = new Button("AI Career Guidance");
        aiGuidanceButton.getStyleClass().add("secondary-button");
        aiGuidanceButton.setOnAction(event ->
                AiFeatureDialogs.showCareerGuidanceDialog(
                        root, aiApi, career.careerId(), career.careerName()));
        Button aiSkillRecsButton = new Button("AI Skill Recommendations");
        aiSkillRecsButton.getStyleClass().add("secondary-button");
        aiSkillRecsButton.setOnAction(event ->
                AiFeatureDialogs.showSkillRecommendationsDialog(
                        root, aiApi, career.careerId(), career.careerName()));
        HBox actionButtons = new HBox(10,
                generateRoadmapButton, aiGuidanceButton, aiSkillRecsButton);
        details.getChildren().addAll(
                backButton,
                heading,
                descriptionCard,
                skillsHeading,
                detailsStatus,
                refreshSkillsButton,
                requiredSkillList,
                actionButtons
        );

        ScrollPane detailsScrollPane = new ScrollPane(details);
        detailsScrollPane.setFitToWidth(true);
        detailsScrollPane.getStyleClass().add("scroll-pane");
        root.setCenter(detailsScrollPane);
        loadRequiredSkills(career, currentDetailsVersion);
    }

    private void loadRequiredSkills(Career career) {
        loadRequiredSkills(career, detailsVersion);
    }

    private void loadRequiredSkills(Career career, long currentDetailsVersion) {
        detailsStatus.setText("Loading required skills...");
        detailsStatus.setStyle("-fx-text-fill: #64748B;");
        requiredSkillList.getChildren().setAll(
                new Label("Loading required skills...")
        );
        refreshSkillsButton.setDisable(true);
        refreshSkillsButton.setVisible(false);
        refreshSkillsButton.setManaged(false);
        apiService.getRequiredSkills(career.careerId())
                .whenComplete((skills, error) -> Platform.runLater(() -> {
                    if (currentDetailsVersion != detailsVersion) {
                        return;
                    }
                    refreshSkillsButton.setDisable(false);
                    if (error != null) {
                        detailsStatus.setText(
                                "Could not load required skills. " +
                                        errorMessage(error)
                        );
                        detailsStatus.setStyle("-fx-text-fill: #DC2626;");
                        requiredSkillList.getChildren().clear();
                        refreshSkillsButton.setVisible(true);
                        refreshSkillsButton.setManaged(true);
                        return;
                    }
                    renderSkills(skills);
                }));
    }

    private void renderSkills(List<RequiredSkill> skills) {
        requiredSkillList.getChildren().clear();
        if (skills.isEmpty()) {
            detailsStatus.setText(
                    "No required skills are currently mapped to this career."
            );
            detailsStatus.setStyle("-fx-text-fill: #64748B;");
            return;
        }
        detailsStatus.setText(skills.size() + " required skill(s).");
        detailsStatus.setStyle("-fx-text-fill: #64748B;");
        for (RequiredSkill skill : skills) {
            VBox card = new VBox(5);
            card.setPadding(new Insets(12));
            card.getStyleClass().addAll("surface-card", "career-skill-card");
            Label name = new Label(skill.skillName());
            name.getStyleClass().add("body-strong");
            Label category = new Label(
                    displayOr(skill.skillCategory(), "Uncategorized")
            );
            category.getStyleClass().add("body-muted");
            Label description = new Label(
                    displayOr(skill.description(), "No description available.")
            );
            description.setWrapText(true);
            description.getStyleClass().add("body-muted");
            card.getChildren().addAll(name, category, description);
            requiredSkillList.getChildren().add(card);
        }
    }

    private void generateRoadmap(Career career) {
        if (roadmapGenerationInProgress) {
            return;
        }
        long currentDetailsVersion = detailsVersion;
        roadmapGenerationInProgress = true;
        generateRoadmapButton.setDisable(true);
        detailsStatus.setText("Generating your personalized roadmap...");
        detailsStatus.setStyle("-fx-text-fill: #64748B;");
        roadmapApiService.generateRoadmap(career.careerId())
                .whenComplete((roadmaps, error) -> Platform.runLater(() -> {
                    roadmapGenerationInProgress = false;
                    if (currentDetailsVersion != detailsVersion) {
                        return;
                    }
                    generateRoadmapButton.setDisable(false);
                    if (error != null) {
                        detailsStatus.setText(
                                "Could not generate the roadmap. " +
                                        errorMessage(error)
                        );
                        detailsStatus.setStyle("-fx-text-fill: #DC2626;");
                        return;
                    }
                    detailsStatus.setText(
                            "Roadmap generated. Open Learning Roadmap to review " +
                                    roadmaps.size() + " roadmap(s)."
                    );
                    detailsStatus.setStyle("-fx-text-fill: #16A34A;");
                }));
    }

    private String errorMessage(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null
                ? "Check the backend connection and retry."
                : cause.getMessage();
    }

    private String displayOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String descriptionOrFallback(Career career) {
        if (career.description() == null || career.description().isBlank()) {
            return "No description is available.";
        }
        return career.description();
    }
}
