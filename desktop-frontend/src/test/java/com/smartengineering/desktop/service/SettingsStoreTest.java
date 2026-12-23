package com.smartengineering.desktop.service;

import com.smartengineering.desktop.screens.SettingsSupport;
import com.smartengineering.desktop.screens.SettingsSupport.FontSize;
import com.smartengineering.desktop.screens.SettingsSupport.Theme;
import com.smartengineering.desktop.screens.SettingsSupport.UserPreferences;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SettingsStoreTest {

    private Preferences testRoot;
    private Preferences testNode;
    private String testNodeName;
    private SettingsStore store;

    @BeforeEach
    void setUp() {
        testRoot = Preferences.userRoot().node(
                "smart-engineering-roadmap-tests/" + UUID.randomUUID()
        );
        testNodeName = "store";
        testNode = testRoot.node(testNodeName);
        store = new SettingsStore(testNode);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (testRoot.nodeExists(testNodeName)) {
            testRoot.node(testNodeName).removeNode();
        }
        if (testRoot.nodeExists("")) {
            testRoot.removeNode();
            Preferences.userRoot().flush();
        }
    }

    @Test
    void missingValuesUseDocumentedDefaults() {
        assertEquals(SettingsSupport.defaults(), store.load());
    }

    @Test
    void preferencesPersistAndRemainScopedToTheirNode() throws Exception {
        UserPreferences saved = new UserPreferences(
                "Kannada",
                Theme.DARK,
                false,
                false,
                false,
                true,
                true,
                FontSize.LARGE,
                true
        );
        store.save(saved);

        assertEquals(saved, store.load());
        SettingsStore otherUserStore =
                new SettingsStore(testRoot.node("other-user"));
        UserPreferences otherUserPreferences = new UserPreferences(
                "English",
                Theme.LIGHT,
                true,
                false,
                false,
                false,
                false,
                FontSize.SMALL,
                false
        );
        otherUserStore.save(otherUserPreferences);
        assertEquals(
                otherUserPreferences,
                otherUserStore.load()
        );
        assertEquals(saved, store.load());
    }

    @Test
    void removedStorageReportsAnErrorInsteadOfSilentlyUsingDefaults()
            throws Exception {
        testNode.removeNode();

        assertThrows(IllegalStateException.class, store::load);
    }
}
