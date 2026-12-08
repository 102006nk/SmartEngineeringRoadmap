package com.smartengineering.backend.auth;

public interface GmailIdentityVerifier {
    VerifiedGmailIdentity verifyGmail(GoogleAuthorizationRequest request);
}
