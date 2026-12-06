package com.smartengineering.desktop.service;

import com.smartengineering.desktop.model.AuthSession;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthSessionStoreTest {

    private Preferences preferences;
    private AuthSessionStore store;

    @BeforeEach
    void setUp() {
        preferences = Preferences.userRoot().node(
                "smart-engineering-roadmap-test-" + UUID.randomUUID()
        );
        store = new AuthSessionStore(preferences);
    }

    @AfterEach
    void tearDown() throws BackingStoreException {
        Preferences root = preferences.parent();
        preferences.removeNode();
        root.flush();
    }

    @Test
    void savesOnlyTheShortLivedTokenAndRestoresItUntilLogout() {
        Instant expiresAt = Instant.now().plusSeconds(600);
        store.save(new AuthSession(
                "opaque-test-token",
                17,
                "Test User",
                "test@example.invalid",
                "STUDENT",
                expiresAt
        ));

        AuthSessionStore.StoredSession restored = store.load().orElseThrow();
        assertEquals("opaque-test-token", restored.accessToken());
        assertEquals(expiresAt, restored.expiresAt());
        assertNull(preferences.get("password", null));

        store.clear();
        assertTrue(store.load().isEmpty());
        assertNull(preferences.get("accessToken", null));
    }

    @Test
    void clearsMalformedSavedSessionInsteadOfRestoringIt() {
        preferences.put("accessToken", "invalid-test-token");
        preferences.put("expiresAt", "not-an-instant");

        assertTrue(store.load().isEmpty());
        assertNull(preferences.get("accessToken", null));
    }
}
