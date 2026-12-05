package com.roadmap.api;

import com.roadmap.model.User;
import com.roadmap.util.SessionManager;

public class AuthApiClient {
    private final BackendHttpClient backendHttpClient;

    public AuthApiClient() {
        this(new BackendHttpClient());
    }

    public AuthApiClient(BackendHttpClient backendHttpClient) {
        this.backendHttpClient = backendHttpClient;
    }

    public AuthResponse register(String name, String email, String password) {
        return backendHttpClient.post("/api/auth/register",
                new RegisterRequest(name, email, password), AuthResponse.class);
    }

    public AuthResponse login(String email, String password) {
        AuthResponse response = backendHttpClient.post("/api/auth/login",
                new LoginRequest(email, password), AuthResponse.class);
        SessionManager.setCurrentUser(new User(
                response.userId(),
                response.name(),
                response.email(),
                null,
                response.role()));
        SessionManager.setAuthToken(response.token());
        return response;
    }

    private record LoginRequest(String email, String password) {
    }

    private record RegisterRequest(String name, String email, String password) {
    }
}
