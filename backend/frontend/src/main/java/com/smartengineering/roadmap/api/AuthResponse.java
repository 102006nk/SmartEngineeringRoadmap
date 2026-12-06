package com.smartengineering.roadmap.api;

public record AuthResponse(
        String token,
        int userId,
        String name,
        String email,
        String role) {
}
