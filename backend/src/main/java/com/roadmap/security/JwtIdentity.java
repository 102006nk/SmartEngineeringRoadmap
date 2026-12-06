package com.roadmap.security;

public record JwtIdentity(int userId, String email, String role) {
}
