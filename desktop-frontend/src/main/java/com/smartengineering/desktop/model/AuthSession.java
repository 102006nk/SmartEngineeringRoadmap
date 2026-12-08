package com.smartengineering.desktop.model;

import java.time.Instant;

public record AuthSession(
        String accessToken,
        long userId,
        String name,
        String email,
        String role,
        Instant expiresAt,
        String avatarUrl
) {
    public AuthSession(
            String accessToken,
            long userId,
            String name,
            String email,
            String role,
            Instant expiresAt) {
        this(accessToken, userId, name, email, role, expiresAt, null);
    }

    public AuthSession {
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalArgumentException("An access token is required.");
        }
        if (userId <= 0) {
            throw new IllegalArgumentException("A valid user ID is required.");
        }
        if (expiresAt == null) {
            throw new IllegalArgumentException("A session expiration is required.");
        }
    }

    @Override
    public String toString() {
        return "AuthSession[userId=" + userId +
                ", email=" + email +
                ", accessToken=[REDACTED]]";
    }
}
