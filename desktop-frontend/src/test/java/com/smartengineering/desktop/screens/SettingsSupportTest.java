package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.screens.SettingsSupport.Category;
import com.smartengineering.desktop.screens.SettingsSupport.FontSize;
import com.smartengineering.desktop.screens.SettingsSupport.Theme;
import com.smartengineering.desktop.screens.SettingsSupport.UserPreferences;
import com.smartengineering.desktop.service.ThemeSupport;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsSupportTest {

    @Test
    void defaultsUseOnlySupportedLanguageAndLightTheme() {
        UserPreferences defaults = SettingsSupport.defaults();

        assertEquals("English", defaults.language());
        assertEquals(Theme.LIGHT, defaults.theme());
        assertEquals(FontSize.MEDIUM, defaults.fontSize());
        assertFalse(defaults.boldText());
        assertEquals(
                List.of("English", "Kannada"),
                SettingsSupport.SUPPORTED_LANGUAGES
        );
    }

    @Test
    void categoriesAndThemeOptionsExposeSupportedValues() {
        assertEquals(
                List.of(
                        "General",
                        "Notifications",
                        "Appearance",
                        "Account",
                        "Privacy & Security"
                ),
                Arrays.stream(Category.values())
                        .map(Category::label)
                        .toList()
        );
        assertEquals(
                List.of("Light", "Dark", "Auto"),
                Arrays.stream(Theme.values()).map(Theme::label).toList()
        );
        assertEquals(
                List.of("Small", "Medium", "Large"),
                Arrays.stream(FontSize.values()).map(FontSize::label).toList()
        );
    }

    @Test
    void rejectsUnsupportedLanguageAndResolvesAutoToLightFallback() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new UserPreferences(
                        "Unsupported",
                        Theme.LIGHT,
                        true,
                        true,
                        true,
                        true,
                        false
                )
        );
        assertEquals(Theme.LIGHT, ThemeSupport.effectiveTheme(Theme.AUTO));
        assertEquals(Theme.DARK, ThemeSupport.effectiveTheme(Theme.DARK));
    }

    @Test
    void accessibilityPreferenceChangesAreDetectedAsUnsaved() {
        UserPreferences defaults = SettingsSupport.defaults();
        UserPreferences changed = new UserPreferences(
                "Kannada",
                Theme.LIGHT,
                defaults.notificationsEnabled(),
                defaults.showLearningTips(),
                defaults.studyTaskReminders(),
                defaults.scheduleReminders(),
                defaults.progressNotifications(),
                FontSize.LARGE,
                true
        );

        assertFalse(SettingsSupport.hasUnsavedChanges(
                defaults,
                defaults
        ));
        assertTrue(SettingsSupport.hasUnsavedChanges(
                changed,
                defaults
        ));
    }
}
