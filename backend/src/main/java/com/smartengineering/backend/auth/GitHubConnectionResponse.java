package com.smartengineering.backend.auth;

public record GitHubConnectionResponse(
        boolean connected,
        String login,
        String email) {
    public static GitHubConnectionResponse disconnected() {
        return new GitHubConnectionResponse(false, null, null);
    }
}
