package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.screens.SettingsSupport.Category;
import com.smartengineering.desktop.screens.SettingsSupport.FontSize;
import com.smartengineering.desktop.screens.SettingsSupport.Theme;
import com.smartengineering.desktop.screens.SettingsSupport.UserPreferences;
import com.smartengineering.desktop.screens.SettingsLocalization.Key;
import com.smartengineering.desktop.service.SettingsStore;
import com.smartengineering.desktop.service.ThemeSupport;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.prefs.BackingStoreException;

public class SettingsView {

    private final AuthSession session;
    private final Runnable onOpenProfile;
    private final Runnable onSignOut;
    private final SettingsStore settingsStore;
    private final ScrollPane root;
    private final VBox content = new VBox(12);
    private final VBox detailPanel = new VBox(12);
    private final EnumMap<Category, Button> categoryButtons =
            new EnumMap<>(Category.class);
    private final EnumMap<Category, VBox> categoryPanels =
            new EnumMap<>(Category.class);
    private final Map<Labeled, Key> localizedControls = new IdentityHashMap<>();
    private final javafx.beans.property.StringProperty language =
            new javafx.beans.property.SimpleStringProperty();
    private final javafx.beans.property.ObjectProperty<Theme> theme =
            new javafx.beans.property.SimpleObjectProperty<>();
    private final javafx.beans.property.ObjectProperty<FontSize> fontSize =
            new javafx.beans.property.SimpleObjectProperty<>();
    private final javafx.beans.property.BooleanProperty boldText =
            new javafx.beans.property.SimpleBooleanProperty();
    private final javafx.beans.property.BooleanProperty notificationsEnabled =
            new javafx.beans.property.SimpleBooleanProperty();
    private final javafx.beans.property.BooleanProperty showLearningTips =
            new javafx.beans.property.SimpleBooleanProperty();
    private final javafx.beans.property.BooleanProperty studyTaskReminders =
            new javafx.beans.property.SimpleBooleanProperty();
    private final javafx.beans.property.BooleanProperty scheduleReminders =
            new javafx.beans.property.SimpleBooleanProperty();
    private final javafx.beans.property.BooleanProperty progressNotifications =
            new javafx.beans.property.SimpleBooleanProperty();

    private final ComboBox<String> languageSelector = new ComboBox<>();
    private final ComboBox<Theme> generalThemeSelector = new ComboBox<>();
    private final CheckBox generalNotificationsToggle = new CheckBox();
    private final CheckBox notificationEnabledToggle = new CheckBox();
    private final CheckBox learningTipsToggle = new CheckBox();
    private final CheckBox taskRemindersToggle = new CheckBox();
    private final CheckBox scheduleRemindersToggle = new CheckBox();
    private final CheckBox progressNotificationsToggle = new CheckBox();
    private final CheckBox boldTextToggle = new CheckBox();
    private final ToggleGroup themeToggleGroup = new ToggleGroup();
    private final EnumMap<Theme, RadioButton> themeButtons =
            new EnumMap<>(Theme.class);
    private final ComboBox<FontSize> fontSizeSelector = new ComboBox<>();
    private final Label feedbackLabel = new Label();
    private final Button saveButton = new Button();
    private Label panelTitle;
    private Label panelDescription;
    private HBox panelHeading;
    private Label panelIcon;

    private UserPreferences savedPreferences;
    private Category selectedCategory = Category.GENERAL;
    private boolean restoringPreferences;
    private Key storageWarning;

