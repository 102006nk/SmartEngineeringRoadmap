package com.smartengineering.desktop.service;

import com.smartengineering.desktop.screens.SettingsSupport;
import com.smartengineering.desktop.screens.SettingsSupport.FontSize;
import com.smartengineering.desktop.screens.SettingsSupport.Theme;
import com.smartengineering.desktop.screens.SettingsSupport.UserPreferences;

import java.util.Objects;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

public final class SettingsStore {

    private static final String USERS_NODE = "users";
    private static final String LANGUAGE_KEY = "language";
    private static final String THEME_KEY = "theme";
    private static final String NOTIFICATIONS_ENABLED_KEY =
            "notificationsEnabled";
    private static final String LEARNING_TIPS_KEY = "showLearningTips";
    private static final String TASK_REMINDERS_KEY = "studyTaskReminders";
    private static final String SCHEDULE_REMINDERS_KEY = "scheduleReminders";
    private static final String PROGRESS_NOTIFICATIONS_KEY =
            "progressNotifications";
    private static final String FONT_SIZE_KEY = "fontSize";
    private static final String BOLD_TEXT_KEY = "boldText";

    private final Preferences preferences;

    public static SettingsStore forUser(long userId) {
        if (userId <= 0) {
            throw new IllegalArgumentException(
                    "A valid user ID is required for settings."
            );
        }
        Preferences users = Preferences.userNodeForPackage(SettingsStore.class)
                .node(USERS_NODE);
        return new SettingsStore(users.node(Long.toString(userId)));
    }

    public SettingsStore(Preferences preferences) {
        this.preferences = Objects.requireNonNull(
                preferences,
                "preferences"
        );
    }

    public UserPreferences load() {
        UserPreferences defaults = SettingsSupport.defaults();
        String themeName = preferences.get(
                THEME_KEY,
                defaults.theme().name()
        );
        Theme theme;
        try {
            theme = Theme.valueOf(themeName);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "Saved theme preference is not supported.",
                    exception
            );
        }

        String language = preferences.get(
                LANGUAGE_KEY,
                defaults.language()
        );
        String fontSizeName = preferences.get(
                FONT_SIZE_KEY,
                defaults.fontSize().name()
        );
        FontSize fontSize;
        try {
            fontSize = FontSize.valueOf(fontSizeName);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "Saved font size preference is not supported.",
                    exception
            );
        }
        try {
            return new UserPreferences(
                    language,
                    theme,
                    preferences.getBoolean(
                            NOTIFICATIONS_ENABLED_KEY,
                            defaults.notificationsEnabled()
                    ),
                    preferences.getBoolean(
                            LEARNING_TIPS_KEY,
                            defaults.showLearningTips()
                    ),
                    preferences.getBoolean(
                            TASK_REMINDERS_KEY,
                            defaults.studyTaskReminders()
                    ),
                    preferences.getBoolean(
                            SCHEDULE_REMINDERS_KEY,
                            defaults.scheduleReminders()
                    ),
                    preferences.getBoolean(
                            PROGRESS_NOTIFICATIONS_KEY,
                            defaults.progressNotifications()
                    ),
                    fontSize,
                    preferences.getBoolean(
                            BOLD_TEXT_KEY,
                            defaults.boldText()
                    )
            );
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "Saved language preference is not supported.",
                    exception
            );
        }
    }

    public void save(UserPreferences settings)
            throws BackingStoreException {
        Objects.requireNonNull(settings, "settings");
        preferences.put(LANGUAGE_KEY, settings.language());
        preferences.put(THEME_KEY, settings.theme().name());
        preferences.putBoolean(
                NOTIFICATIONS_ENABLED_KEY,
                settings.notificationsEnabled()
        );
        preferences.putBoolean(
                LEARNING_TIPS_KEY,
                settings.showLearningTips()
        );
        preferences.putBoolean(
                TASK_REMINDERS_KEY,
                settings.studyTaskReminders()
        );
        preferences.putBoolean(
                SCHEDULE_REMINDERS_KEY,
                settings.scheduleReminders()
        );
        preferences.putBoolean(
                PROGRESS_NOTIFICATIONS_KEY,
                settings.progressNotifications()
        );
        preferences.put(FONT_SIZE_KEY, settings.fontSize().name());
        preferences.putBoolean(BOLD_TEXT_KEY, settings.boldText());
        preferences.flush();
    }
}
