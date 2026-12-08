package com.smartengineering.backend.auth;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;

import org.junit.jupiter.api.Test;
import com.sun.net.httpserver.HttpServer;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GoogleAuthorizationCodeVerifierTest {

    @Test
    void reportsMissingBackendCredentialsWithoutAttemptingOAuth() {
        GoogleAuthorizationCodeVerifier verifier =
                new GoogleAuthorizationCodeVerifier("", "");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> verifier.verify(request(
                        "http://127.0.0.1:49152/oauth2/callback")));

        assertEquals(503, exception.getStatusCode().value());
    }

    @Test
    void reportsMissingClientIdEvenWhenTheBackendSecretIsPresent() {
        GoogleAuthorizationCodeVerifier verifier =
                new GoogleAuthorizationCodeVerifier(
                        "",
                        "server-only-secret");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> verifier.verify(request(
                        "http://127.0.0.1:49152/oauth2/callback")));

        assertEquals(503, exception.getStatusCode().value());
    }

    @Test
    void rejectsMalformedClientIdAndSecretValues() {
        assertFalse(
                GoogleAuthorizationCodeVerifier.isValidClientId(
                        "123456789-testclient.apps.googleusercontent.com\n"));
        assertFalse(
                GoogleAuthorizationCodeVerifier.isValidClientId(
                        "placeholder-client-id"));
        assertTrue(
                GoogleAuthorizationCodeVerifier.isValidClientId(
                        "123456789-testclient.apps.googleusercontent.com"));
        assertFalse(
                GoogleAuthorizationCodeVerifier.isValidClientSecret(
                        "backend-secret\n"));
        assertFalse(
                GoogleAuthorizationCodeVerifier.isValidClientSecret(
                        "<installed.client_secret>"));
        assertTrue(
                GoogleAuthorizationCodeVerifier.isValidClientSecret(
                        "backend-secret-value"));
    }

    @Test
    void rejectsNonLoopbackRedirectBeforeExchangingAuthorizationCode() {
        GoogleAuthorizationCodeVerifier verifier =
                new GoogleAuthorizationCodeVerifier(
                        "123456789-testclient.apps.googleusercontent.com",
                        "server-only-secret");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> verifier.verify(request("https://example.test/oauth2/callback")));

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void rejectsDesktopBackendClientIdMismatchBeforeCodeExchange() {
        GoogleAuthorizationCodeVerifier verifier =
                new GoogleAuthorizationCodeVerifier(
                        "123456789-testclient.apps.googleusercontent.com",
                        "server-only-secret");
        GoogleAuthorizationRequest request = new GoogleAuthorizationRequest(
                "123456789-anotherclient.apps.googleusercontent.com",
                "temporary-code",
                "http://127.0.0.1:49152/oauth2/callback",
                "v".repeat(43),
                "one-time-nonce");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> verifier.verify(request));

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void rejectsFailedAuthorizationCodeExchange() throws Exception {
        HttpServer tokenServer = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);
        Map<String, String> tokenRequest = new HashMap<>();
        tokenServer.createContext("/token", exchange -> {
            String requestBody = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8);
            for (String part : requestBody.split("&")) {
                String[] pair = part.split("=", 2);
                tokenRequest.put(
                        java.net.URLDecoder.decode(
                                pair[0], StandardCharsets.UTF_8),
                        java.net.URLDecoder.decode(
                                pair[1], StandardCharsets.UTF_8));
            }
            byte[] errorBody = """
                    {"error":"invalid_grant",
                     "error_description":"provider-private diagnostic"}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json");
            exchange.sendResponseHeaders(400, errorBody.length);
            exchange.getResponseBody().write(errorBody);
            exchange.close();
        });
        tokenServer.start();
        try {
            GoogleAuthorizationCodeVerifier verifier =
                    verifierFor(tokenServer);

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> verifier.verify(request(
                            "http://127.0.0.1:49152/oauth2/callback")));

            assertEquals(401, exception.getStatusCode().value());
            assertTrue(exception.getReason().contains(
                    "authorization-code exchange was rejected"));
            assertTrue(exception.getReason().contains("error=invalid_grant"));
            assertFalse(exception.getReason().contains(
                    "provider-private diagnostic"));
            assertEquals("temporary-code", tokenRequest.get("code"));
            assertEquals("v".repeat(43), tokenRequest.get("code_verifier"));
            assertEquals(
                    "http://127.0.0.1:49152/oauth2/callback",
                    tokenRequest.get("redirect_uri"));
        } finally {
            tokenServer.stop(0);
        }
    }

    @Test
    void requiresTheGmailMetadataScopeInTheGrantedToken() throws Exception {
        HttpServer tokenServer = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);
        tokenServer.createContext("/token", exchange -> {
            byte[] body = """
                    {"id_token":"unverified","access_token":"access",
                     "refresh_token":"refresh","expires_in":3600,
                     "scope":"openid email profile"}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        tokenServer.start();
        try {
            GoogleAuthorizationCodeVerifier verifier =
                    verifierFor(tokenServer);

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> verifier.verifyGmail(request(
                            "http://127.0.0.1:49152/oauth2/callback")));

            assertEquals(401, exception.getStatusCode().value());
        } finally {
            tokenServer.stop(0);
        }
    }

    @Test
    void reportsUnavailableGoogleTokenEndpoint() throws Exception {
        HttpServer tokenServer = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);
        tokenServer.start();
        int port = tokenServer.getAddress().getPort();
        tokenServer.stop(0);
        GoogleAuthorizationCodeVerifier verifier =
                new GoogleAuthorizationCodeVerifier(
                        "123456789-testclient.apps.googleusercontent.com",
                        "server-only-secret",
                        HttpClient.newBuilder()
                                .connectTimeout(Duration.ofSeconds(1))
                                .build(),
                        URI.create("http://127.0.0.1:" + port + "/token"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> verifier.verify(request(
                        "http://127.0.0.1:49152/oauth2/callback")));

        assertEquals(503, exception.getStatusCode().value());
    }

    @Test
    void requiresMatchingNonceAndVerifiedEmailClaims() {
        GoogleIdToken.Payload payload = new GoogleIdToken.Payload();
        payload.set("sub", "google-subject");
        payload.set("email", "student@example.test");
        payload.set("email_verified", true);
        payload.set("name", "Student");
        payload.set("nonce", "expected-nonce");
        payload.set("picture", "https://lh3.googleusercontent.com/avatar");

        VerifiedGoogleIdentity identity =
                GoogleAuthorizationCodeVerifier.verifiedIdentity(
                        payload,
                        "expected-nonce");
        assertEquals("google-subject", identity.subject());
        assertEquals("student@example.test", identity.email());
        assertEquals("Student", identity.name());
        assertEquals(
                "https://lh3.googleusercontent.com/avatar",
                identity.picture());

        ResponseStatusException wrongNonce = assertThrows(
                ResponseStatusException.class,
                () -> GoogleAuthorizationCodeVerifier.verifiedIdentity(
                        payload,
                        "wrong-nonce"));
        assertEquals(401, wrongNonce.getStatusCode().value());

        payload.set("email_verified", false);
        ResponseStatusException unverifiedEmail = assertThrows(
                ResponseStatusException.class,
                () -> GoogleAuthorizationCodeVerifier.verifiedIdentity(
                        payload,
                        "expected-nonce"));
        assertEquals(401, unverifiedEmail.getStatusCode().value());

        payload.set("email_verified", true);
        payload.set("picture", "http://untrusted.example/avatar");
        assertNull(
                GoogleAuthorizationCodeVerifier.verifiedIdentity(
                        payload, "expected-nonce").picture());
    }

    private GoogleAuthorizationRequest request(String redirectUri) {
        return new GoogleAuthorizationRequest(
                "123456789-testclient.apps.googleusercontent.com",
                "temporary-code",
                redirectUri,
                "v".repeat(43),
                "one-time-nonce");
    }

    private GoogleAuthorizationCodeVerifier verifierFor(HttpServer tokenServer) {
        return new GoogleAuthorizationCodeVerifier(
                "123456789-testclient.apps.googleusercontent.com",
                "server-only-secret",
                HttpClient.newHttpClient(),
                URI.create("http://127.0.0.1:"
                        + tokenServer.getAddress().getPort()
                        + "/token"));
    }
}
