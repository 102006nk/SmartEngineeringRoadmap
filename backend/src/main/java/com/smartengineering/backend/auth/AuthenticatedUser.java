package com.smartengineering.backend.auth;

public record AuthenticatedUser(
        long userId,
        String name,
        String email,
        String role
) {
}
