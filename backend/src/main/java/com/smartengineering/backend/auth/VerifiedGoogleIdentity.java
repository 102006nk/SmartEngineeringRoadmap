package com.smartengineering.backend.auth;

public record VerifiedGoogleIdentity(
        String subject,
        String email,
        String name,
        boolean emailVerified,
        String hostedDomain,
        String picture) {
    public VerifiedGoogleIdentity(
            String subject,
            String email,
            String name,
            boolean emailVerified,
            String hostedDomain) {
        this(subject, email, name, emailVerified, hostedDomain, null);
    }
}
