package com.smartengineering.backend.auth;

@FunctionalInterface
public interface GoogleIdentityVerifier {
    VerifiedGoogleIdentity verify(GoogleAuthorizationRequest request);
}