    public SettingsView(
            AuthSession session,
            Runnable onOpenProfile,
            Runnable onSignOut) {
        this.session = java.util.Objects.requireNonNull(session, "session");
        this.onOpenProfile = java.util.Objects.requireNonNull(
                onOpenProfile,
                "onOpenProfile"
        );
        this.onSignOut = java.util.Objects.requireNonNull(
                onSignOut,
                "onSignOut"
        );

        SettingsStore loadedStore = null;
        UserPreferences initialPreferences = SettingsSupport.defaults();
        Key initialStorageWarning = null;
        try {
            loadedStore = SettingsStore.forUser(session.userId());
            initialPreferences = loadedStore.load();
        } catch (IllegalStateException | SecurityException exception) {
            initialStorageWarning = Key.LOAD_WARNING;
        }
        settingsStore = loadedStore;
        storageWarning = initialStorageWarning;
        savedPreferences = initialPreferences;
        setPreferenceProperties(initialPreferences);

        configureControls();
        configureListeners();

        content.getStyleClass().addAll(
                "page-content",
                "settings-content"
        );
        content.setPadding(new Insets(16, 20, 20, 20));
        root = new ScrollPane(content);
        root.setFitToWidth(true);
        root.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        root.getStyleClass().addAll(
                "screen-root",
                "settings-scroll"
        );
        buildView();
        root.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null) {
                applyTheme(newScene);
            }
        });
        updateFeedback();
    }

    public Parent getView() {
        return root;
    }

    public boolean hasUnsavedChanges() {
        return SettingsSupport.hasUnsavedChanges(
                currentPreferences(),
                savedPreferences
        );
    }

    public boolean confirmNavigation() {
        if (!hasUnsavedChanges()) {
            return true;
        }

        ButtonType save = new ButtonType(
                text(Key.SAVE_CHANGES),
                ButtonBar.ButtonData.YES
        );
        ButtonType discard = new ButtonType(
                text(Key.DISCARD),
                ButtonBar.ButtonData.NO
        );
        ButtonType cancel = new ButtonType(
                text(Key.STAY_SETTINGS),
                ButtonBar.ButtonData.CANCEL_CLOSE
        );
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle(text(Key.CONFIRM_TITLE));
        confirmation.setHeaderText(text(Key.CONFIRM_HEADER));
        confirmation.setContentText(text(Key.CONFIRM_CONTENT));
        confirmation.getButtonTypes().setAll(save, discard, cancel);
        Scene scene = root.getScene();
        if (scene != null) {
            confirmation.initOwner(scene.getWindow());
        }

        Optional<ButtonType> result = confirmation.showAndWait();
        if (result.isPresent() && result.get() == save) {
            return saveChanges();
        }
        if (result.isPresent() && result.get() == discard) {
            applyPreferences(savedPreferences);
            applyTheme(root.getScene());
            updateFeedback();
            return true;
        }
        return false;
    }

    private void configureControls() {
        languageSelector.getItems().setAll(
                SettingsSupport.SUPPORTED_LANGUAGES
        );
        languageSelector.setConverter(new StringConverter<>() {
            @Override
            public String toString(String value) {
                return value == null ? "" : text(languageKey(value));
            }

            @Override
            public String fromString(String value) {
                return SettingsSupport.SUPPORTED_LANGUAGES.stream()
                        .filter(candidate ->
                                candidate.equals(value)
                                        || text(languageKey(candidate))
                                                .equals(value))
                        .findFirst()
                        .orElse(null);
            }
        });
        languageSelector.setValue(language.get());
        languageSelector.getStyleClass().add("settings-selector");

        generalThemeSelector.getItems().setAll(Theme.values());
        generalThemeSelector.setConverter(new StringConverter<>() {
            @Override
            public String toString(Theme value) {
                return value == null ? "" : text(themeKey(value));
            }

            @Override
            public Theme fromString(String value) {
                return List.of(Theme.values()).stream()
                        .filter(candidate -> text(themeKey(candidate))
                                .equals(value))
                        .findFirst()
                        .orElse(null);
            }
        });
        generalThemeSelector.setValue(theme.get());
        generalThemeSelector.getStyleClass().add("settings-selector");

        fontSizeSelector.getItems().setAll(FontSize.values());
        fontSizeSelector.setConverter(new StringConverter<>() {
            @Override
            public String toString(FontSize value) {
                return value == null ? "" : text(fontSizeKey(value));
            }

            @Override
            public FontSize fromString(String value) {
                return List.of(FontSize.values()).stream()
                        .filter(candidate -> text(fontSizeKey(candidate))
                                .equals(value))
                        .findFirst()
                        .orElse(null);
            }
        });
        fontSizeSelector.setValue(fontSize.get());
        fontSizeSelector.getStyleClass().add("settings-selector");

        localized(generalNotificationsToggle, Key.ENABLE_NOTIFICATIONS);
        localized(notificationEnabledToggle, Key.ENABLE_NOTIFICATIONS);
        localized(learningTipsToggle, Key.SHOW_LEARNING_TIPS);
        localized(taskRemindersToggle, Key.TASK_REMINDERS);
        localized(scheduleRemindersToggle, Key.SCHEDULE_REMINDERS);
        localized(progressNotificationsToggle, Key.PROGRESS_UPDATES);
        localized(boldTextToggle, Key.ENABLE_BOLD_TEXT);
        localized(saveButton, Key.SAVE_CHANGES);

        styleCheckBox(generalNotificationsToggle);
        styleCheckBox(notificationEnabledToggle);
        styleCheckBox(learningTipsToggle);
        styleCheckBox(taskRemindersToggle);
        styleCheckBox(scheduleRemindersToggle);
        styleCheckBox(progressNotificationsToggle);
        styleCheckBox(boldTextToggle);

        generalNotificationsToggle.setSelected(
                notificationsEnabled.get()
        );
        notificationEnabledToggle.setSelected(
                notificationsEnabled.get()
        );
        learningTipsToggle.setSelected(showLearningTips.get());
        taskRemindersToggle.setSelected(studyTaskReminders.get());
        scheduleRemindersToggle.setSelected(scheduleReminders.get());
        progressNotificationsToggle.setSelected(
                progressNotifications.get()
        );
        boldTextToggle.setSelected(boldText.get());
        taskRemindersToggle.disableProperty().bind(
                notificationsEnabled.not()
        );
        scheduleRemindersToggle.disableProperty().bind(
                notificationsEnabled.not()
        );
        progressNotificationsToggle.disableProperty().bind(
                notificationsEnabled.not()
        );

        for (Theme availableTheme : Theme.values()) {
            RadioButton radioButton = new RadioButton();
            radioButton.setUserData(availableTheme);
            radioButton.setToggleGroup(themeToggleGroup);
            radioButton.getStyleClass().add("settings-theme-option");
            localized(radioButton, themeKey(availableTheme));
            themeButtons.put(availableTheme, radioButton);
        }
        themeToggleGroup.selectToggle(themeButtons.get(theme.get()));

        saveButton.getStyleClass().addAll(
                "primary-button",
                "settings-save-button"
        );
        saveButton.setOnAction(event -> saveChanges());
        feedbackLabel.setWrapText(true);
        feedbackLabel.getStyleClass().add("settings-feedback");
    }

    private void styleCheckBox(CheckBox checkBox) {
        checkBox.getStyleClass().add("settings-checkbox");
    }

    private <T extends Labeled> T localized(T control, Key key) {
        localizedControls.put(control, key);
        control.setText(text(key));
        return control;
    }

    private String text(Key key) {
        return SettingsLocalization.text(key, language.get());
    }

    private void refreshLocalizedText() {
        localizedControls.forEach(
                (control, key) -> control.setText(text(key))
        );
        categoryButtons.forEach((category, button) ->
                button.setText(
                        category.icon() + "   " +
                                text(categoryKey(category))
                )
        );
        if (panelTitle != null && panelDescription != null) {
            panelTitle.setText(text(categoryKey(selectedCategory)));
            panelDescription.setText(text(descriptionKey(selectedCategory)));
        }
        languageSelector.setValue(null);
        languageSelector.setValue(language.get());
        generalThemeSelector.setValue(null);
        generalThemeSelector.setValue(theme.get());
        fontSizeSelector.setValue(null);
        fontSizeSelector.setValue(fontSize.get());
    }

    private Key categoryKey(Category category) {
        return switch (category) {
            case GENERAL -> Key.CATEGORY_GENERAL;
            case NOTIFICATIONS -> Key.CATEGORY_NOTIFICATIONS;
            case APPEARANCE -> Key.CATEGORY_APPEARANCE;
            case ACCOUNT -> Key.CATEGORY_ACCOUNT;
            case PRIVACY_SECURITY -> Key.CATEGORY_PRIVACY_SECURITY;
        };
    }

    private Key descriptionKey(Category category) {
        return switch (category) {
            case GENERAL -> Key.DESCRIPTION_GENERAL;
            case NOTIFICATIONS -> Key.DESCRIPTION_NOTIFICATIONS;
            case APPEARANCE -> Key.DESCRIPTION_APPEARANCE;
            case ACCOUNT -> Key.DESCRIPTION_ACCOUNT;
            case PRIVACY_SECURITY -> Key.DESCRIPTION_PRIVACY_SECURITY;
        };
    }

    private Key languageKey(String value) {
        return SettingsSupport.KANNADA_LANGUAGE.equals(value)
                ? Key.LANGUAGE_KANNADA
                : Key.LANGUAGE_ENGLISH;
    }

    private Key themeKey(Theme value) {
        return switch (value) {
            case LIGHT -> Key.THEME_LIGHT;
            case DARK -> Key.THEME_DARK;
            case AUTO -> Key.THEME_AUTO;
        };
    }

    private Key fontSizeKey(FontSize value) {
        return switch (value) {
            case SMALL -> Key.FONT_SMALL;
            case MEDIUM -> Key.FONT_MEDIUM;
            case LARGE -> Key.FONT_LARGE;
        };
    }

    private void configureListeners() {
        languageSelector.valueProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (newValue != null && !newValue.equals(language.get())) {
                        language.set(newValue);
                    }
                }
        );
        language.addListener((observable, oldValue, newValue) -> {
            if (!newValue.equals(languageSelector.getValue())) {
                languageSelector.setValue(newValue);
            }
            refreshLocalizedText();
            preferencesChanged();
        });

        generalThemeSelector.valueProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (newValue != null && newValue != theme.get()) {
                        theme.set(newValue);
                    }
                }
        );
        themeToggleGroup.selectedToggleProperty().addListener(
                (observable, oldToggle, newToggle) -> {
                    if (newToggle != null) {
                        theme.set((Theme) newToggle.getUserData());
                    }
                }
        );
        theme.addListener((observable, oldValue, newValue) -> {
            if (newValue == null) {
                return;
            }
            if (generalThemeSelector.getValue() != newValue) {
                generalThemeSelector.setValue(newValue);
            }
            Toggle selectedToggle = themeToggleGroup.getSelectedToggle();
            if (selectedToggle == null
                    || selectedToggle.getUserData() != newValue) {
                themeToggleGroup.selectToggle(themeButtons.get(newValue));
            }
            preferencesChanged();
        });

        fontSizeSelector.valueProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (newValue != null && newValue != fontSize.get()) {
                        fontSize.set(newValue);
                    }
                }
        );
        fontSize.addListener((observable, oldValue, newValue) -> {
            if (newValue == null) {
                return;
            }
            if (fontSizeSelector.getValue() != newValue) {
                fontSizeSelector.setValue(newValue);
            }
            preferencesChanged();
        });
        boldTextToggle.selectedProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (boldText.get() != newValue) {
                        boldText.set(newValue);
                    }
                }
        );
        boldText.addListener((observable, oldValue, newValue) -> {
            if (boldTextToggle.isSelected() != newValue) {
                boldTextToggle.setSelected(newValue);
            }
            preferencesChanged();
        });

        observeCheckBox(generalNotificationsToggle, notificationsEnabled);
        observeCheckBox(notificationEnabledToggle, notificationsEnabled);
        observeCheckBox(learningTipsToggle, showLearningTips);
        observeCheckBox(taskRemindersToggle, studyTaskReminders);
        observeCheckBox(scheduleRemindersToggle, scheduleReminders);
        observeCheckBox(progressNotificationsToggle, progressNotifications);
    }

    private void observeCheckBox(
            CheckBox checkBox,
            javafx.beans.property.BooleanProperty property) {
        checkBox.selectedProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (property.get() != newValue) {
                        property.set(newValue);
                    }
                }
        );
        property.addListener((observable, oldValue, newValue) -> {
            if (checkBox.isSelected() != newValue) {
                checkBox.setSelected(newValue);
            }
            preferencesChanged();
        });
    }

    private void buildView() {
        Label title = localized(new Label(), Key.PAGE_TITLE);
        title.getStyleClass().add("page-title");
        Label subtitle = localized(new Label(), Key.PAGE_SUBTITLE);
        subtitle.getStyleClass().add("page-subtitle");
        VBox pageHeading = new VBox(5, title, subtitle);
        pageHeading.getStyleClass().add("settings-heading");
        Label pageIcon = new Label("⚙");
        pageIcon.setAccessibleText("Settings");
        pageIcon.getStyleClass().add("settings-page-icon");
        HBox pageHeader = new HBox(14, pageIcon, pageHeading);
        pageHeader.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(pageHeading, Priority.ALWAYS);

        VBox categories = new VBox(5);
        categories.getStyleClass().add("settings-category-panel");
        for (Category category : Category.values()) {
            Button button = new Button();
            button.setUserData(category);
            button.setMaxWidth(Double.MAX_VALUE);
            button.setAlignment(Pos.CENTER_LEFT);
            button.getStyleClass().add("settings-category-button");
            button.setOnAction(event -> selectCategory(category));
            categoryButtons.put(category, button);
            categories.getChildren().add(button);
            categoryPanels.put(category, createCategoryPanel(category));
        }

        panelTitle = localized(new Label(), Key.CATEGORY_GENERAL);
        panelTitle.getStyleClass().add("settings-panel-title");
        panelDescription = localized(
                new Label(),
                Key.DESCRIPTION_GENERAL
        );
        panelDescription.setWrapText(true);
        panelDescription.getStyleClass().add("settings-panel-description");
        panelIcon = new Label(Category.GENERAL.icon());
        panelIcon.getStyleClass().add("settings-detail-icon");
        panelHeading = new HBox(10, panelIcon, panelTitle);
        panelHeading.setAlignment(Pos.CENTER_LEFT);
        VBox detailCard = new VBox(12);
        detailCard.setPadding(new Insets(16));
        detailCard.getStyleClass().add("settings-detail-panel");
        detailPanel.setFillWidth(true);
        detailPanel.setMaxWidth(Double.MAX_VALUE);
        detailPanel.getChildren().addAll(
                panelHeading,
                panelDescription,
                categoryPanels.get(Category.GENERAL),
                createSaveFooter()
        );
        detailCard.getChildren().setAll(detailPanel);

        GridPane layout = new GridPane();
        layout.setHgap(12);
        layout.setVgap(12);
        ColumnConstraints categoryColumn = new ColumnConstraints();
        categoryColumn.setPercentWidth(27);
        categoryColumn.setHgrow(Priority.ALWAYS);
        categoryColumn.setMinWidth(0);
        ColumnConstraints detailColumn = new ColumnConstraints();
        detailColumn.setPercentWidth(73);
        detailColumn.setHgrow(Priority.ALWAYS);
        detailColumn.setMinWidth(0);
        layout.getColumnConstraints().addAll(categoryColumn, detailColumn);
        layout.add(categories, 0, 0);
        layout.add(detailCard, 1, 0);
        GridPane.setHgrow(categories, Priority.ALWAYS);
        GridPane.setHgrow(detailCard, Priority.ALWAYS);
        content.widthProperty().addListener(
                (observable, oldWidth, newWidth) ->
                        setResponsiveLayout(layout, categories, detailCard,
                                newWidth.doubleValue())
        );
        setResponsiveLayout(layout, categories, detailCard, 1100);

        content.getChildren().addAll(pageHeader, layout);
        selectCategory(Category.GENERAL);
        refreshLocalizedText();
    }

    private void setResponsiveLayout(
            GridPane layout,
            VBox categories,
            VBox detailCard,
            double width) {
        boolean stack = width < 760;
        layout.getColumnConstraints().clear();
        ColumnConstraints first = new ColumnConstraints();
        first.setPercentWidth(stack ? 100 : 27);
        first.setHgrow(Priority.ALWAYS);
        first.setMinWidth(0);
        layout.getColumnConstraints().add(first);
        if (stack) {
            GridPane.setColumnIndex(detailCard, 0);
            GridPane.setRowIndex(detailCard, 1);
        } else {
            ColumnConstraints second = new ColumnConstraints();
            second.setPercentWidth(73);
            second.setHgrow(Priority.ALWAYS);
            second.setMinWidth(0);
            layout.getColumnConstraints().add(second);
            GridPane.setColumnIndex(detailCard, 1);
            GridPane.setRowIndex(detailCard, 0);
        }
        GridPane.setColumnIndex(categories, 0);
    }

    private VBox createCategoryPanel(Category category) {
        VBox panel = new VBox(10);
        panel.getStyleClass().add("settings-category-content");
        switch (category) {
            case GENERAL -> {
                Label languageLabel = localized(new Label(), Key.LANGUAGE);
                Label themeLabel = localized(new Label(), Key.THEME);
                languageLabel.getStyleClass().add("settings-field-label");
                themeLabel.getStyleClass().add("settings-field-label");
                VBox languageField = new VBox(
                        7,
                        createFieldCaption("🌐", languageLabel),
                        languageSelector
                );
                VBox themeField = new VBox(
                        7,
                        createFieldCaption("◐", themeLabel),
                        generalThemeSelector
                );
                languageSelector.setMaxWidth(Double.MAX_VALUE);
                generalThemeSelector.setMaxWidth(Double.MAX_VALUE);

                HBox notificationsRow = createToggleRow(
                        generalNotificationsToggle
                );
                HBox learningTipsRow = createToggleRow(learningTipsToggle);
                Label infoIcon = new Label("ⓘ");
                infoIcon.getStyleClass().add("settings-info-icon");
                Label infoText = localized(
                        new Label(),
                        Key.NOTIFICATIONS_EXPLANATION
                );
                infoText.setWrapText(true);
                infoText.getStyleClass().add("settings-info-copy");
                HBox infoBanner = new HBox(10, infoIcon, infoText);
                infoBanner.setAlignment(Pos.CENTER_LEFT);
                infoBanner.getStyleClass().add("settings-info-banner");

                VBox preferences = new VBox(
                        13,
                        languageField,
                        themeField,
                        notificationsRow,
                        learningTipsRow,
                        infoBanner
                );
                preferences.getStyleClass().add("settings-general-controls");
                HBox.setHgrow(preferences, Priority.ALWAYS);
                VBox illustration = createSettingsIllustration();
                HBox generalLayout = new HBox(18, preferences, illustration);
                generalLayout.setAlignment(Pos.TOP_LEFT);
                generalLayout.getStyleClass().add("settings-general-layout");
                panel.widthProperty().addListener(
                        (observable, oldWidth, newWidth) -> {
                            boolean showIllustration =
                                    newWidth.doubleValue() >= 520;
                            illustration.setVisible(showIllustration);
                            illustration.setManaged(showIllustration);
                        }
                );
                panel.getChildren().add(generalLayout);
            }
            case NOTIFICATIONS -> {
                Label explanation = localized(
                        new Label(),
                        Key.NOTIFICATIONS_EXPLANATION
                );
                explanation.setWrapText(true);
                explanation.getStyleClass().add("settings-note");
                panel.getChildren().addAll(
                        explanation,
                        createToggleRow(notificationEnabledToggle),
                        createToggleRow(taskRemindersToggle),
                        createToggleRow(scheduleRemindersToggle),
                        createToggleRow(progressNotificationsToggle)
                );
            }
            case APPEARANCE -> {
                Label prompt = localized(
                        new Label(),
                        Key.APPEARANCE_THEME_PROMPT
                );
                prompt.getStyleClass().add("settings-field-label");
                HBox options = new HBox(10);
                options.getStyleClass().add("settings-theme-options");
                options.getChildren().addAll(
                        themeButtons.get(Theme.LIGHT),
                        themeButtons.get(Theme.DARK),
                        themeButtons.get(Theme.AUTO)
                );
                Label autoNote = localized(
                        new Label(),
                        Key.AUTO_THEME_NOTE
                );
                autoNote.setWrapText(true);
                autoNote.getStyleClass().add("settings-note");
                GridPane fontSizeRow = new GridPane();
                fontSizeRow.setHgap(16);
                fontSizeRow.setVgap(8);
                Label fontSizeLabel = localized(
                        new Label(),
                        Key.FONT_SIZE
                );
                fontSizeLabel.getStyleClass().add("settings-field-label");
                fontSizeRow.addRow(0, fontSizeLabel, fontSizeSelector);
                GridPane.setHgrow(fontSizeSelector, Priority.ALWAYS);
                panel.getChildren().addAll(
                        prompt,
                        options,
                        autoNote,
                        fontSizeRow,
                        createToggleRow(boldTextToggle)
                );
            }
            case ACCOUNT -> {
                addAccountField(panel, Key.ACCOUNT_NAME, session.name());
                addAccountField(panel, Key.ACCOUNT_EMAIL, session.email());
                addAccountField(panel, Key.ACCOUNT_ROLE, session.role());
                if ("ADMIN".equalsIgnoreCase(session.role())) {
                    Label unavailable = localized(
                            new Label(),
                            Key.ADMIN_PROFILE_LIMIT
                    );
                    unavailable.setWrapText(true);
                    unavailable.getStyleClass().add("settings-note");
                    panel.getChildren().add(unavailable);
                } else {
                    Button profileButton = localized(
                            new Button(),
                            Key.OPEN_MY_PROFILE
                    );
                    profileButton.getStyleClass().add("secondary-button");
                    profileButton.setOnAction(event -> onOpenProfile.run());
                    panel.getChildren().add(profileButton);
                }
            }
            case PRIVACY_SECURITY -> {
                Label localStorage = localized(
                        new Label(),
                        Key.PRIVACY_LOCAL_STORAGE
                );
                localStorage.setWrapText(true);
                localStorage.getStyleClass().add("settings-note");
                Label securityAvailability = localized(
                        new Label(),
                        Key.PRIVACY_SECURITY_LIMIT
                );
                securityAvailability.setWrapText(true);
                securityAvailability.getStyleClass().add("settings-note");
                Button signOutButton = localized(
                        new Button(),
                        Key.SIGN_OUT
                );
                signOutButton.getStyleClass().add("settings-sign-out-button");
                signOutButton.setOnAction(event -> onSignOut.run());
                panel.getChildren().addAll(
                        localStorage,
                        securityAvailability,
                        signOutButton
                );
            }
        }
        return panel;
    }

    private HBox createFieldCaption(String iconText, Label label) {
        Label icon = new Label(iconText);
        icon.getStyleClass().add("settings-field-icon");
        HBox caption = new HBox(8, icon, label);
        caption.setAlignment(Pos.CENTER_LEFT);
        return caption;
    }

    private HBox createToggleRow(CheckBox preference) {
        ToggleButton toggle = new ToggleButton();
        toggle.textProperty().bind(preference.textProperty());
        toggle.selectedProperty().bindBidirectional(
                preference.selectedProperty()
        );
        toggle.disableProperty().bind(preference.disableProperty());
        toggle.setMaxWidth(Double.MAX_VALUE);
        toggle.setAlignment(Pos.CENTER_LEFT);
        toggle.getStyleClass().add("settings-toggle-switch");

        Region track = new Region();
        track.getStyleClass().add("settings-switch-track");
        Region thumb = new Region();
        thumb.getStyleClass().add("settings-switch-thumb");
        StackPane switchGraphic = new StackPane(track, thumb);
        switchGraphic.setMinSize(40, 22);
        switchGraphic.setPrefSize(40, 22);
        switchGraphic.setMaxSize(40, 22);
        switchGraphic.getStyleClass().add("settings-switch-graphic");
        toggle.setGraphic(switchGraphic);

        Runnable syncSwitchGraphic = () -> {
            boolean selected = toggle.isSelected();
            track.getStyleClass().remove("settings-switch-track-selected");
            if (selected) {
                track.getStyleClass().add("settings-switch-track-selected");
            }
            StackPane.setAlignment(
                    thumb,
                    selected ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT
            );
        };
        toggle.selectedProperty().addListener(
                (observable, oldValue, newValue) -> syncSwitchGraphic.run()
        );
        syncSwitchGraphic.run();

        HBox row = new HBox(toggle);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("settings-toggle-row");
        HBox.setHgrow(toggle, Priority.ALWAYS);
        return row;
    }

    private VBox createSettingsIllustration() {
        Label orbit = new Label();
        orbit.getStyleClass().add("settings-illustration-orbit");
        Label gear = new Label("⚙");
        gear.getStyleClass().add("settings-illustration-gear");
        Label languageBadge = new Label("◎");
        Label appearanceBadge = new Label("◐");
        Label preferenceBadge = new Label("✓");
        languageBadge.getStyleClass().add("settings-illustration-badge");
        appearanceBadge.getStyleClass().add("settings-illustration-badge");
        preferenceBadge.getStyleClass().add("settings-illustration-badge");

        StackPane artwork = new StackPane(
                orbit,
                gear,
                languageBadge,
                appearanceBadge,
                preferenceBadge
        );
        artwork.setMinSize(190, 190);
        artwork.setPrefSize(205, 205);
        artwork.setMaxSize(205, 205);
        artwork.setPadding(new Insets(14));
        StackPane.setAlignment(languageBadge, Pos.TOP_LEFT);
        StackPane.setAlignment(appearanceBadge, Pos.TOP_RIGHT);
        StackPane.setAlignment(preferenceBadge, Pos.BOTTOM_RIGHT);

        VBox illustration = new VBox(artwork);
        illustration.setAlignment(Pos.CENTER);
        illustration.setMinWidth(165);
        illustration.setPrefWidth(205);
        illustration.setMaxWidth(220);
        illustration.getStyleClass().add("settings-illustration");
        return illustration;
    }

    private void addAccountField(VBox panel, Key labelKey, String value) {
        VBox field = new VBox(4);
        Label fieldName = localized(new Label(), labelKey);
        fieldName.getStyleClass().add("settings-field-label");
        boolean hasValue = value != null && !value.isBlank();
        Label fieldValue = hasValue
                ? new Label(value)
                : localized(new Label(), Key.NOT_AVAILABLE);
        fieldValue.setWrapText(true);
        fieldValue.getStyleClass().add("settings-account-value");
        field.getChildren().addAll(fieldName, fieldValue);
        panel.getChildren().add(field);
    }

    private HBox createSaveFooter() {
        saveButton.setDisable(true);
        feedbackLabel.getStyleClass().add("settings-feedback");
        HBox footer = new HBox(10, saveButton, feedbackLabel);
        footer.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(feedbackLabel, Priority.ALWAYS);
        footer.getStyleClass().add("settings-footer");
        return footer;
    }

    private void selectCategory(Category category) {
        selectedCategory = category;
        categoryButtons.forEach((value, button) -> {
            button.getStyleClass().remove("settings-category-selected");
            if (value == category) {
                button.getStyleClass().add("settings-category-selected");
            }
        });
        panelIcon.setText(category.icon());
        panelTitle.setText(text(categoryKey(category)));
        panelDescription.setText(text(descriptionKey(category)));
        detailPanel.getChildren().setAll(
                panelHeading,
                panelDescription,
                categoryPanels.get(category),
                detailPanel.getChildren().get(detailPanel.getChildren().size() - 1)
        );
        applyTheme(root.getScene());
    }

    private void draftChanged() {
        if (!restoringPreferences) {
            updateFeedback();
        }
    }

    private void preferencesChanged() {
        draftChanged();
        applyTheme(root.getScene());
    }

    private UserPreferences currentPreferences() {
        return new UserPreferences(
                language.get(),
                theme.get(),
                notificationsEnabled.get(),
                showLearningTips.get(),
                studyTaskReminders.get(),
                scheduleReminders.get(),
                progressNotifications.get(),
                fontSize.get(),
                boldText.get()
        );
    }

    private void applyPreferences(UserPreferences preferences) {
        restoringPreferences = true;
        try {
            setPreferenceProperties(preferences);
        } finally {
            restoringPreferences = false;
        }
        updateControls();
        refreshLocalizedText();
        applyTheme(root.getScene());
    }

    private void setPreferenceProperties(UserPreferences preferences) {
        language.set(preferences.language());
        theme.set(preferences.theme());
        notificationsEnabled.set(preferences.notificationsEnabled());
        showLearningTips.set(preferences.showLearningTips());
        studyTaskReminders.set(preferences.studyTaskReminders());
        scheduleReminders.set(preferences.scheduleReminders());
        progressNotifications.set(preferences.progressNotifications());
        fontSize.set(preferences.fontSize());
        boldText.set(preferences.boldText());
    }

    private void updateControls() {
        languageSelector.setValue(language.get());
        generalThemeSelector.setValue(theme.get());
        generalNotificationsToggle.setSelected(notificationsEnabled.get());
        notificationEnabledToggle.setSelected(notificationsEnabled.get());
        learningTipsToggle.setSelected(showLearningTips.get());
        taskRemindersToggle.setSelected(studyTaskReminders.get());
        scheduleRemindersToggle.setSelected(scheduleReminders.get());
        progressNotificationsToggle.setSelected(progressNotifications.get());
        fontSizeSelector.setValue(fontSize.get());
        boldTextToggle.setSelected(boldText.get());
        themeToggleGroup.selectToggle(themeButtons.get(theme.get()));
    }

    private void updateFeedback() {
        boolean dirty = hasUnsavedChanges();
        saveButton.setDisable(!dirty);
        feedbackLabel.getStyleClass().removeAll(
                "settings-feedback-error",
                "settings-feedback-warning"
        );
        if (dirty) {
            feedbackLabel.setText(text(Key.UNSAVED_CHANGES));
            if (settingsStore == null) {
                feedbackLabel.setText(
                        text(Key.UNSAVED_STORAGE_UNAVAILABLE)
                );
                feedbackLabel.getStyleClass().add(
                        "settings-feedback-warning"
                );
            }
        } else if (storageWarning != null) {
            feedbackLabel.setText(text(storageWarning));
            feedbackLabel.getStyleClass().add(
                    "settings-feedback-warning"
            );
        } else {
            feedbackLabel.setText("");
        }
    }

    private boolean saveChanges() {
        UserPreferences changes = currentPreferences();
        try {
            if (settingsStore == null) {
                throw new IllegalStateException(
                        text(Key.STORAGE_UNAVAILABLE)
                );
            }
            settingsStore.save(changes);
            savedPreferences = changes;
            storageWarning = null;
            feedbackLabel.getStyleClass().removeAll(
                    "settings-feedback-error",
                    "settings-feedback-warning"
            );
            feedbackLabel.setText(text(Key.SAVED));
            saveButton.setDisable(true);
            applyTheme(root.getScene());
            return true;
        } catch (BackingStoreException
                 | IllegalArgumentException
                 | IllegalStateException
                 | SecurityException exception) {
            feedbackLabel.setText(
                    text(Key.SAVE_ERROR_PREFIX) +
                            displayOr(
                                    exception.getMessage(),
                                    text(Key.SAVE_ERROR_FALLBACK)
                            )
            );
            feedbackLabel.getStyleClass().removeAll(
                    "settings-feedback-warning"
            );
            if (!feedbackLabel.getStyleClass().contains(
                    "settings-feedback-error")) {
                feedbackLabel.getStyleClass().add(
                        "settings-feedback-error"
                );
            }
            return false;
        }
    }

    private void applyTheme(Scene scene) {
        if (scene != null) {
            ThemeSupport.apply(scene, currentPreferences());
        }
    }

    private String displayOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
