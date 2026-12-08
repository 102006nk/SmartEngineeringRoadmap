package com.smartengineering.backend.auth.dto;

import java.time.Instant;

public record AuthResponse(
        String accessToken,
        String tokenType,
        Instant expiresAt,
        UserProfile user
) {
    public record UserProfile(
            long userId,
            String name,
            String email,
            String role,
            String avatarUrl
    ) {
        public UserProfile(
                long userId,
                String name,
                String email,
                String role) {
            this(userId, name, email, role, null);
        }
    }
}
