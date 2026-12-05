package com.roadmap.security;

public record AuthenticatedUserPrincipal(int userId, String email, String role) {
}
