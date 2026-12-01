package com.smartengineering.desktop.navigation;

import java.util.Objects;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class SidebarNavigation extends VBox {

    private static final String DEFAULT_BUTTON_STYLE =
            "-fx-background-color: transparent;" +
            "-fx-text-fill: #E2E8F0;" +
            "-fx-font-size: 14px;" +
            "-fx-padding: 12 8 12 8;" +
            "-fx-background-radius: 7;" +
            "-fx-cursor: hand;";

    private static final String SELECTED_BUTTON_STYLE =
            "-fx-background-color: #334B85;" +
            "-fx-text-fill: white;" +
            "-fx-font-size: 14px;" +
            "-fx-font-weight: bold;" +
            "-fx-padding: 12 8 12 8;" +
            "-fx-background-radius: 7;" +
            "-fx-cursor: hand;";

    private final Consumer<Screen> onNavigate;
    private final Runnable onLogout;
    private Button selectedButton;

    public SidebarNavigation(
            Consumer<Screen> onNavigate,
            String userName,
            Runnable onLogout) {
        this.onNavigate = Objects.requireNonNull(onNavigate);
        this.onLogout = Objects.requireNonNull(onLogout);

        setSpacing(25);
        setPadding(new Insets(30, 20, 25, 20));
        setPrefWidth(230);
        setStyle("-fx-background-color: #172554;");

        Label logo = new Label("SMART ROADMAP");
        logo.setStyle(
                "-fx-text-fill: white;" +
                "-fx-font-size: 19px;" +
                "-fx-font-weight: bold;"
        );

        Label subtitle = new Label("Engineering Student Portal");
        subtitle.setStyle(
                "-fx-text-fill: #A5B4FC;" +
                "-fx-font-size: 11px;"
        );

        VBox branding = new VBox(7, logo, subtitle);

        Label menuTitle = new Label("MAIN MENU");
        menuTitle.setStyle(
                "-fx-text-fill: #94A3B8;" +
                "-fx-font-size: 11px;" +
                "-fx-font-weight: bold;"
        );

        VBox menu = new VBox(12);
        for (Screen screen : Screen.values()) {
            addMenuButton(menu, screen);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label footer = new Label(
                "Smart Engineering Roadmap\nVersion 1.0"
        );
        footer.setStyle(
                "-fx-text-fill: #94A3B8;" +
                "-fx-font-size: 11px;"
        );

        Label signedInAs = new Label("Signed in as " + userName);
        signedInAs.setWrapText(true);
        signedInAs.setStyle(
                "-fx-text-fill: #CBD5E1;" +
                "-fx-font-size: 11px;"
        );

        Button logoutButton = new Button("Sign out");
        logoutButton.setMaxWidth(Double.MAX_VALUE);
        logoutButton.setAlignment(Pos.CENTER_LEFT);
        logoutButton.setStyle(DEFAULT_BUTTON_STYLE);
        logoutButton.setOnAction(event -> this.onLogout.run());

        getChildren().addAll(
                branding,
                menuTitle,
                menu,
                spacer,
                signedInAs,
                logoutButton,
                footer
        );
    }

    private void addMenuButton(VBox menu, Screen screen) {
        Button button = new Button(screen.getButtonText());
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setStyle(DEFAULT_BUTTON_STYLE);
        button.setOnAction(event -> {
            selectButton(button);
            onNavigate.accept(screen);
        });

        menu.getChildren().add(button);
        if (screen == Screen.DASHBOARD) {
            selectButton(button);
        }
    }

    private void selectButton(Button button) {
        if (selectedButton != null) {
            selectedButton.setStyle(DEFAULT_BUTTON_STYLE);
        }

        selectedButton = button;
        selectedButton.setStyle(SELECTED_BUTTON_STYLE);
    }

    public enum Screen {
        DASHBOARD("▦   Dashboard"),
        CAREER_EXPLORATION("◎   Career Exploration"),
        LEARNING_ROADMAP("◇   Learning Roadmap"),
        LEARNING_RESOURCES("▤   Learning Resources"),
        STUDY_SCHEDULE("▣   Study Schedule"),
        MY_PROGRESS("▥   My Progress");

        private final String buttonText;

        Screen(String buttonText) {
            this.buttonText = buttonText;
        }

        public String getButtonText() {
            return buttonText;
        }
    }
}
