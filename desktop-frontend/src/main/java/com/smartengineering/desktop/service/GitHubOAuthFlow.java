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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

public final class GitHubOAuthFlow {
    private static final URI AUTHORIZATION_ENDPOINT =
            URI.create("https://github.com/login/oauth/authorize");
    private static final Duration CALLBACK_TIMEOUT = Duration.ofMinutes(3);
    private static final Duration BACKEND_AUTH_TIMEOUT = Duration.ofSeconds(20);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Logger LOGGER =
            Logger.getLogger(GitHubOAuthFlow.class.getName());

    private final String clientId;
    private final BrowserOpener browserOpener;
    private final Duration callbackTimeout;

    public GitHubOAuthFlow() {
        this(
                System.getenv("GITHUB_OAUTH_CLIENT_ID"),
                GitHubOAuthFlow::openSystemBrowser,
                CALLBACK_TIMEOUT);
    }

    GitHubOAuthFlow(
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
        if (!validCredential(clientId)) {
            LOGGER.warning(
                    "GitHub OAuth client configuration source=process "
                            + "environment GITHUB_OAUTH_CLIENT_ID configured=false");
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "GitHub sign-in is not configured. Set a valid "
                            + "GITHUB_OAUTH_CLIENT_ID."));
        }
        LOGGER.info("GitHub OAuth client configuration source=process "
                + "environment GITHUB_OAUTH_CLIENT_ID clientId="
                + redactClientId(clientId) + " configured=true");
        return CompletableFuture.supplyAsync(() -> authorize(
                "GitHub sign-in complete. Returning you to Pathfinder. "
                        + "You can close this tab.",
                onCallbackReceived,
                code -> authService.githubLogin(
                        code.code(),
                        code.redirectUri(),
                        code.codeVerifier(),
                        clientId).get(
                        BACKEND_AUTH_TIMEOUT.toMillis(),
                        TimeUnit.MILLISECONDS)));
    }

    public CompletableFuture<AuthenticationApiService.GitHubConnectionStatus>
            connect(
                    AuthenticationApiService authService,
                    AuthSession session) {
        if (!validCredential(clientId)) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "GitHub connection is not configured. Set a valid "
                            + "GITHUB_OAUTH_CLIENT_ID."));
        }
        LOGGER.info("GitHub OAuth client configuration source=process "
                + "environment GITHUB_OAUTH_CLIENT_ID clientId="
                + redactClientId(clientId) + " configured=true");
        return CompletableFuture.supplyAsync(() -> authorize(
                "GitHub connection complete. You can return to Pathfinder.",
                () -> { },
                code -> authService.connectGitHub(
                        code.code(),
                        code.redirectUri(),
                        code.codeVerifier(),
                        clientId,
                        session).get(
                        BACKEND_AUTH_TIMEOUT.toMillis(),
                        TimeUnit.MILLISECONDS)));
    }

    private <T> T authorize(
            String successMessage,
            Runnable onCallbackReceived,
            AuthorizationExchange<T> authorizationExchange) {
        String state = randomValue();
        String verifier = randomValue();
        HttpServer server = null;
        try {
            server = HttpServer.create(
                    new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0),
                    0);
            URI redirectUri = URI.create(
                    "http://127.0.0.1:" + server.getAddress().getPort()
                            + "/oauth2/callback");
            CompletableFuture<T> callback = new CompletableFuture<>();
            AtomicBoolean callbackProcessed = new AtomicBoolean();
            HttpServer callbackServer = server;
            callbackServer.createContext("/oauth2/callback", exchange ->
                    handleCallback(
                            exchange,
                            state,
                            redirectUri,
                            verifier,
                            callback,
                            callbackProcessed,
                            successMessage,
                            onCallbackReceived,
                            authorizationExchange));
            server.start();
            browserOpener.open(buildAuthorizationUri(
                    redirectUri,
                    clientId,
                    state,
                    verifier));
            return callback.get(
                    callbackTimeout.toMillis(),
                    TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new CompletionException(new IOException(
                    "GitHub sign-in was interrupted.",
                    exception));
        } catch (ExecutionException exception) {
            Throwable cause = unwrap(exception.getCause());
            throw new CompletionException(cause);
        } catch (TimeoutException exception) {
            throw new CompletionException(new TimeoutException(
                    "GitHub sign-in timed out. Please try again."));
        } catch (IOException | UnsupportedOperationException exception) {
            throw new CompletionException(new IOException(
                    "Could not complete GitHub sign-in.",
                    exception));
        } finally {
            if (server != null) {
                server.stop(0);
            }
        }
    }

    static URI buildAuthorizationUri(
            URI redirectUri,
            String clientId,
            String state,
            String codeVerifier) {
        String query = "client_id=" + encode(clientId)
                + "&redirect_uri=" + encode(redirectUri.toString())
                + "&scope=" + encode("read:user user:email")
                + "&state=" + encode(state)
                + "&code_challenge=" + encode(codeChallenge(codeVerifier))
                + "&code_challenge_method=S256";
        return URI.create(AUTHORIZATION_ENDPOINT + "?" + query);
    }

    private static <T> void handleCallback(
            HttpExchange exchange,
            String expectedState,
            URI redirectUri,
            String codeVerifier,
            CompletableFuture<T> callback,
            AtomicBoolean callbackProcessed,
            String successMessage,
            Runnable onCallbackReceived,
            AuthorizationExchange<T> authorizationExchange)
            throws IOException {
        if (!"/oauth2/callback".equals(exchange.getRequestURI().getRawPath())) {
            rejectCallback(
                    exchange,
                    404,
                    "Invalid GitHub callback.",
                    callback,
                    callbackProcessed,
                    onCallbackReceived);
            return;
        }
        if (!"GET".equals(exchange.getRequestMethod())) {
            rejectCallback(
                    exchange,
                    405,
                    "Invalid GitHub callback.",
                    callback,
                    callbackProcessed,
                    onCallbackReceived);
            return;
        }
        if (!exchange.getRemoteAddress().getAddress().isLoopbackAddress()) {
            rejectCallback(
                    exchange,
                    403,
                    "Invalid GitHub callback.",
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
                    "This GitHub authorization callback was already processed.");
            return;
        }
        onCallbackReceived.run();
        if (failure != null) {
            String message = failure instanceof GitHubSignInCancelledException
                    ? "GitHub sign-in was cancelled. You can return to Pathfinder."
                    : "GitHub sign-in could not be completed. Return to Pathfinder for details.";
            try {
                sendResponse(
                        exchange,
                        failure instanceof GitHubSignInCancelledException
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
                    new AuthorizationCode(
                            result.code(),
                            redirectUri.toString(),
                            codeVerifier));
            if (authenticatedResult == null) {
                throw new IOException(
                        "GitHub authentication did not return a Pathfinder session.");
            }
        } catch (Exception exception) {
            Throwable cause = unwrap(exception);
            if (cause instanceof InterruptedException) {
                Thread.currentThread().interrupt();
                cause = new IOException(
                        "GitHub sign-in was interrupted.",
                        cause);
            }
            int status = cause instanceof TimeoutException ? 504 : 502;
            try {
                sendResponse(
                        exchange,
                        status,
                        "Pathfinder could not complete GitHub sign-in. Return to the app for details.");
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
                    "This GitHub authorization callback was already processed.");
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

    private static CallbackResult parseCallbackQuery(
            String query,
            String expectedState) throws IOException {
        Map<String, String> parameters = parseQuery(query);
        String receivedState = parameters.get("state");
        if (receivedState == null
                || !MessageDigest.isEqual(
                        receivedState.getBytes(StandardCharsets.UTF_8),
                        expectedState.getBytes(StandardCharsets.UTF_8))) {
            throw new IOException("GitHub callback state was invalid.");
        }
        if ("access_denied".equals(parameters.get("error"))) {
            throw new GitHubSignInCancelledException();
        }
        String providerError = parameters.get("error");
        if (providerError != null) {
            String safeError = providerError.matches("[A-Za-z0-9._-]{1,80}")
                    ? providerError
                    : "unknown";
            throw new IOException(
                    "GitHub rejected the authorization request (error="
                            + safeError + ").");
        }
        String code = parameters.get("code");
        if (code == null || code.isBlank()) {
            throw new IOException(
                    "GitHub did not return an authorization code.");
        }
        return new CallbackResult(code);
    }

    private static Map<String, String> parseQuery(String query)
            throws IOException {
        if (query == null || query.isBlank()) {
            throw new IOException("GitHub callback was empty.");
        }
        Map<String, String> parameters = new HashMap<>();
        try {
            for (String pair : query.split("&")) {
                String[] parts = pair.split("=", 2);
                String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
                String value = parts.length == 2
                        ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8)
                        : "";
                if (parameters.putIfAbsent(key, value) != null) {
                    throw new IOException("GitHub callback was invalid.");
                }
            }
        } catch (IllegalArgumentException exception) {
            throw new IOException("GitHub callback was invalid.", exception);
        }
        return parameters;
    }

    private static String codeChallenge(String verifier) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is required for PKCE.",
                    exception);
        }
    }

    private static String randomValue() {
        byte[] value = new byte[32];
        SECURE_RANDOM.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static boolean validCredential(String value) {
        return value != null
                && value.matches("[A-Za-z0-9._-]{8,128}")
                && !value.toLowerCase(java.util.Locale.ROOT)
                        .contains("placeholder");
    }

    private static String redactClientId(String value) {
        return value.length() < 8
                ? "<malformed>"
                : value.substring(0, 3) + "..."
                        + value.substring(value.length() - 3);
    }

    private static void openSystemBrowser(URI authorizationUri)
            throws IOException {
        if (!Desktop.isDesktopSupported()
                || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            throw new UnsupportedOperationException(
                    "A system browser is required for GitHub sign-in.");
        }
        Desktop.getDesktop().browse(authorizationUri);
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

    private static record AuthorizationCode(
            String code,
            String redirectUri,
            String codeVerifier) {
    }

    private record CallbackResult(String code) {
    }

    @FunctionalInterface
    private interface AuthorizationExchange<T> {
        T exchange(AuthorizationCode code) throws Exception;
    }

    @FunctionalInterface
    interface BrowserOpener {
        void open(URI authorizationUri) throws IOException;
    }

    public static final class GitHubSignInCancelledException extends IOException {
        private GitHubSignInCancelledException() {
            super("GitHub sign-in was cancelled.");
        }
    }
}
