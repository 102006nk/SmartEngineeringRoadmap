package com.smartengineering.roadmap.api;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

public final class AuthApiClient {
    private final BackendHttpClient httpClient;

    public AuthApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public CompletableFuture<AuthResponse> login(
            String email, String password) {

        return httpClient.postJson(
                "/api/auth/login",
                Map.of("email", email, "password", password),
                AuthResponse.class
        ).thenApply(response -> {
            if (response == null || response.token() == null
                    || response.token().isBlank()) {
                throw new BackendApiException(
                        "Login succeeded but the backend did not return a JWT token",
                        new IllegalStateException("Missing JWT token"));
            }

            httpClient.setBearerToken(response.token());

            return response;
        });
    }

    public CompletableFuture<AuthResponse> register(
            String name, String email, String password) {

        return httpClient.postJson(
                "/api/auth/register",
                Map.of(
                        "name", name,
                        "email", email,
                        "password", password
                ),
                AuthResponse.class
        ).thenApply(response -> {
            if (response == null || response.token() == null
                    || response.token().isBlank()) {
                throw new BackendApiException(
                        "Registration succeeded but the backend did not return a JWT token",
                        new IllegalStateException("Missing JWT token"));
            }
            httpClient.setBearerToken(response.token());
            return response;
        });
    }
}