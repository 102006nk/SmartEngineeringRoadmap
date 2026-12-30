package com.smartengineering.desktop.navigation;

import java.util.EnumMap;
import java.util.Objects;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class SidebarNavigation extends VBox {

    private final Consumer<Screen> onNavigate;
    private final Runnable onLogout;
    private final EnumMap<Screen, Button> navigationButtons =
            new EnumMap<>(Screen.class);
    private Button selectedButton;
    private Label motivationTitle;
    private Label motivationText;

    public SidebarNavigation(
            Consumer<Screen> onNavigate,
            String userName,
            Runnable onLogout) {
        this.onNavigate = Objects.requireNonNull(onNavigate);
        this.onLogout = Objects.requireNonNull(onLogout);

        setSpacing(0);
        setPrefWidth(220);
        setMinWidth(220);
        getStyleClass().add("sidebar");

        StackPane brandMark = new StackPane(new Label("🎓"));
        brandMark.getStyleClass().add("brand-mark");
        Label logo = new Label("Smart Engineering\nRoadmap");
        logo.getStyleClass().add("brand-name");
        logo.setWrapText(true);
        VBox brandText = new VBox(logo);
        HBox brand = new HBox(10, brandMark, brandText);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.getStyleClass().add("brand");

        motivationTitle = new Label("You're doing great!");
        motivationTitle.getStyleClass().add("sidebar-motivation-title");
        motivationText = new Label(
                "Keep learning to achieve your goals. ✨"
        );
        motivationText.setWrapText(true);
        motivationText.getStyleClass().add("sidebar-motivation-text");

        VBox menu = new VBox(3);
        for (Screen screen : Screen.values()) {
            addMenuButton(menu, screen);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox motivation = new VBox(6);
        motivation.getStyleClass().add("sidebar-motivation");
        Label rocket = new Label("🚀");
        rocket.getStyleClass().add("sidebar-motivation-rocket");
        HBox motivationHeading = new HBox(8, rocket, motivationTitle);
        motivationHeading.setAlignment(Pos.CENTER_LEFT);
        motivation.getChildren().addAll(motivationHeading, motivationText);

        HBox weather = new HBox(8);
        weather.getStyleClass().add("sidebar-weather");
        Label weatherIcon = new Label("☁");
        weatherIcon.getStyleClass().add("sidebar-weather-icon");
        VBox weatherText = new VBox(2,
                new Label("23°C"),
                new Label("Partly cloudy")
        );
        weatherText.getChildren().forEach(node ->
                node.getStyleClass().add("sidebar-weather-text"));
        weather.getChildren().addAll(weatherIcon, weatherText);

        Label footerNote = new Label("Plan • Learn • Achieve");
        footerNote.setWrapText(true);
        footerNote.getStyleClass().add("sidebar-foot-note");
        VBox footer = new VBox(8, new javafx.scene.control.Separator(), footerNote);
        footer.getStyleClass().add("sidebar-foot");

        Button logoutButton = new Button("↪   Logout");
        logoutButton.setMaxWidth(Double.MAX_VALUE);
        logoutButton.setAlignment(Pos.CENTER_LEFT);
        logoutButton.getStyleClass().add("nav-button");
        VBox.setMargin(logoutButton, new Insets(8, 0, 10, 0));
        logoutButton.setOnAction(event -> this.onLogout.run());

        getChildren().addAll(
                brand,
                menu,
                spacer,
                motivation,
                logoutButton,
                weather,
                footer
        );
    }

    private void addMenuButton(VBox menu, Screen screen) {
        Button button = new Button(screen.getButtonText());
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.getStyleClass().add("nav-button");
        button.setOnAction(event -> {
            selectScreen(screen);
            onNavigate.accept(screen);
        });

        navigationButtons.put(screen, button);
        menu.getChildren().add(button);
        if (screen == Screen.DASHBOARD) {
            selectScreen(screen);
        }
    }

    public void selectScreen(Screen screen) {
        Button button = navigationButtons.get(
                Objects.requireNonNull(screen, "screen")
        );
        if (button == null) {
            throw new IllegalArgumentException(
                    "Unsupported screen: " + screen
            );
        }
        selectButton(button);
        updateMotivation(screen);
    }

    private void selectButton(Button button) {
        if (selectedButton != null) {
            selectedButton.getStyleClass().remove("nav-button-active");
        }
        selectedButton = button;
        if (!selectedButton.getStyleClass().contains("nav-button-active")) {
            selectedButton.getStyleClass().add("nav-button-active");
        }
    }

    private void updateMotivation(Screen screen) {
        if (motivationTitle == null || motivationText == null) {
            return;
        }
        if (screen == Screen.CAREER_EXPLORATION) {
            motivationTitle.setText("Explore • Learn • Grow");
            motivationText.setText("Your dream career is just a roadmap away. ✨");
        } else if (screen == Screen.STUDENT_PROFILE) {
            motivationTitle.setText("You're doing great!");
            motivationText.setText(
                    "Keep learning to achieve your goals. ✨"
            );
        } else if (screen == Screen.DASHBOARD) {
            motivationTitle.setText("Plan • Learn • Achieve");
            motivationText.setText("Every small step builds your future.");
        } else {
            motivationTitle.setText("Keep moving forward!");
            motivationText.setText("Your next milestone is closer than you think.");
        }
    }

    public enum Screen {
        DASHBOARD("⌂   Dashboard"),
        STUDENT_PROFILE("♟   My Profile"),
        CAREER_EXPLORATION("▰   Career Exploration"),
        LEARNING_ROADMAP("⌖   Learning Roadmap"),
        LEARNING_RESOURCES("▣   Learning Resources"),
        STUDY_TASKS("☑   Study Tasks"),
        MY_PROGRESS("▥   My Progress"),
        STUDY_SCHEDULE("▦   Study Schedule"),
        SETTINGS("⚙   Settings");

        private final String buttonText;

        Screen(String buttonText) {
            this.buttonText = buttonText;
        }

        public String getButtonText() {
            return buttonText;
        }
    }
}
