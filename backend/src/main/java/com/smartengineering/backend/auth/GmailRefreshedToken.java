package com.smartengineering.backend.auth;

public record GmailRefreshedToken(
        String accessToken,
        String refreshToken,
        long expiresInSeconds) {
    public GmailRefreshedToken(String accessToken, long expiresInSeconds) {
        this(accessToken, null, expiresInSeconds);
    }
}
