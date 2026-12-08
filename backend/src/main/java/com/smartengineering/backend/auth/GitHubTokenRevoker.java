package com.smartengineering.backend.auth;

public interface GitHubTokenRevoker {
    void revoke(String accessToken);
}
