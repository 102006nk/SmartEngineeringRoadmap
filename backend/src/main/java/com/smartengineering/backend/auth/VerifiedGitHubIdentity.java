package com.smartengineering.backend.auth;

public record VerifiedGitHubIdentity(
        String subject,
        String login,
        String name,
        String email,
        String avatarUrl,
        String accessToken) {
    public VerifiedGitHubIdentity(
            String subject,
            String login,
            String name,
            String email,
            String avatarUrl) {
        this(subject, login, name, email, avatarUrl, null);
    }
}
