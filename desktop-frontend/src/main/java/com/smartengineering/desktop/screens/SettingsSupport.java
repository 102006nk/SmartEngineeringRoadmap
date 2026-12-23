package com.smartengineering.desktop.screens;

import java.util.List;
import java.util.Objects;

public final class SettingsSupport {

    public static final String DEFAULT_LANGUAGE = "English";
    public static final String KANNADA_LANGUAGE = "Kannada";
    public static final List<String> SUPPORTED_LANGUAGES =
            List.of(DEFAULT_LANGUAGE, KANNADA_LANGUAGE);

    private SettingsSupport() {
    }

    public static UserPreferences defaults() {
        return new UserPreferences(
                DEFAULT_LANGUAGE,
                Theme.LIGHT,
                true,
                true,
                true,
                true,
                false,
                FontSize.MEDIUM,
                false
        );
    }

    public enum Theme {
        LIGHT("Light"),
        DARK("Dark"),
        AUTO("Auto");

        private final String label;

        Theme(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public enum FontSize {
        SMALL("Small"),
        MEDIUM("Medium"),
        LARGE("Large");

        private final String label;

        FontSize(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public enum Category {
        GENERAL("General", "⚙"),
        NOTIFICATIONS("Notifications", "♧"),
        APPEARANCE("Appearance", "◐"),
        ACCOUNT("Account", "♙"),
        PRIVACY_SECURITY("Privacy & Security", "◇");

        private final String label;
        private final String icon;

        Category(String label, String icon) {
            this.label = label;
            this.icon = icon;
        }

        public String label() {
            return label;
        }

        public String icon() {
            return icon;
        }
    }

    public record UserPreferences(
            String language,
            Theme theme,
            boolean notificationsEnabled,
            boolean showLearningTips,
            boolean studyTaskReminders,
            boolean scheduleReminders,
            boolean progressNotifications,
            FontSize fontSize,
            boolean boldText) {
        public UserPreferences(
                String language,
                Theme theme,
                boolean notificationsEnabled,
                boolean showLearningTips,
                boolean studyTaskReminders,
                boolean scheduleReminders,
                boolean progressNotifications) {
            this(
                    language,
                    theme,
                    notificationsEnabled,
                    showLearningTips,
                    studyTaskReminders,
                    scheduleReminders,
                    progressNotifications,
                    FontSize.MEDIUM,
                    false
            );
        }

        public UserPreferences {
            if (!SUPPORTED_LANGUAGES.contains(language)) {
                throw new IllegalArgumentException(
                        "Select a supported application language."
                );
            }
            Objects.requireNonNull(theme, "theme");
            Objects.requireNonNull(fontSize, "fontSize");
        }
    }

    public static boolean hasUnsavedChanges(
            UserPreferences current,
            UserPreferences saved) {
        return !Objects.requireNonNull(current, "current")
                .equals(Objects.requireNonNull(saved, "saved"));
    }
}
