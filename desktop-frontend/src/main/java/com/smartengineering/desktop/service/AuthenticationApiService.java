package com.smartengineering.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.AuthSession;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class AuthenticationApiService {

    private static final String BASE_URL = "http://localhost:8080/api/auth";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public AuthenticationApiService() {
        httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    public CompletableFuture<AuthSession> login(
            String email,
            String password) {
        return authenticate("/login", new LoginRequest(email, password));
    }

    public CompletableFuture<AuthSession> register(
            String name,
            String email,
            String password) {
        return authenticate(
                "/register",
                new RegisterRequest(name, email, password)
        );
    }

    public CompletableFuture<AuthSession> restoreSession(
            AuthSessionStore.StoredSession storedSession) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/session"))
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .header(
                        "Authorization",
                        "Bearer " + storedSession.accessToken()
                )
                .GET()
                .build();
        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    if (response.statusCode() == 401) {
                        throw new CompletionException(
                                new InvalidSessionException()
                        );
                    }
                    if (response.statusCode() != 200) {
                        throw new CompletionException(errorFor(response));
                    }
                    try {
                        JsonNode user = objectMapper.readTree(response.body());
                        return new AuthSession(
                                storedSession.accessToken(),
                                user.path("userId").asLong(),
                                user.path("name").asText(),
                                user.path("email").asText(),
                                user.path("role").asText(),
                                storedSession.expiresAt()
                        );
                    } catch (IOException | RuntimeException exception) {
                        throw new CompletionException(
                                new IOException(
                                        "The saved authentication response was invalid.",
                                        exception
                                )
                        );
                    }
                });
    }

    public CompletableFuture<Void> logout(AuthSession session) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/logout"))
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .header("Authorization", "Bearer " + session.accessToken())
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    if (response.statusCode() != 204
                            && response.statusCode() != 401) {
                        throw new CompletionException(
                                errorFor(response)
                        );
                    }
                    return null;
                });
    }

    private CompletableFuture<AuthSession> authenticate(
            String endpoint,
            Object requestBody) {
        String json;
        try {
            json = objectMapper.writeValueAsString(requestBody);
        } catch (IOException exception) {
            return CompletableFuture.failedFuture(exception);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + endpoint))
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    if (response.statusCode() < 200
                            || response.statusCode() >= 300) {
                        throw new CompletionException(errorFor(response));
                    }
                    try {
                        JsonNode body = objectMapper.readTree(response.body());
                        JsonNode user = body.path("user");
                        return new AuthSession(
                                body.path("accessToken").asText(),
                                user.path("userId").asLong(),
                                user.path("name").asText(),
                                user.path("email").asText(),
                                user.path("role").asText(),
                                Instant.parse(body.path("expiresAt").asText())
                        );
                    } catch (IOException | RuntimeException exception) {
                        throw new CompletionException(
                                new IOException(
                                        "The authentication response was invalid.",
                                        exception
                                )
                        );
                    }
                });
    }

    private IOException errorFor(HttpResponse<String> response) {
        try {
            JsonNode error = objectMapper.readTree(response.body());
            if (error.hasNonNull("detail")) {
                return new IOException(error.path("detail").asText());
            }
        } catch (IOException ignored) {
            // Use a safe status message if the server response is not JSON.
        }
        return new IOException(
                "Authentication failed (HTTP " + response.statusCode() + ")."
        );
    }

    private record LoginRequest(String email, String password) {
    }

    private record RegisterRequest(
            String name,
            String email,
            String password) {
    }

    public static final class InvalidSessionException extends IOException {

        private InvalidSessionException() {
            super("The saved session has expired or is no longer valid.");
        }
    }
}
