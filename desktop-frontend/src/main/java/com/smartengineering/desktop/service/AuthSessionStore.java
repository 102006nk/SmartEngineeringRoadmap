package com.smartengineering.desktop.service;

import com.smartengineering.desktop.model.AuthSession;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

public final class AuthSessionStore {

    private static final String ACCESS_TOKEN_KEY = "accessToken";
    private static final String EXPIRES_AT_KEY = "expiresAt";

    private final Preferences preferences;

    public AuthSessionStore() {
        this(Preferences.userNodeForPackage(AuthSessionStore.class));
    }

    AuthSessionStore(Preferences preferences) {
        this.preferences = preferences;
    }

    public Optional<StoredSession> load() {
        String accessToken = preferences.get(ACCESS_TOKEN_KEY, null);
        String expiresAt = preferences.get(EXPIRES_AT_KEY, null);
        if (accessToken == null && expiresAt == null) {
            return Optional.empty();
        }
        if (accessToken == null || expiresAt == null) {
            clear();
            return Optional.empty();
        }

        try {
            Instant expiration = Instant.parse(expiresAt);
            return Optional.of(new StoredSession(accessToken, expiration));
        } catch (DateTimeParseException | IllegalArgumentException exception) {
            clear();
            return Optional.empty();
        }
    }

    public void save(AuthSession session) {
        preferences.put(ACCESS_TOKEN_KEY, session.accessToken());
        preferences.put(EXPIRES_AT_KEY, session.expiresAt().toString());
        flush();
    }

    public void clear() {
        preferences.remove(ACCESS_TOKEN_KEY);
        preferences.remove(EXPIRES_AT_KEY);
        flush();
    }

    private void flush() {
        try {
            preferences.flush();
        } catch (BackingStoreException exception) {
            throw new IllegalStateException(
                    "The saved sign-in session could not be updated.",
                    exception
            );
        }
    }

    public record StoredSession(String accessToken, Instant expiresAt) {
        public StoredSession {
            if (accessToken == null || accessToken.isBlank()) {
                throw new IllegalArgumentException(
                        "A saved access token is required."
                );
            }
            if (expiresAt == null) {
                throw new IllegalArgumentException(
                        "A saved session expiration is required."
                );
            }
        }
    }
}
