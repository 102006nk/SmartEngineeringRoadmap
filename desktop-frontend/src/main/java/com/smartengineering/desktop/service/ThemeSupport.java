package com.smartengineering.desktop.service;

import com.smartengineering.desktop.screens.SettingsSupport.FontSize;
import com.smartengineering.desktop.screens.SettingsSupport;
import com.smartengineering.desktop.screens.SettingsSupport.Theme;
import com.smartengineering.desktop.screens.SettingsSupport.UserPreferences;

import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Labeled;
import javafx.scene.control.TextInputControl;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

import java.util.Set;
import java.util.Objects;

public final class ThemeSupport {

    private static final String DARK_THEME_CLASS = "app-theme-dark";
    private static final String AUTO_THEME_CLASS = "app-theme-auto";
    private static final String SMALL_FONT_CLASS = "app-font-small";
    private static final String LARGE_FONT_CLASS = "app-font-large";
    private static final String BOLD_TEXT_CLASS = "app-bold-text";
    private static final String KANNADA_CLASS = "app-language-kannada";
    private static final String PREFERENCES_KEY =
            ThemeSupport.class.getName() + ".preferences";
    private static final String FONT_OBSERVER_KEY =
            ThemeSupport.class.getName() + ".fontObserver";
    private static final String BASE_FONT_KEY =
            ThemeSupport.class.getName() + ".baseFont";
    private static final Set<String> EMPHASIZED_CLASSES = Set.of(
            "nav-button",
            "settings-category-button",
            "profile-header-name",
            "profile-student-name"
    );

    private ThemeSupport() {
    }

    public static void apply(Scene scene, Theme theme) {
        Objects.requireNonNull(scene, "scene");
        Objects.requireNonNull(theme, "theme");
        Parent root = scene.getRoot();
        root.getStyleClass().removeAll(
                DARK_THEME_CLASS,
                AUTO_THEME_CLASS
        );
        switch (theme) {
            case DARK -> root.getStyleClass().add(DARK_THEME_CLASS);
            case AUTO -> root.getStyleClass().add(AUTO_THEME_CLASS);
            case LIGHT -> {
            }
        }
    }

    public static void apply(Scene scene, UserPreferences preferences) {
        Objects.requireNonNull(preferences, "preferences");
        apply(scene, preferences.theme());

        Parent root = scene.getRoot();
        root.getStyleClass().removeAll(
                SMALL_FONT_CLASS,
                LARGE_FONT_CLASS,
                BOLD_TEXT_CLASS,
                KANNADA_CLASS
        );
        if (preferences.fontSize() == FontSize.SMALL) {
            root.getStyleClass().add(SMALL_FONT_CLASS);
        } else if (preferences.fontSize() == FontSize.LARGE) {
            root.getStyleClass().add(LARGE_FONT_CLASS);
        }
        if (preferences.boldText()) {
            root.getStyleClass().add(BOLD_TEXT_CLASS);
        }
        if (SettingsSupport.KANNADA_LANGUAGE.equals(preferences.language())) {
            root.getStyleClass().add(KANNADA_CLASS);
        }

        root.getProperties().put(PREFERENCES_KEY, preferences);
        root.applyCss();
        observeTree(scene, root);
        applyFonts(root, preferences);
    }

    public static Theme effectiveTheme(Theme theme) {
        Objects.requireNonNull(theme, "theme");
        return theme == Theme.DARK ? Theme.DARK : Theme.LIGHT;
    }

    private static void observeTree(Scene scene, Parent parent) {
        if (parent.getProperties().putIfAbsent(
                FONT_OBSERVER_KEY,
                Boolean.TRUE
        ) != null) {
            return;
        }
        parent.getChildrenUnmodifiable().addListener(
                (ListChangeListener<Node>) change -> {
                    while (change.next()) {
                        for (Node added : change.getAddedSubList()) {
                            observeSubtree(scene, added);
                        }
                    }
                    Platform.runLater(() -> applyCurrentFonts(scene));
                }
        );
        for (Node child : parent.getChildrenUnmodifiable()) {
            observeSubtree(scene, child);
        }
    }

