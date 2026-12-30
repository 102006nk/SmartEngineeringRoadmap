package com.smartengineering.desktop.service;

import com.smartengineering.desktop.model.AuthSession;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthenticationApiServiceTest {

    private static final String TOKEN = "opaque-session-token";
    private static final Instant EXPIRATION =
            Instant.parse("2030-01-01T00:00:00Z");

    private HttpServer server;
    private AuthenticationApiService service;
    private final AtomicReference<String> requestPath =
            new AtomicReference<>();
    private final AtomicReference<String> requestMethod =
            new AtomicReference<>();
    private final AtomicReference<String> requestBody =
            new AtomicReference<>();
    private final AtomicReference<String> authorization =
            new AtomicReference<>();
    private final AtomicReference<Integer> responseStatus =
            new AtomicReference<>(200);
    private final AtomicReference<String> responseBody =
            new AtomicReference<>("""
                    {"message":"internal database diagnostic details"}
                    """);
    private final AtomicReference<String> authenticationResponseBody =
            new AtomicReference<>();

    @Test
    void identifiesWrappedInvalidSessionErrorsForScreenNavigation() {
        assertTrue(AuthenticationApiService.isInvalidSessionError(
                new java.util.concurrent.CompletionException(
                        new AuthenticationApiService.InvalidSessionException()
                )
        ));
        assertFalse(AuthenticationApiService.isInvalidSessionError(
                new IOException("Backend unavailable")
        ));
    }

    @BeforeEach
    void setUp() throws IOException {
        authenticationResponseBody.set("""
                {"accessToken":"%s","tokenType":"Bearer",
                 "expiresAt":"%s",
                 "user":{"userId":41,"name":"Ada Student",
                 "email":"ada@example.invalid","role":"STUDENT",
                 "avatarUrl":"https://lh3.googleusercontent.com/avatar"}}
                """.formatted(TOKEN, EXPIRATION));
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            requestPath.set(exchange.getRequestURI().getPath());
            requestMethod.set(exchange.getRequestMethod());
            requestBody.set(new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            ));
            authorization.set(
                    exchange.getRequestHeaders().getFirst("Authorization")
            );
            String path = exchange.getRequestURI().getPath();
            if (responseStatus.get() != 200) {
                respond(exchange, responseStatus.get(), responseBody.get());
            } else if ("/api/auth/session".equals(path)) {
                respond(exchange, 200, """
                        {"userId":41,"name":"Ada Student",
                         "email":"ada@example.invalid","role":"STUDENT",
                         "avatarUrl":"https://lh3.googleusercontent.com/avatar"}
                        """);
            } else if ("/api/auth/logout".equals(path)) {
                respond(exchange, 204, "");
            } else if ("/api/auth/gmail".equals(path)
                    && "GET".equals(exchange.getRequestMethod())) {
                respond(exchange, 200, """
                        {"connected":true,"email":"mail@example.test"}
                        """);
            } else if ("/api/auth/gmail".equals(path)
                    && "DELETE".equals(exchange.getRequestMethod())) {
                respond(exchange, 204, "");
            } else if ("/api/auth/gmail".equals(path)) {
                respond(exchange, 200, """
                        {"connected":true,"email":"mail@example.test"}
                        """);
            } else if ("/api/auth/forgot-password".equals(path)
                    || "/api/auth/reset-password".equals(path)) {
                respond(exchange, 200, responseBody.get());
            } else {
                respond(exchange, 200, authenticationResponseBody.get());
            }
        });
        server.start();
        URI baseUri = URI.create(
                "http://localhost:" + server.getAddress().getPort() +
                        "/api/auth"
        );
        service = new AuthenticationApiService(
                HttpClient.newHttpClient(),
                baseUri,
                Duration.ofSeconds(5)
        );
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void loginAndRegistrationUseProductionAuthContract() {
        AuthSession login = service.login(
                "ada@example.invalid",
                "a-secret-password"
        ).join();

        assertEquals("/api/auth/login", requestPath.get());
        assertEquals("POST", requestMethod.get());
        assertTrue(requestBody.get().contains("\"email\":\"ada@example.invalid\""));
        assertTrue(requestBody.get().contains("\"password\":\"a-secret-password\""));
        assertEquals(TOKEN, login.accessToken());
        assertEquals(41, login.userId());
        assertEquals("STUDENT", login.role());
        assertEquals(EXPIRATION, login.expiresAt());

        AuthSession registered = service.register(
                "Ada Student",
                "ada@example.invalid",
                "a-secret-password"
        ).join();
        assertEquals("/api/auth/register", requestPath.get());
        assertTrue(requestBody.get().contains("\"name\":\"Ada Student\""));
        assertEquals(41, registered.userId());
    }

    @Test
    void passwordResetRequestsUseThePublicAuthEndpoints() {
        responseBody.set("""
                {"message":"If that email is registered, a reset code was sent"}
                """);
        assertEquals(
                "If that email is registered, a reset code was sent",
                service.requestPasswordReset("ada@example.invalid").join());
        assertEquals("/api/auth/forgot-password", requestPath.get());
        assertEquals("POST", requestMethod.get());
        assertTrue(requestBody.get().contains("\"email\":\"ada@example.invalid\""));
        assertNull(authorization.get());

        responseBody.set("""
                {"message":"Password updated. Please log in."}
                """);
        assertEquals(
                "Password updated. Please log in.",
                service.resetPassword(
                        "ada@example.invalid",
                        "123456",
                        "Changed!Password2026").join());
        assertEquals("/api/auth/reset-password", requestPath.get());
        assertEquals("POST", requestMethod.get());
        assertTrue(requestBody.get().contains("\"code\":\"123456\""));
        assertTrue(requestBody.get().contains(
                "\"newPassword\":\"Changed!Password2026\""));
        assertNull(authorization.get());
    }

    @Test
    void googleLoginSendsAuthorizationCodeToExistingAuthApi() {
        AuthSession session = service.googleLogin(
                "temporary-code",
                "http://127.0.0.1:49152/oauth2/callback",
                "a".repeat(43),
                "one-time-nonce",
                "123456789-testclient.apps.googleusercontent.com"
        ).join();

        assertEquals("/api/auth/google", requestPath.get());
        assertEquals("POST", requestMethod.get());
        assertTrue(requestBody.get().contains("\"code\":\"temporary-code\""));
        assertTrue(requestBody.get().contains("\"codeVerifier\":\""
                + "a".repeat(43) + "\""));
        assertTrue(requestBody.get().contains("\"nonce\":\"one-time-nonce\""));
        assertTrue(requestBody.get().contains(
                "\"clientId\":\"123456789-testclient.apps.googleusercontent.com\""));
        assertFalse(requestBody.get().contains("clientSecret"));
        assertEquals(TOKEN, session.accessToken());
        assertEquals(41, session.userId());
        assertEquals(
                "https://lh3.googleusercontent.com/avatar",
                session.avatarUrl());
    }

    @Test
    void usesConfiguredBackendUrlForAuthenticationApi() {
        assertEquals(
                URI.create("https://api.example.test/api/auth"),
                AuthenticationApiService.baseUriFor("https://api.example.test/"));
        assertEquals(
                URI.create("http://localhost:8080/api/auth"),
                AuthenticationApiService.baseUriFor(null));
    }

    @Test
    void reportsWhenAuthenticationBackendIsUnavailable() {
        server.stop(0);

        var exception = assertThrows(
                java.util.concurrent.CompletionException.class,
                () -> service.googleLogin(
                        "temporary-code",
                        "http://127.0.0.1:49152/oauth2/callback",
                        "a".repeat(43),
                        "one-time-nonce",
                        "123456789-testclient.apps.googleusercontent.com").join());

        assertTrue(exception.getCause() instanceof IOException);
    }

    @Test
    void mapsServiceUnavailableToSafeActionableMessage() {
        responseStatus.set(503);

        var exception = assertThrows(
                java.util.concurrent.CompletionException.class,
                () -> service.login("ada@example.invalid", "password").join());

        assertTrue(exception.getCause()
                instanceof AuthenticationApiService.BackendUnavailableException);
        assertEquals(
                "Pathfinder's authentication service is unavailable. "
                        + "Check that the backend and database are running.",
                exception.getCause().getMessage());
        assertFalse(exception.getCause().getMessage()
                .contains("internal database diagnostic details"));
    }

    @Test
    void preservesSafeOAuthConfigurationMessageForServiceUnavailable() {
        responseStatus.set(503);
        responseBody.set("""
                {"message":"Google OAuth client ID is missing or malformed."}
                """);

        var exception = assertThrows(
                java.util.concurrent.CompletionException.class,
                () -> service.googleLogin(
                        "temporary-code",
                        "http://127.0.0.1:49152/oauth2/callback",
                        "a".repeat(43),
                        "one-time-nonce",
                        "123456789-testclient.apps.googleusercontent.com").join());

        assertTrue(exception.getCause()
                instanceof AuthenticationApiService.BackendUnavailableException);
        assertEquals(
                "Google OAuth client ID is missing or malformed.",
                exception.getCause().getMessage());
    }

    @Test
    void preservesThePasswordResetMailConfigurationError() {
        responseStatus.set(503);
        responseBody.set("""
                {"detail":"Email service is not configured"}
                """);

        var exception = assertThrows(
                java.util.concurrent.CompletionException.class,
                () -> service.requestPasswordReset("ada@example.invalid")
                        .join());

        assertTrue(exception.getCause()
                instanceof AuthenticationApiService.BackendUnavailableException);
        assertEquals(
                "Email service is not configured",
                exception.getCause().getMessage());
    }

    @Test
    void showsTheBackendGoogleVerificationReasonForUnauthorizedExchange() {
        responseStatus.set(401);
        responseBody.set("""
                {"detail":"Google authorization-code exchange was rejected by Google (HTTP 400)."}
                """);

        var exception = assertThrows(
                java.util.concurrent.CompletionException.class,
                () -> service.googleLogin(
                        "temporary-code",
                        "http://127.0.0.1:49152/oauth2/callback",
                        "a".repeat(43),
                        "one-time-nonce",
                        "123456789-testclient.apps.googleusercontent.com").join());

        assertEquals(
                "Google authorization-code exchange was rejected by Google (HTTP 400).",
                exception.getCause().getMessage());
    }

    @Test
    void rejectsExpiredOrIncompleteApplicationSessions() {
        authenticationResponseBody.set("""
                {"accessToken":"opaque-session-token","tokenType":"Bearer",
                 "expiresAt":"2000-01-01T00:00:00Z",
                 "user":{"userId":41,"name":"Ada Student",
                 "email":"ada@example.invalid","role":"STUDENT"}}
                """);

        var exception = assertThrows(
                java.util.concurrent.CompletionException.class,
                () -> service.googleLogin(
                        "temporary-code",
                        "http://127.0.0.1:49152/oauth2/callback",
                        "a".repeat(43),
                        "one-time-nonce",
                        "123456789-testclient.apps.googleusercontent.com").join());

        assertTrue(exception.getCause().getMessage().contains(
                "authentication response was invalid"));
        assertFalse(exception.getCause().getMessage().contains(
                "opaque-session-token"));
    }

    @Test
    void restoresSessionWithBearerTokenAndAcceptsDirectUserResponse() {
        AuthSessionStore.StoredSession stored = new AuthSessionStore.StoredSession(
                TOKEN,
                EXPIRATION
        );

        AuthSession restored = service.restoreSession(stored).join();

        assertEquals("/api/auth/session", requestPath.get());
        assertEquals("GET", requestMethod.get());
        assertEquals("Bearer " + TOKEN, authorization.get());
        assertEquals(TOKEN, restored.accessToken());
        assertEquals(41, restored.userId());
        assertEquals("ada@example.invalid", restored.email());
        assertEquals("STUDENT", restored.role());
        assertEquals(
                "https://lh3.googleusercontent.com/avatar",
                restored.avatarUrl());
    }

    @Test
    void logoutRevokesTheBearerSession() {
        AuthSession session = new AuthSession(
                TOKEN,
                41,
                "Ada Student",
                "ada@example.invalid",
                "STUDENT",
                EXPIRATION
        );

        service.logout(session).join();

        assertEquals("/api/auth/logout", requestPath.get());
        assertEquals("POST", requestMethod.get());
        assertEquals("Bearer " + TOKEN, authorization.get());
    }

    @Test
    void GmailConnectionUsesTheAuthenticatedApiWithoutReturningProviderTokens() {
        AuthSession session = new AuthSession(
                TOKEN, 41, "Ada Student", "ada@example.invalid",
                "STUDENT", EXPIRATION);

        var connected = service.connectGmail(
                "temporary-code",
                "http://127.0.0.1:49152/oauth2/callback",
                "a".repeat(43),
                "gmail-nonce",
                "123456789-testclient.apps.googleusercontent.com",
                session).join();

        assertEquals("/api/auth/gmail", requestPath.get());
        assertEquals("POST", requestMethod.get());
        assertEquals("Bearer " + TOKEN, authorization.get());
        assertTrue(requestBody.get().contains("\"nonce\":\"gmail-nonce\""));
        assertFalse(requestBody.get().contains("clientSecret"));
        assertEquals("mail@example.test", connected.email());

        var status = service.gmailConnectionStatus(session).join();
        assertEquals("mail@example.test", status.email());
        assertTrue(status.connected());

        service.disconnectGmail(session).join();
        assertEquals("DELETE", requestMethod.get());
        assertEquals("Bearer " + TOKEN, authorization.get());
    }

    @Test
    void rejectsExpiredSavedSessions() throws IOException {
        server.removeContext("/");
        server.createContext("/", exchange -> respond(exchange, 401, ""));
        AuthSessionStore.StoredSession stored = new AuthSessionStore.StoredSession(
                TOKEN,
                EXPIRATION
        );

        var exception = assertThrows(
                java.util.concurrent.CompletionException.class,
                () -> service.restoreSession(stored).join()
        );
        assertTrue(
                exception.getCause()
                        instanceof AuthenticationApiService.InvalidSessionException
        );
    }

    private void respond(
            com.sun.net.httpserver.HttpExchange exchange,
            int status,
            String body) throws IOException {
        byte[] response = body.getBytes(StandardCharsets.UTF_8);
        if (status == 204) {
            exchange.sendResponseHeaders(status, -1);
        } else {
            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "application/json"
            );
            exchange.sendResponseHeaders(status, response.length);
            exchange.getResponseBody().write(response);
        }
        exchange.close();
    }
}
