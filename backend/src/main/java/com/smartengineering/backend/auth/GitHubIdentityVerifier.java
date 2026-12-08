package com.smartengineering.backend.auth;

@FunctionalInterface
public interface GitHubIdentityVerifier {
    VerifiedGitHubIdentity verify(GitHubAuthorizationRequest request);
}
