package com.roadmap.api.auth;

public record AuthResponse(
        String token,
        int userId,
        String name,
        String email,
        String role) {
}
