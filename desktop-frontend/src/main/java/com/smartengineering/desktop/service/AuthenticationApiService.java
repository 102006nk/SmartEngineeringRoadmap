package com.smartengineering.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.AuthSession;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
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
    private final URI baseUri;
    private final Duration requestTimeout;

    public AuthenticationApiService() {
        this(
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .build(),
                defaultBaseUri(),
                REQUEST_TIMEOUT
        );
    }

    AuthenticationApiService(
            HttpClient httpClient,
            URI baseUri,
            Duration requestTimeout) {
        this.httpClient = java.util.Objects.requireNonNull(httpClient);
        this.baseUri = java.util.Objects.requireNonNull(baseUri);
        this.requestTimeout = java.util.Objects.requireNonNull(requestTimeout);
        objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    static URI baseUriFor(String apiUrl) {
        if (apiUrl == null || apiUrl.isBlank()) {
            return URI.create(BASE_URL);
        }

        String normalized = apiUrl.trim();
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        try {
            URI serverUri = new URI(normalized);
            if (!("http".equalsIgnoreCase(serverUri.getScheme())
                    || "https".equalsIgnoreCase(serverUri.getScheme()))
                    || serverUri.getHost() == null
                    || serverUri.getRawUserInfo() != null
                    || serverUri.getRawQuery() != null
                    || serverUri.getRawFragment() != null) {
                throw new IllegalArgumentException(
                        "ROADMAP_API_URL must be an HTTP(S) backend URL.");
            }
            return URI.create(normalized + "/api/auth");
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException(
                    "ROADMAP_API_URL must be a valid HTTP(S) backend URL.",
                    exception);
        }
    }

    private static URI defaultBaseUri() {
        return baseUriFor(System.getenv("ROADMAP_API_URL"));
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

    public CompletableFuture<String> requestPasswordReset(String email) {
        return passwordResetRequest(
                "/forgot-password",
                new ForgotPasswordRequest(email));
    }

    public CompletableFuture<String> resetPassword(
            String email,
            String code,
            String newPassword) {
        return passwordResetRequest(
                "/reset-password",
                new ResetPasswordRequest(email, code, newPassword));
    }

    public CompletableFuture<AuthSession> googleLogin(
            String code,
            String redirectUri,
            String codeVerifier,
            String nonce,
            String clientId) {
        return authenticate(
                "/google",
                new GoogleLoginRequest(
                        code, redirectUri, codeVerifier, nonce, clientId));
    }

    public CompletableFuture<AuthSession> githubLogin(
            String code,
            String redirectUri,
            String codeVerifier,
            String clientId) {
        return authenticate(
                "/github",
                new GitHubLoginRequest(
                        code, redirectUri, codeVerifier, clientId));
    }

    public CompletableFuture<AuthSession> restoreSession(
            AuthSessionStore.StoredSession storedSession) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(endpoint("/session"))
                .timeout(requestTimeout)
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
                                storedSession.expiresAt(),
                                user.hasNonNull("avatarUrl")
                                        ? user.path("avatarUrl").asText()
                                        : null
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
                .uri(endpoint("/logout"))
                .timeout(requestTimeout)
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

    public CompletableFuture<Void> disconnectGitHub(AuthSession session) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(endpoint("/github"))
                .timeout(requestTimeout)
                .header("Accept", "application/json")
                .header("Authorization", "Bearer " + session.accessToken())
                .DELETE()
                .build();
        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 204) {
                        throw new CompletionException(errorFor(response));
                    }
                    return null;
                });
    }

    public CompletableFuture<GitHubConnectionStatus> githubConnectionStatus(
            AuthSession session) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(endpoint("/github"))
                .timeout(requestTimeout)
                .header("Accept", "application/json")
                .header("Authorization", "Bearer " + session.accessToken())
                .GET()
                .build();
        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> parseGitHubConnectionStatus(response));
    }

    public CompletableFuture<GitHubConnectionStatus> connectGitHub(
            String code,
            String redirectUri,
            String codeVerifier,
            String clientId,
            AuthSession session) {
        HttpRequest request;
        try {
            request = HttpRequest.newBuilder()
                    .uri(endpoint("/github/connect"))
                    .timeout(requestTimeout)
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + session.accessToken())
                    .POST(HttpRequest.BodyPublishers.ofString(
                            objectMapper.writeValueAsString(
                                    new GitHubLoginRequest(
                                            code,
                                            redirectUri,
                                            codeVerifier,
                                            clientId))))
                    .build();
        } catch (IOException exception) {
            return CompletableFuture.failedFuture(exception);
        }
        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString())
                .thenApply(this::parseGitHubConnectionStatus);
    }

    private GitHubConnectionStatus parseGitHubConnectionStatus(
            HttpResponse<String> response) {
        if (response.statusCode() != 200) {
            throw new CompletionException(errorFor(response));
        }
        try {
            JsonNode result = objectMapper.readTree(response.body());
            return new GitHubConnectionStatus(
                    result.path("connected").asBoolean(),
                    result.hasNonNull("login")
                            ? result.path("login").asText()
                            : null,
                    result.hasNonNull("email")
                            ? result.path("email").asText()
                            : null);
        } catch (IOException | RuntimeException exception) {
            throw new CompletionException(new IOException(
                    "The GitHub connection response was invalid.",
                    exception));
        }
    }

    public CompletableFuture<GmailConnectionStatus> gmailConnectionStatus(
            AuthSession session) {
        return gmailRequest(session, "GET", null);
    }

    public CompletableFuture<GmailConnectionStatus> connectGmail(
            String code,
            String redirectUri,
            String codeVerifier,
            String nonce,
            String clientId,
            AuthSession session) {
        return gmailRequest(
                session,
                "POST",
                new GoogleLoginRequest(
                        code, redirectUri, codeVerifier, nonce, clientId));
    }

    public CompletableFuture<Void> disconnectGmail(AuthSession session) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(endpoint("/gmail"))
                .timeout(requestTimeout)
                .header("Accept", "application/json")
                .header("Authorization", "Bearer " + session.accessToken())
                .DELETE()
                .build();
        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 204) {
                        throw new CompletionException(errorFor(response));
                    }
                    return null;
                });
    }

    private CompletableFuture<GmailConnectionStatus> gmailRequest(
            AuthSession session,
            String method,
            Object body) {
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(endpoint("/gmail"))
                .timeout(requestTimeout)
                .header("Accept", "application/json")
                .header("Authorization", "Bearer " + session.accessToken());
        if (body == null && "GET".equals(method)) {
            request.GET();
        } else {
            try {
                request.header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                objectMapper.writeValueAsString(body)));
            } catch (IOException exception) {
                return CompletableFuture.failedFuture(exception);
            }
        }
        return httpClient.sendAsync(
                        request.build(),
                        HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        throw new CompletionException(errorFor(response));
                    }
                    try {
                        JsonNode result = objectMapper.readTree(response.body());
                        return new GmailConnectionStatus(
                                result.path("connected").asBoolean(),
                                result.hasNonNull("email")
                                        ? result.path("email").asText()
                                        : null);
                    } catch (IOException | RuntimeException exception) {
                        throw new CompletionException(new IOException(
                                "The Gmail connection response was invalid.",
                                exception));
                    }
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
                .uri(endpoint(endpoint))
                .timeout(requestTimeout)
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
                        throw new CompletionException(
                                errorFor(response, endpoint));
                    }

                    try {
                        JsonNode body = objectMapper.readTree(response.body());
                        JsonNode user = body.path("user");
                        String accessToken =
                                body.path("accessToken").asText();
                        String tokenType = body.path("tokenType").asText();
                        long userId = user.path("userId").asLong();
                        String name = user.path("name").asText();
                        String email = user.path("email").asText();
                        String role = user.path("role").asText();
                        Instant expiresAt =
                                Instant.parse(body.path("expiresAt").asText());
                        if (!"Bearer".equalsIgnoreCase(tokenType)
                                || accessToken.isBlank()
                                || userId <= 0
                                || name.isBlank()
                                || email.isBlank()
                                || role.isBlank()
                                || !expiresAt.isAfter(Instant.now())) {
                            throw new IOException(
                                    "The authentication service returned an invalid session.");
                        }
                        return new AuthSession(
                                accessToken,
                                userId,
                                name,
                                email,
                                role,
                                expiresAt,
                                user.hasNonNull("avatarUrl")
                                        ? user.path("avatarUrl").asText()
                                        : null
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

    private CompletableFuture<String> passwordResetRequest(
            String path,
            Object requestBody) {
        String json;
        try {
            json = objectMapper.writeValueAsString(requestBody);
        } catch (IOException exception) {
            return CompletableFuture.failedFuture(exception);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(endpoint(path))
                .timeout(requestTimeout)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        throw new CompletionException(errorFor(response));
                    }
                    try {
                        String message = objectMapper.readTree(response.body())
                                .path("message")
                                .asText();
                        if (message.isBlank()) {
                            throw new IOException(
                                    "The password reset response was invalid.");
                        }
                        return message;
                    } catch (IOException | RuntimeException exception) {
                        throw new CompletionException(new IOException(
                                "The password reset response was invalid.",
                                exception));
                    }
                });
    }

    private URI endpoint(String path) {
        return URI.create(baseUri.toString() + path);
    }

    private IOException errorFor(HttpResponse<String> response) {
        if (response.statusCode() == 503
                || response.statusCode() == 502
                || response.statusCode() == 504) {
            return new BackendUnavailableException(
                    serviceUnavailableMessage(response.body()));
        }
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

    private IOException errorFor(
            HttpResponse<String> response,
            String authenticationPath) {
        IOException error = errorFor(response);
        if (response.statusCode() == 401
                && error.getMessage().equals(
                        "Authentication failed (HTTP 401).")) {
            if ("/google".equals(authenticationPath)) {
                return new IOException(
                        "Google sign-in failed: the backend rejected the "
                                + "authorization response (HTTP 401). Check the "
                                + "backend's Google OAuth diagnostics.");
            }
            if ("/github".equals(authenticationPath)) {
                return new IOException(
                        "GitHub sign-in failed: the backend rejected the "
                                + "authorization response (HTTP 401). Check the "
                                + "backend's GitHub OAuth diagnostics.");
            }
        }
        return error;
    }

    private String serviceUnavailableMessage(String body) {
        String detail = null;
        try {
            JsonNode error = objectMapper.readTree(body);
            if (error.hasNonNull("detail")) {
                detail = error.path("detail").asText();
            } else if (error.hasNonNull("message")) {
                detail = error.path("message").asText();
            }
        } catch (IOException ignored) {
            // Return a safe generic message for non-JSON backend errors.
        }
        if (detail != null
                && (detail.startsWith("Google OAuth ")
                || detail.startsWith("GitHub OAuth ")
                || detail.startsWith("Google Gmail authorization ")
                || "Email service is not configured".equals(detail))) {
            return detail;
        }
        return "Pathfinder's authentication service is unavailable. "
                + "Check that the backend and database are running.";
    }

    private record LoginRequest(String email, String password) {
    }

    private record RegisterRequest(
            String name,
            String email,
            String password) {
    }

    private record ForgotPasswordRequest(String email) {
    }

    private record ResetPasswordRequest(
            String email,
            String code,
            String newPassword) {
    }

    private record GoogleLoginRequest(
            String code,
            String redirectUri,
            String codeVerifier,
            String nonce,
            String clientId) {
    }

    private record GitHubLoginRequest(
            String code,
            String redirectUri,
            String codeVerifier,
            String clientId) {
    }

    public record GmailConnectionStatus(boolean connected, String email) {
    }

    public record GitHubConnectionStatus(
            boolean connected,
            String login,
            String email) {
    }

    public static final class InvalidSessionException extends IOException {

        private InvalidSessionException() {
            super("The saved session has expired or is no longer valid.");
        }
    }

    public static final class BackendUnavailableException extends IOException {
        public BackendUnavailableException(String message) {
            super(message);
        }
    }
}
