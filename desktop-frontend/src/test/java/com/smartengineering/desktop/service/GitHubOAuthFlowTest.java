package com.smartengineering.desktop.service;

import com.smartengineering.desktop.model.AuthSession;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GitHubOAuthFlowTest {
    private static final String CLIENT_ID = "Iv1.validclientid";

    @Test
    void completesExternalBrowserFlowWithPkceAndStateValidation() {
        AtomicReference<URI> authorizationUriRef = new AtomicReference<>();
        AtomicReference<String> sentClientId = new AtomicReference<>();
        AtomicReference<String> callbackPage = new AtomicReference<>();
        AtomicBoolean callbackReceived = new AtomicBoolean();
        AuthenticationApiService authService = new AuthenticationApiService() {
            @Override
            public CompletableFuture<AuthSession> githubLogin(
                    String code,
                    String redirectUri,
                    String codeVerifier,
                    String clientId) {
                assertEquals("github-one-time-code", code);
                assertTrue(codeVerifier.matches("[A-Za-z0-9_-]{43}"));
                sentClientId.set(clientId);
                return CompletableFuture.completedFuture(new AuthSession(
                        "session-token",
                        27,
                        "GitHub Student",
                        "student@example.test",
                        "STUDENT",
                        Instant.parse("2030-01-01T00:00:00Z")));
            }
        };
        GitHubOAuthFlow flow = new GitHubOAuthFlow(
                CLIENT_ID,
                authorizationUri -> {
                    authorizationUriRef.set(authorizationUri);
                    Map<String, String> params =
                            parseQuery(authorizationUri.getRawQuery());
                    HttpResponse<String> response = sendCallback(
                            URI.create(params.get("redirect_uri")),
                            "code=github-one-time-code&state=" + params.get("state"));
                    assertEquals(200, response.statusCode());
                    callbackPage.set(response.body());
                },
                Duration.ofSeconds(2));

        AuthSession session = flow.authenticate(
                authService,
                () -> callbackReceived.set(true)).join();

        assertTrue(callbackReceived.get());
        Map<String, String> parameters =
                parseQuery(authorizationUriRef.get().getRawQuery());
        assertEquals(CLIENT_ID, parameters.get("client_id"));
        assertEquals("read:user user:email", parameters.get("scope"));
        assertEquals("S256", parameters.get("code_challenge_method"));
        assertFalse(parameters.get("state").isBlank());
        assertEquals(CLIENT_ID, sentClientId.get());
        assertEquals("session-token", session.accessToken());
        assertEquals(27, session.userId());
        assertTrue(callbackPage.get().contains(
                "GitHub sign-in complete. Returning you to Pathfinder. "
                        + "You can close this tab."));
        assertTrue(callbackPage.get().contains("window.close()"));
    }

    @Test
    void handlesGitHubAuthorizationDenialWithoutExchangingCode() {
        AtomicReference<URI> callbackUri = new AtomicReference<>();
        AtomicReference<HttpResponse<String>> callbackResponse =
                new AtomicReference<>();
        AuthenticationApiService authService = new AuthenticationApiService() {
            @Override
            public CompletableFuture<AuthSession> githubLogin(
                    String code,
                    String redirectUri,
                    String codeVerifier,
                    String clientId) {
                throw new AssertionError(
                        "A denied authorization must not be exchanged.");
            }
        };
        GitHubOAuthFlow flow = new GitHubOAuthFlow(
                CLIENT_ID,
                authorizationUri -> {
                    Map<String, String> params =
                            parseQuery(authorizationUri.getRawQuery());
                    callbackUri.set(URI.create(params.get("redirect_uri")));
                    callbackResponse.set(sendCallback(
                            callbackUri.get(),
                            "error=access_denied&state=" + params.get("state")));
                },
                Duration.ofSeconds(2));

        var exception = assertThrows(
                java.util.concurrent.CompletionException.class,
                () -> flow.authenticate(authService).join());

        assertEquals(200, callbackResponse.get().statusCode());
        assertTrue(callbackResponse.get().body().contains(
                "sign-in was cancelled"));
        assertTrue(exception.getCause().getMessage().contains("cancelled"));
        assertThrows(
                IOException.class,
                () -> HttpClient.newHttpClient().send(
                        HttpRequest.newBuilder(callbackUri.get())
                                .GET().build(),
                        HttpResponse.BodyHandlers.ofString()));
    }

    @Test
    void backendExchangeFailureDoesNotReportGitHubSignInSuccess()
            throws Exception {
        AtomicReference<URI> callbackUri = new AtomicReference<>();
        AtomicReference<HttpResponse<String>> callbackResponse =
                new AtomicReference<>();
        AtomicBoolean callbackReceived = new AtomicBoolean();
        AuthenticationApiService authService = new AuthenticationApiService() {
            @Override
            public CompletableFuture<AuthSession> githubLogin(
                    String code,
                    String redirectUri,
                    String codeVerifier,
                    String clientId) {
                return CompletableFuture.failedFuture(
                        new IOException("GitHub token exchange failed."));
            }
        };
        GitHubOAuthFlow flow = new GitHubOAuthFlow(
                CLIENT_ID,
                authorizationUri -> {
                    Map<String, String> params =
                            parseQuery(authorizationUri.getRawQuery());
                    callbackUri.set(URI.create(params.get("redirect_uri")));
                    callbackResponse.set(sendCallback(
                            callbackUri.get(),
                            "code=github-code&state=" + params.get("state")));
                },
                Duration.ofSeconds(2));

        var exception = assertThrows(
                java.util.concurrent.CompletionException.class,
                () -> flow.authenticate(
                        authService,
                        () -> callbackReceived.set(true)).join());

        assertTrue(callbackReceived.get());
        assertEquals(502, callbackResponse.get().statusCode());
        assertTrue(callbackResponse.get().body().contains(
                "could not complete GitHub sign-in"));
        assertTrue(exception.getCause().getMessage().contains(
                "GitHub token exchange failed"));
        assertThrows(
                IOException.class,
                () -> HttpClient.newHttpClient().send(
                        HttpRequest.newBuilder(callbackUri.get())
                                .GET().build(),
                        HttpResponse.BodyHandlers.ofString()));
    }

    @Test
    void connectsGitHubToTheCurrentPathfinderSession() {
        AtomicReference<URI> authorizationUriRef = new AtomicReference<>();
        AuthenticationApiService authService = new AuthenticationApiService() {
            @Override
            public CompletableFuture<
                    AuthenticationApiService.GitHubConnectionStatus>
                    connectGitHub(
                    String code,
                    String redirectUri,
                    String codeVerifier,
                    String clientId,
                    AuthSession session) {
                assertEquals("github-connect-code", code);
                assertEquals("existing-session", session.accessToken());
                assertTrue(codeVerifier.matches("[A-Za-z0-9_-]{43}"));
                return CompletableFuture.completedFuture(
                        new AuthenticationApiService.GitHubConnectionStatus(
                                true, "pathfinder-student",
                                "student@example.test"));
            }
        };
        GitHubOAuthFlow flow = new GitHubOAuthFlow(
                CLIENT_ID,
                authorizationUri -> {
                    authorizationUriRef.set(authorizationUri);
                    Map<String, String> params =
                            parseQuery(authorizationUri.getRawQuery());
                    HttpResponse<String> response = sendCallback(
                            URI.create(params.get("redirect_uri")),
                            "code=github-connect-code&state=" + params.get("state"));
                    assertEquals(200, response.statusCode());
                },
                Duration.ofSeconds(2));
        AuthSession currentSession = new AuthSession(
                "existing-session",
                17,
                "Pathfinder Student",
                "student@example.test",
                "STUDENT",
                Instant.parse("2030-01-01T00:00:00Z"));

        AuthenticationApiService.GitHubConnectionStatus status =
                flow.connect(authService, currentSession).join();

        assertTrue(status.connected());
        assertEquals("pathfinder-student", status.login());
        assertEquals(
                CLIENT_ID,
                parseQuery(authorizationUriRef.get().getRawQuery())
                        .get("client_id"));
    }

    @Test
    void rejectsInvalidCallbackStateAndStopsTheLoopbackServer() {
        AtomicReference<URI> callbackUri = new AtomicReference<>();
        GitHubOAuthFlow flow = new GitHubOAuthFlow(
                CLIENT_ID,
                authorizationUri -> {
                    Map<String, String> params =
                            parseQuery(authorizationUri.getRawQuery());
                    callbackUri.set(URI.create(params.get("redirect_uri")));
                    HttpResponse<String> response = sendCallback(
                            callbackUri.get(),
                            "code=stolen-code&state=wrong-state");
                    assertEquals(400, response.statusCode());
                },
                Duration.ofSeconds(2));

        assertThrows(
                java.util.concurrent.CompletionException.class,
                () -> flow.authenticate(new AuthenticationApiService()).join());
        assertThrows(
                IOException.class,
                () -> HttpClient.newHttpClient().send(
                        HttpRequest.newBuilder(callbackUri.get())
                                .GET().build(),
                        HttpResponse.BodyHandlers.ofString()));
    }

    @Test
    void callbackTimeoutStopsTheLoopbackServer() {
        AtomicReference<URI> callbackUri = new AtomicReference<>();
        GitHubOAuthFlow flow = new GitHubOAuthFlow(
                CLIENT_ID,
                authorizationUri -> callbackUri.set(URI.create(
                        parseQuery(authorizationUri.getRawQuery())
                                .get("redirect_uri"))),
                Duration.ofMillis(1));

        assertThrows(
                java.util.concurrent.CompletionException.class,
                () -> flow.authenticate(new AuthenticationApiService()).join());
        assertThrows(
                IOException.class,
                () -> HttpClient.newHttpClient().send(
                        HttpRequest.newBuilder(callbackUri.get())
                                .GET().build(),
                        HttpResponse.BodyHandlers.ofString()));
    }

    private HttpResponse<String> sendCallback(URI redirectUri, String query) {
        try {
            return HttpClient.newHttpClient().send(
                    HttpRequest.newBuilder(
                                    URI.create(redirectUri + "?" + query))
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
        } catch (IOException exception) {
            throw new java.util.concurrent.CompletionException(exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new java.util.concurrent.CompletionException(exception);
        }
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> values = new HashMap<>();
        Arrays.stream(query.split("&"))
                .map(item -> item.split("=", 2))
                .forEach(pair -> values.put(
                        URLDecoder.decode(pair[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(pair[1], StandardCharsets.UTF_8)));
        return values;
    }
}
