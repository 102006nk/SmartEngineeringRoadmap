package com.smartengineering.desktop.service;

import com.smartengineering.desktop.model.AuthSession;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.awt.Desktop;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

public final class GoogleOAuthFlow {

    private static final String AUTHORIZATION_ENDPOINT =
            "https://accounts.google.com/o/oauth2/v2/auth";
    private static final Duration CALLBACK_TIMEOUT = Duration.ofMinutes(3);
    private static final Duration BACKEND_AUTH_TIMEOUT = Duration.ofSeconds(20);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Logger LOGGER =
            Logger.getLogger(GoogleOAuthFlow.class.getName());
    private static final java.util.regex.Pattern GOOGLE_CLIENT_ID_PATTERN =
            java.util.regex.Pattern.compile(
                    "[0-9]+-[A-Za-z0-9_-]+\\.apps\\.googleusercontent\\.com");

    private final String clientId;
    private final BrowserOpener browserOpener;
    private final Duration callbackTimeout;

    public GoogleOAuthFlow() {
        this(
                System.getenv("GOOGLE_OAUTH_CLIENT_ID"),
                GoogleOAuthFlow::openSystemBrowser,
                CALLBACK_TIMEOUT);
    }

    GoogleOAuthFlow(
            String clientId,
            BrowserOpener browserOpener,
            Duration callbackTimeout) {
        this.clientId = clientId;
        this.browserOpener = browserOpener;
        this.callbackTimeout = callbackTimeout;
    }

    public CompletableFuture<AuthSession> authenticate(
            AuthenticationApiService authService) {
        return authenticate(authService, () -> { });
    }

