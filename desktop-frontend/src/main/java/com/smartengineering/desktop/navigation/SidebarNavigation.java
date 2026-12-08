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
        setPrefWidth(244);
        setMinWidth(224);
        getStyleClass().add("sidebar");

        StackPane brandMark = new StackPane(new Label("P"));
        brandMark.getStyleClass().add("brand-mark");
        Label logo = new Label("Pathfinder");
        logo.getStyleClass().add("brand-name");
        Label subtitle = new Label("Smart Engineering Roadmap");
        subtitle.getStyleClass().add("brand-subtitle");
        VBox brandText = new VBox(4, logo, subtitle);
        HBox brand = new HBox(11, brandMark, brandText);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.getStyleClass().add("brand");

        Label profileEyebrow = new Label("STUDENT WORKSPACE");
        profileEyebrow.getStyleClass().add("eyebrow");
        Label profileName = new Label(userName);
        profileName.setWrapText(true);
        profileName.getStyleClass().add("sidebar-profile-name");
        VBox profile = new VBox(4, profileEyebrow, profileName);
        profile.getStyleClass().add("sidebar-profile");

        Label menuTitle = new Label("LEARNING");
        menuTitle.getStyleClass().addAll("eyebrow", "nav-label");
        VBox menu = new VBox(7);
        for (Screen screen : Screen.values()) {
            addMenuButton(menu, screen);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label footerHeading = new Label("BUILT FOR YOUR NEXT MILESTONE");
        footerHeading.getStyleClass().add("eyebrow");
        Label footerNote = new Label("Plan with purpose. Learn with direction.");
        footerNote.setWrapText(true);
        footerNote.getStyleClass().add("sidebar-foot-note");
        VBox footer = new VBox(8, new javafx.scene.control.Separator(),
                footerHeading, footerNote);
        footer.getStyleClass().add("sidebar-foot");

        Button logoutButton = new Button("Sign out");
        logoutButton.setMaxWidth(Double.MAX_VALUE);
        logoutButton.setAlignment(Pos.CENTER_LEFT);
        logoutButton.getStyleClass().add("nav-button");
        VBox.setMargin(logoutButton, new Insets(8, 0, 10, 0));
        logoutButton.setOnAction(event -> this.onLogout.run());

        getChildren().addAll(
                brand,
                profile,
                menuTitle,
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
        DASHBOARD("▦   Dashboard"),
        STUDENT_PROFILE("♙   Student Profile"),
        CAREER_EXPLORATION("◎   Career Exploration"),
        LEARNING_ROADMAP("◇   Learning Roadmap"),
        STUDY_TASKS("✓   Study Tasks"),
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
