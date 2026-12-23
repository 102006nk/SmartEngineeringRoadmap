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

        StackPane brandMark = new StackPane(new Label("◆"));
        brandMark.getStyleClass().add("brand-mark");
        Label logo = new Label("Smart Engineering\nRoadmap");
        logo.getStyleClass().add("brand-name");
        logo.setWrapText(true);
        VBox brandText = new VBox(logo);
        HBox brand = new HBox(10, brandMark, brandText);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.getStyleClass().add("brand");

        VBox menu = new VBox(3);
        for (Screen screen : Screen.values()) {
            addMenuButton(menu, screen);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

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
                logoutButton,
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