    public CompletableFuture<AuthSession> authenticate(
            AuthenticationApiService authService,
            Runnable onCallbackReceived) {
        if (clientId == null || clientId.isBlank()) {
            LOGGER.warning(
                    "Google OAuth client configuration source=process environment "
                            + "GOOGLE_OAUTH_CLIENT_ID configured=false");
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "Google sign-in is not configured on this desktop. Set GOOGLE_OAUTH_CLIENT_ID."
            ));
        }
        boolean validClientId = isValidClientId(clientId);
        LOGGER.info(() -> "Google OAuth client configuration source=process "
                + "environment GOOGLE_OAUTH_CLIENT_ID clientId="
                + redactClientId(clientId)
                + " formatValid=" + validClientId);
        if (!validClientId) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "Google OAuth client ID is malformed. Set GOOGLE_OAUTH_CLIENT_ID "
                            + "to the client_id from an active Google Desktop OAuth client."));
        }

        return CompletableFuture.supplyAsync(() -> authorize(
                clientId,
                false,
                "Google sign-in complete. Returning you to Pathfinder. "
                        + "You can close this tab.",
                onCallbackReceived,
                code -> authService.googleLogin(
                        code.code(),
                        code.redirectUri(),
                        code.codeVerifier(),
                        code.nonce(),
                        clientId).get(
                        BACKEND_AUTH_TIMEOUT.toMillis(),
                        TimeUnit.MILLISECONDS)));
    }

    public CompletableFuture<AuthenticationApiService.GmailConnectionStatus>
            connectGmail(
                    AuthenticationApiService authService,
                    com.smartengineering.desktop.model.AuthSession session) {
        if (!isValidClientId(clientId)) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    clientId == null || clientId.isBlank()
                            ? "Google sign-in is not configured on this desktop. "
                                    + "Set GOOGLE_OAUTH_CLIENT_ID."
                            : "Google OAuth client ID is malformed."));
        }
        LOGGER.info(() -> "Google Gmail authorization uses desktop client ID "
                + redactClientId(clientId));
        return CompletableFuture.supplyAsync(() -> authorize(
                clientId,
                true,
                "Gmail connection complete. You can return to Pathfinder.",
                () -> { },
                code -> authService.connectGmail(
                        code.code(),
                        code.redirectUri(),
                        code.codeVerifier(),
                        code.nonce(),
                        clientId,
                        session).get(
                        BACKEND_AUTH_TIMEOUT.toMillis(),
                        TimeUnit.MILLISECONDS)));
    }

    static boolean isValidClientId(String value) {
        return value != null
                        && value.equals(value.trim())
                        && GOOGLE_CLIENT_ID_PATTERN.matcher(value).matches()
                        && !value.toLowerCase(java.util.Locale.ROOT).contains("placeholder");
    }

    static String redactClientId(String value) {
        if (!isValidClientId(value)) {
            return value == null || value.isBlank() ? "<unset>" : "<malformed>";
        }
        return value.substring(0, 4) + "..."
                        + value.substring(value.length() - 11);
    }

    private <T> T authorize(
            String clientId,
            boolean gmail,
            String successMessage,
            Runnable onCallbackReceived,
            AuthorizationExchange<T> authorizationExchange) {
        String state = randomValue();
        String nonce = randomValue();
        String codeVerifier = randomValue();
        try (CallbackListener<T> callbackListener = startCallbackListener(
                state,
                successMessage,
                onCallbackReceived,
                (callback, redirectUri) -> authorizationExchange.exchange(
                        new AuthorizationCode(
                                callback.code(),
                                redirectUri.toString(),
                                codeVerifier,
                                nonce)))) {
            URI redirectUri = callbackListener.redirectUri();

            try {
                browserOpener.open(buildAuthorizationUri(
                        redirectUri,
                        clientId,
                        state,
                        nonce,
                        codeVerifier,
                        gmail));
            } catch (IOException | UnsupportedOperationException exception) {
                throw new IOException(
                        "Could not open a system browser for Google sign-in.",
                        exception);
            }

            return callbackListener.await(callbackTimeout);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new CompletionException(new IOException(
                    "Google sign-in was interrupted.",
                    exception));
        } catch (ExecutionException exception) {
            Throwable cause = unwrap(exception.getCause());
            throw new CompletionException(cause);
        } catch (TimeoutException exception) {
            throw new CompletionException(new TimeoutException(
                    "Google sign-in timed out. Please try again."));
        } catch (IOException exception) {
            throw new CompletionException(exception);
        }
    }

    private static void openSystemBrowser(URI authorizationUri)
            throws IOException {
        if (!Desktop.isDesktopSupported()
                || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            throw new IllegalStateException(
                    "A system browser is required for Google sign-in.");
        }
        Desktop.getDesktop().browse(authorizationUri);
    }

    static CallbackListener<CallbackResult> startCallbackListener(String state)
            throws IOException {
        return startCallbackListener(
                state,
                "Google sign-in complete. Returning you to Pathfinder. "
                        + "You can close this tab.",
                () -> { },
                (result, redirectUri) -> result);
    }

    private static <T> CallbackListener<T> startCallbackListener(
            String state,
            String successMessage,
            Runnable onCallbackReceived,
            CallbackExchange<T> authorizationExchange) throws IOException {
        HttpServer server = HttpServer.create(
                new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0),
                0);
        URI redirectUri = URI.create(
                "http://127.0.0.1:" + server.getAddress().getPort()
                        + "/oauth2/callback");
        CompletableFuture<T> callback = new CompletableFuture<>();
        AtomicBoolean callbackProcessed = new AtomicBoolean();
        try {
            server.createContext("/oauth2/callback", exchange ->
                    handleCallback(
                            exchange,
                            state,
                            redirectUri,
                            callback,
                            callbackProcessed,
                            successMessage,
                            onCallbackReceived,
                            authorizationExchange));
            server.start();
        } catch (RuntimeException exception) {
            server.stop(0);
            throw exception;
        }
        return new CallbackListener<>(server, redirectUri, callback);
    }

    private static <T> void handleCallback(
            HttpExchange exchange,
            String expectedState,
            URI redirectUri,
            CompletableFuture<T> callback,
            AtomicBoolean callbackProcessed,
            String successMessage,
            Runnable onCallbackReceived,
            CallbackExchange<T> authorizationExchange) throws IOException {
        if (!"/oauth2/callback".equals(exchange.getRequestURI().getRawPath())) {
            rejectCallback(
                    exchange,
                    404,
                    "This sign-in callback is not valid.",
                    callback,
                    callbackProcessed,
                    onCallbackReceived);
            return;
        }
        if (!"GET".equals(exchange.getRequestMethod())) {
            rejectCallback(
                    exchange,
                    405,
                    "This sign-in callback is not valid.",
                    callback,
                    callbackProcessed,
                    onCallbackReceived);
            return;
        }
        if (!exchange.getRemoteAddress().getAddress().isLoopbackAddress()) {
            rejectCallback(
                    exchange,
                    403,
                    "This sign-in callback is not valid.",
                    callback,
                    callbackProcessed,
                    onCallbackReceived);
            return;
        }

        CallbackResult result = null;
        IOException failure = null;
        try {
            result = parseCallbackQuery(
                    exchange.getRequestURI().getRawQuery(),
                    expectedState);
        } catch (IOException exception) {
            failure = exception;
        }
        if (!callbackProcessed.compareAndSet(false, true)) {
            sendResponse(
                    exchange,
                    409,
                    "This Google authorization callback was already processed.");
            return;
        }
        onCallbackReceived.run();
        if (failure != null) {
            String message = failure instanceof GoogleSignInCancelledException
                    ? "Google sign-in was cancelled. You can return to Pathfinder."
                    : "Google sign-in could not be completed. Return to Pathfinder for details.";
            try {
                sendResponse(
                        exchange,
                        failure instanceof GoogleSignInCancelledException
                                ? 200
                                : 400,
                        message);
            } finally {
                callback.completeExceptionally(failure);
            }
            return;
        }

        T authenticatedResult;
        try {
            authenticatedResult = authorizationExchange.exchange(
                    result,
                    redirectUri);
            if (authenticatedResult == null) {
                throw new IOException(
                        "Google authentication did not return a Pathfinder session.");
            }
        } catch (Exception exception) {
            Throwable cause = unwrap(exception);
            if (cause instanceof InterruptedException) {
                Thread.currentThread().interrupt();
                cause = new IOException(
                        "Google sign-in was interrupted.",
                        cause);
            }
            int status = cause instanceof TimeoutException ? 504 : 502;
            try {
                sendResponse(
                        exchange,
                        status,
                        "Pathfinder could not complete Google sign-in. Return to the app for details.");
            } finally {
                callback.completeExceptionally(cause);
            }
            return;
        }

        try {
            sendResponse(exchange, 200, successMessage);
        } finally {
            callback.complete(authenticatedResult);
        }
    }

    private static <T> void rejectCallback(
            HttpExchange exchange,
            int status,
            String message,
            CompletableFuture<T> callback,
            AtomicBoolean callbackProcessed,
            Runnable onCallbackReceived) throws IOException {
        if (!callbackProcessed.compareAndSet(false, true)) {
            sendResponse(
                    exchange,
                    409,
                    "This Google authorization callback was already processed.");
            return;
        }
        onCallbackReceived.run();
        IOException failure = new IOException(message);
        try {
            sendResponse(exchange, status, message);
        } finally {
            callback.completeExceptionally(failure);
        }
    }

    private static Throwable unwrap(Throwable exception) {
        Throwable cause = exception;
        while ((cause instanceof CompletionException
                || cause instanceof ExecutionException)
                && cause.getCause() != null
                && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause;
    }

    private static void sendResponse(
            HttpExchange exchange,
            int status,
            String message) throws IOException {
        byte[] response = ("<!doctype html><html><body><p>" + message
                + "</p><script>window.close();</script></body></html>")
                .getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set(
                "Content-Type",
                "text/html; charset=utf-8");
        exchange.sendResponseHeaders(status, response.length);
        exchange.getResponseBody().write(response);
        exchange.close();
    }

    static final class CallbackListener<T> implements AutoCloseable {
        private final HttpServer server;
        private final URI redirectUri;
        private final CompletableFuture<T> callback;

        private CallbackListener(
                HttpServer server,
                URI redirectUri,
                CompletableFuture<T> callback) {
            this.server = server;
            this.redirectUri = redirectUri;
            this.callback = callback;
        }

        URI redirectUri() {
            return redirectUri;
        }

        T await(Duration timeout)
                throws InterruptedException, ExecutionException, TimeoutException {
            return callback.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        }

        @Override
        public void close() {
            server.stop(0);
        }
    }

    static URI buildAuthorizationUri(
            URI redirectUri,
            String clientId,
            String state,
            String nonce,
            String codeVerifier) {
        return buildAuthorizationUri(
                redirectUri, clientId, state, nonce, codeVerifier, false);
    }

    static URI buildAuthorizationUri(
            URI redirectUri,
            String clientId,
            String state,
            String nonce,
            String codeVerifier,
            boolean gmail) {
        String scope = gmail
                ? "openid email profile "
                        + "https://www.googleapis.com/auth/gmail.metadata"
                : "openid email profile";
        String query = "client_id=" + encode(clientId)
                + "&redirect_uri=" + encode(redirectUri.toString())
                + "&response_type=code"
                + "&scope=" + encode(scope)
                + "&state=" + encode(state)
                + "&nonce=" + encode(nonce)
                + "&code_challenge=" + encode(codeChallenge(codeVerifier))
                + "&code_challenge_method=S256";
        if (gmail) {
            query += "&access_type=offline&prompt=consent";
        }
        return URI.create(AUTHORIZATION_ENDPOINT + "?" + query);
    }

    static CallbackResult parseCallbackQuery(
            String query,
            String expectedState) throws IOException {
        Map<String, String> parameters = parseQuery(query);
        String receivedState = parameters.get("state");
        if (receivedState == null || !MessageDigest.isEqual(
                receivedState.getBytes(StandardCharsets.UTF_8),
                expectedState.getBytes(StandardCharsets.UTF_8))) {
            throw new IOException("Google sign-in callback state was invalid.");
        }

        String error = parameters.get("error");
        if ("access_denied".equals(error)) {
            throw new GoogleSignInCancelledException();
        }
        if (error != null) {
            String safeError = error.matches("[A-Za-z0-9._-]{1,80}")
                    ? error
                    : "unknown";
            throw new IOException(
                    "Google rejected the authorization request (error="
                            + safeError + ").");
        }
        String code = parameters.get("code");
        if (code == null || code.isBlank()) {
            throw new IOException(
                    "Google did not return an authorization code.");
        }
        return new CallbackResult(code);
    }

    static String codeChallenge(String verifier) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required for PKCE.", exception);
        }
    }

    private static String randomValue() {
        byte[] value = new byte[32];
        SECURE_RANDOM.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private static Map<String, String> parseQuery(String query) throws IOException {
        if (query == null || query.isBlank()) {
            throw new IOException("Google sign-in callback was empty.");
        }
        Map<String, String> parameters = new HashMap<>();
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);
            String key;
            String value;
            try {
                key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
                value = parts.length == 2
                        ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8)
                        : "";
            } catch (IllegalArgumentException exception) {
                throw new IOException("Google sign-in callback was invalid.", exception);
            }
            if (parameters.putIfAbsent(key, value) != null) {
                throw new IOException("Google sign-in callback was invalid.");
            }
        }
        return parameters;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    record CallbackResult(String code) {
    }

    @FunctionalInterface
    interface BrowserOpener {
        void open(URI authorizationUri) throws IOException;
    }

    @FunctionalInterface
    private interface AuthorizationExchange<T> {
        T exchange(AuthorizationCode code) throws Exception;
    }

    @FunctionalInterface
    private interface CallbackExchange<T> {
        T exchange(CallbackResult callback, URI redirectUri) throws Exception;
    }

    private record AuthorizationCode(
            String code,
            String redirectUri,
            String codeVerifier,
            String nonce) {
    }

    public static final class GoogleSignInCancelledException extends IOException {
        GoogleSignInCancelledException() {
            super("Google sign-in was cancelled.");
        }
    }
}