    private static void observeSubtree(Scene scene, Node node) {
        if (node instanceof Parent parent) {
            observeTree(scene, parent);
        }
    }

    private static void applyCurrentFonts(Scene scene) {
        Parent root = scene.getRoot();
        Object preferences = root.getProperties().get(PREFERENCES_KEY);
        if (preferences instanceof UserPreferences userPreferences) {
            root.applyCss();
            applyFonts(root, userPreferences);
        }
    }

    private static void applyFonts(Node node, UserPreferences preferences) {
        Font font = fontOf(node);
        if (font != null) {
            Object storedFont = node.getProperties().get(BASE_FONT_KEY);
            Font baseFont;
            if (storedFont instanceof Font original) {
                baseFont = original;
            } else {
                baseFont = font;
                node.getProperties().put(BASE_FONT_KEY, baseFont);
            }
            double size = baseFont.getSize() * scale(preferences.fontSize());
            String family = isSettingsContent(node)
                    && SettingsSupport.KANNADA_LANGUAGE
                            .equals(preferences.language())
                            ? "Nirmala UI"
                            : baseFont.getFamily();
            Font adjusted = adjustedFont(
                    baseFont,
                    family,
                    size,
                    preferences.boldText() && isEmphasized(node)
            );
            setFont(node, adjusted);
        }

        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                applyFonts(child, preferences);
            }
        }
    }

    private static Font fontOf(Node node) {
        if (node instanceof Labeled labeled) {
            return labeled.getFont();
        }
        if (node instanceof TextInputControl textInput) {
            return textInput.getFont();
        }
        if (node instanceof Text text) {
            return text.getFont();
        }
        return null;
    }

    static void setFont(Node node, Font font) {
        if (node instanceof Labeled labeled && !labeled.fontProperty().isBound()) {
            labeled.setFont(font);
        } else if (node instanceof TextInputControl textInput
                && !textInput.fontProperty().isBound()) {
            textInput.setFont(font);
        } else if (node instanceof Text text && !text.fontProperty().isBound()) {
            text.setFont(font);
        }
    }

    private static Font adjustedFont(
            Font baseFont,
            String family,
            double size,
            boolean bold) {
        String style = baseFont.getStyle().toLowerCase(java.util.Locale.ROOT);
        FontWeight weight = bold ? FontWeight.BOLD : fontWeight(style);
        FontPosture posture = style.contains("italic")
                ? FontPosture.ITALIC
                : FontPosture.REGULAR;
        return Font.font(family, weight, posture, size);
    }

    private static FontWeight fontWeight(String style) {
        if (style.contains("black")) {
            return FontWeight.BLACK;
        }
        if (style.contains("extra bold")) {
            return FontWeight.EXTRA_BOLD;
        }
        if (style.contains("semi bold")) {
            return FontWeight.SEMI_BOLD;
        }
        if (style.contains("bold")) {
            return FontWeight.BOLD;
        }
        if (style.contains("extra light")) {
            return FontWeight.EXTRA_LIGHT;
        }
        if (style.contains("light")) {
            return FontWeight.LIGHT;
        }
        if (style.contains("thin")) {
            return FontWeight.THIN;
        }
        if (style.contains("medium")) {
            return FontWeight.MEDIUM;
        }
        return FontWeight.NORMAL;
    }

    private static double scale(FontSize fontSize) {
        return switch (fontSize) {
            case SMALL -> 0.9;
            case MEDIUM -> 1.0;
            case LARGE -> 1.12;
        };
    }

    private static boolean isEmphasized(Node node) {
        for (String styleClass : node.getStyleClass()) {
            if (EMPHASIZED_CLASSES.contains(styleClass)
                    || styleClass.endsWith("-title")
                    || styleClass.endsWith("-heading")
                    || styleClass.endsWith("-label")) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSettingsContent(Node node) {
        Node current = node;
        while (current != null) {
            if (current.getStyleClass().contains("settings-content")) {
                return true;
            }
            current = current.getParent();
        }
        return false;
    }
}
