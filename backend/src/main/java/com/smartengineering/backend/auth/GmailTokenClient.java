package com.smartengineering.backend.auth;

public interface GmailTokenClient {
    GmailRefreshedToken refresh(String refreshToken);

    void revoke(String token);
}
