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
import java.time.Instant;
import java.util.HashMap;
import java.util.Arrays;
import java.util.Map;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GoogleOAuthFlowTest {

    @Test
    void buildsAuthorizationRequestWithNonceStateAndPkce() {
        String verifier = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLM";
        URI redirectUri = URI.create("http://127.0.0.1:49152/oauth2/callback");
        URI authorizationUri = GoogleOAuthFlow.buildAuthorizationUri(
                redirectUri,
                "desktop-client-id",
                "random-state",
                "random-nonce",
                verifier);
        Map<String, String> query = Arrays.stream(
                        authorizationUri.getRawQuery().split("&"))
                .map(part -> part.split("=", 2))
                .collect(Collectors.toMap(
                        pair -> URLDecoder.decode(pair[0], StandardCharsets.UTF_8),
                        pair -> URLDecoder.decode(pair[1], StandardCharsets.UTF_8)));

        assertEquals("code", query.get("response_type"));
        assertEquals("desktop-client-id", query.get("client_id"));
        assertEquals(redirectUri.toString(), query.get("redirect_uri"));
        assertEquals("openid email profile", query.get("scope"));
        assertEquals("random-state", query.get("state"));
        assertEquals("random-nonce", query.get("nonce"));
        assertEquals("S256", query.get("code_challenge_method"));
        assertEquals(GoogleOAuthFlow.codeChallenge(verifier),
                query.get("code_challenge"));
    }

    @Test
    void buildsGmailAuthorizationWithMetadataOnlyAndOfflineAccess() {
        URI authorizationUri = GoogleOAuthFlow.buildAuthorizationUri(
                URI.create("http://127.0.0.1:49152/oauth2/callback"),
                "desktop-client-id",
                "random-state",
                "random-nonce",
                "verifier-value",
                true);
        Map<String, String> query = parseQuery(
                authorizationUri.getRawQuery());

        assertEquals(
                "openid email profile "
                        + "https://www.googleapis.com/auth/gmail.metadata",
                query.get("scope"));
        assertEquals("offline", query.get("access_type"));
        assertEquals("consent", query.get("prompt"));
        assertEquals("S256", query.get("code_challenge_method"));
    }

    @Test
    void acceptsOnlyCallbackWithTheExpectedState() throws Exception {
        GoogleOAuthFlow.CallbackResult callback =
                GoogleOAuthFlow.parseCallbackQuery(
                        "code=authorization-code&state=expected",
                        "expected");

        assertEquals("authorization-code", callback.code());
        assertThrows(IOException.class,
                () -> GoogleOAuthFlow.parseCallbackQuery(
                        "code=authorization-code&state=attacker",
                        "expected"));
        assertThrows(IOException.class,
                () -> GoogleOAuthFlow.parseCallbackQuery(
                        "state=expected",
                        "expected"));
    }

    @Test
    void reportsProviderAuthorizationErrorsWithoutExposingOtherQueryValues() {
        IOException exception = assertThrows(
                IOException.class,
                () -> GoogleOAuthFlow.parseCallbackQuery(
                        "error=invalid_scope&error_description=private"
                                + "&state=expected",
                        "expected"));

        assertTrue(exception.getMessage().contains("invalid_scope"));
        assertFalse(exception.getMessage().contains("private"));
    }

    @Test
    void recognizesGoogleAuthorizationCancellation() {
        GoogleOAuthFlow.GoogleSignInCancelledException exception =
                assertThrows(
                        GoogleOAuthFlow.GoogleSignInCancelledException.class,
                        () -> GoogleOAuthFlow.parseCallbackQuery(
                                "error=access_denied&state=expected",
                                "expected"));

        assertTrue(exception.getMessage().contains("cancelled"));
    }

    @Test
    void callbackPageWaitsForBackendExchangeAndReportsCancellation()
            throws Exception {
        try (GoogleOAuthFlow.CallbackListener<GoogleOAuthFlow.CallbackResult> listener =
                     GoogleOAuthFlow.startCallbackListener("expected")) {
            HttpResponse<String> denied = sendCallback(
                    listener.redirectUri(),
                    "error=access_denied&state=expected");
            assertEquals(200, denied.statusCode());
            assertTrue(denied.body().contains("sign-in was cancelled"));
            var failure = assertThrows(
                    java.util.concurrent.ExecutionException.class,
                    () -> listener.await(Duration.ofSeconds(2)));
            assertTrue(failure.getCause().getMessage().contains("cancelled"));
        }
    }

    @Test
    void callbackListenerProcessesAuthorizationAndRejectsInvalidState()
            throws Exception {
        try (GoogleOAuthFlow.CallbackListener<GoogleOAuthFlow.CallbackResult> listener =
                     GoogleOAuthFlow.startCallbackListener("expected")) {
            HttpResponse<String> success = sendCallback(
                    listener.redirectUri(),
                    "code=authorization-code&state=expected");
            assertEquals(200, success.statusCode());
            assertTrue(success.body().contains(
                    "Google sign-in complete. Returning you to Pathfinder. "
                            + "You can close this tab."));
            assertTrue(success.body().contains("window.close()"));
            HttpResponse<String> duplicate = sendCallback(
                    listener.redirectUri(),
                    "code=replayed-code&state=expected");
            assertEquals(409, duplicate.statusCode());
            assertEquals(
                    "authorization-code",
                    listener.await(Duration.ofSeconds(2)).code());
        }

        try (GoogleOAuthFlow.CallbackListener<GoogleOAuthFlow.CallbackResult> listener =
                     GoogleOAuthFlow.startCallbackListener("expected")) {
            HttpResponse<String> invalid = sendCallback(
                    listener.redirectUri(),
                    "code=authorization-code&state=wrong");
            assertEquals(400, invalid.statusCode());
            var failure = assertThrows(
                    java.util.concurrent.ExecutionException.class,
                    () -> listener.await(Duration.ofSeconds(2)));
            assertTrue(failure.getCause().getMessage().contains("state"));
        }
    }

    @Test
    void callbackTimeoutCanBeCleanedUp() throws Exception {
        URI callbackUri;
        try (GoogleOAuthFlow.CallbackListener<GoogleOAuthFlow.CallbackResult> listener =
                     GoogleOAuthFlow.startCallbackListener("expected")) {
            callbackUri = listener.redirectUri();
            assertThrows(
                    java.util.concurrent.TimeoutException.class,
                    () -> listener.await(Duration.ofMillis(1)));
        }

        assertThrows(
                IOException.class,
                () -> HttpClient.newHttpClient().send(
                        HttpRequest.newBuilder(callbackUri).GET().build(),
                        HttpResponse.BodyHandlers.ofString()));
    }

    @Test
    void completesDesktopOAuthAndCreatesAnApplicationSession() {
        AtomicReference<AuthorizationSubmission> submitted =
                new AtomicReference<>();
        AtomicReference<URI> openedAuthorizationUri = new AtomicReference<>();
        AtomicReference<String> callbackPage = new AtomicReference<>();
        AtomicBoolean callbackReceived = new AtomicBoolean();
        AuthenticationApiService authService = new AuthenticationApiService() {
            @Override
            public CompletableFuture<AuthSession> googleLogin(
                    String code,
                    String redirectUri,
                    String codeVerifier,
                    String nonce,
                    String clientId) {
                submitted.set(new AuthorizationSubmission(
                        code, redirectUri, codeVerifier, nonce, clientId));
                return CompletableFuture.completedFuture(new AuthSession(
                        "application-session-token",
                        41,
                        "Ada Student",
                        "ada@example.test",
                        "STUDENT",
                        Instant.parse("2030-01-01T00:00:00Z")));
            }
        };
        GoogleOAuthFlow flow = new GoogleOAuthFlow(
                "123456789-testclient.apps.googleusercontent.com",
                authorizationUri -> {
                    openedAuthorizationUri.set(authorizationUri);
                    Map<String, String> parameters =
                            parseQuery(authorizationUri.getRawQuery());
                    URI redirectUri = URI.create(
                            parameters.get("redirect_uri"));
                    try {
                        HttpResponse<String> response = sendCallback(
                                redirectUri,
                                "code=authorization-code&state="
                                        + parameters.get("state"));
                        assertEquals(200, response.statusCode());
                        callbackPage.set(response.body());
                    } catch (Exception exception) {
                        throw new IOException(
                                "Could not simulate the Google callback.",
                                exception);
                    }
                },
                Duration.ofSeconds(2));

        AuthSession session = flow.authenticate(
                authService,
                () -> callbackReceived.set(true)).join();

        assertEquals("application-session-token", session.accessToken());
        assertTrue(callbackReceived.get());
        assertEquals(41, session.userId());
        Map<String, String> authorizationParameters =
                parseQuery(openedAuthorizationUri.get().getRawQuery());
        assertEquals("123456789-testclient.apps.googleusercontent.com",
                authorizationParameters.get("client_id"));
        assertEquals("S256",
                authorizationParameters.get("code_challenge_method"));
        assertFalse(authorizationParameters.get("state").isBlank());
        assertFalse(authorizationParameters.get("nonce").isBlank());
        assertEquals("authorization-code", submitted.get().code());
        assertTrue(callbackPage.get().contains(
                "Google sign-in complete. Returning you to Pathfinder. "
                        + "You can close this tab."));
        assertTrue(callbackPage.get().contains("window.close()"));
        assertEquals(
                "123456789-testclient.apps.googleusercontent.com",
                submitted.get().clientId());
        assertTrue(submitted.get().codeVerifier().matches("[A-Za-z0-9_-]{43}"));
        assertFalse(submitted.get().nonce().isBlank());
        assertTrue(submitted.get().redirectUri()
                .startsWith("http://127.0.0.1:"));
    }

    @Test
    void backendExchangeFailureIsShownOnCallbackAndPreventsSessionCreation()
            throws Exception {
        AtomicReference<URI> callbackUri = new AtomicReference<>();
        AtomicReference<HttpResponse<String>> callbackResponse =
                new AtomicReference<>();
        AtomicBoolean callbackReceived = new AtomicBoolean();
        AuthenticationApiService authService = new AuthenticationApiService() {
            @Override
            public CompletableFuture<AuthSession> googleLogin(
                    String code,
                    String redirectUri,
                    String codeVerifier,
                    String nonce,
                    String clientId) {
                assertEquals("authorization-code", code);
                return CompletableFuture.failedFuture(
                        new IOException(
                                "Google authorization-code exchange was rejected by Google."));
            }
        };
        GoogleOAuthFlow flow = new GoogleOAuthFlow(
                "123456789-testclient.apps.googleusercontent.com",
                authorizationUri -> {
                    Map<String, String> parameters =
                            parseQuery(authorizationUri.getRawQuery());
                    callbackUri.set(URI.create(
                            parameters.get("redirect_uri")));
                    try {
                        callbackResponse.set(sendCallback(
                                callbackUri.get(),
                                "code=authorization-code&state="
                                        + parameters.get("state")));
                    } catch (Exception exception) {
                        throw new IOException(
                                "Could not simulate the Google callback.",
                                exception);
                    }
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
                "could not complete Google sign-in"));
        assertTrue(exception.getCause().getMessage().contains(
                "authorization-code exchange was rejected"));
        assertThrows(
                IOException.class,
                () -> HttpClient.newHttpClient().send(
                        HttpRequest.newBuilder(callbackUri.get()).GET().build(),
                        HttpResponse.BodyHandlers.ofString()));
    }

    @Test
    void rejectsMissingOrMalformedDesktopClientIds() {
        assertFalse(GoogleOAuthFlow.isValidClientId(null));
        assertFalse(GoogleOAuthFlow.isValidClientId(""));
        assertFalse(GoogleOAuthFlow.isValidClientId("client-id\n"));
        assertFalse(GoogleOAuthFlow.isValidClientId("your-client-id"));
        assertTrue(GoogleOAuthFlow.isValidClientId(
                "123456789-testclient.apps.googleusercontent.com"));
    }

    private HttpResponse<String> sendCallback(URI redirectUri, String query)
            throws Exception {
        URI callbackUri = URI.create(redirectUri + "?" + query);
        return HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(callbackUri).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> parameters = new HashMap<>();
        Arrays.stream(query.split("&"))
                .map(part -> part.split("=", 2))
                .forEach(pair -> parameters.put(
                        URLDecoder.decode(pair[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(pair[1], StandardCharsets.UTF_8)));
        return parameters;
    }

    private record AuthorizationSubmission(
            String code,
            String redirectUri,
            String codeVerifier,
            String nonce,
            String clientId) {
    }
}
