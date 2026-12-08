package com.smartengineering.backend.auth;

public record VerifiedGmailIdentity(
        String subject,
        String email,
        String accessToken,
        String refreshToken,
        Long expiresInSeconds) {
}
