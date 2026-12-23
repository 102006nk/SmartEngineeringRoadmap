package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.screens.SettingsLocalization.Key;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SettingsLocalizationTest {

    @Test
    void translatesSettingsLabelsToKannada() {
        assertEquals(
                "ಸೆಟ್ಟಿಂಗ್‌ಗಳು",
                SettingsLocalization.text(Key.PAGE_TITLE, "Kannada")
        );
        assertEquals(
                "ಕತ್ತಲೆ",
                SettingsLocalization.text(Key.THEME_DARK, "Kannada")
        );
        assertEquals(
                "ಅಕ್ಷರದ ಗಾತ್ರ",
                SettingsLocalization.text(Key.FONT_SIZE, "Kannada")
        );
    }

    @Test
    void fallsBackToEnglishWhenTranslationIsMissing() {
        assertEquals(
                "Settings",
                SettingsLocalization.text(Key.PAGE_TITLE, Map.of())
        );
    }
}
