package com.smartengineering.backend.auth;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GitHubAuthorizationCodeVerifierTest {
    private static final String CLIENT_ID = "Iv1.validclientid";

    @Test
    void exchangesCodeAndRetrievesOnlyVerifiedPrimaryEmail() throws Exception {
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);
        Map<String, String> tokenForm = new HashMap<>();
        server.createContext("/token", exchange -> {
            String body = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8);
            for (String part : body.split("&")) {
                String[] pair = part.split("=", 2);
                tokenForm.put(
                        java.net.URLDecoder.decode(
                                pair[0], StandardCharsets.UTF_8),
                        java.net.URLDecoder.decode(
                                pair[1], StandardCharsets.UTF_8));
            }
            respond(exchange, 200, "{\"access_token\":\"server-token\"}");
        });
        server.createContext("/user", exchange -> {
            assertEquals(
                    "Bearer server-token",
                    exchange.getRequestHeaders().getFirst("Authorization"));
            respond(exchange, 200, """
                    {"id":8123,"login":"pathfinder-user",
                     "name":"Pathfinder User","avatar_url":"https://avatars.githubusercontent.com/u/8123?v=4",
                     "email":null}
                    """);
        });
        server.createContext("/user/emails", exchange -> respond(
                exchange,
                200,
                """
                        [{"email":"unverified@example.test","primary":true,"verified":false},
                         {"email":"verified@example.test","primary":true,"verified":true}]
                        """));
        server.start();
        try {
            int port = server.getAddress().getPort();
            GitHubAuthorizationCodeVerifier verifier =
                    new GitHubAuthorizationCodeVerifier(
                            CLIENT_ID,
                            "github-server-secret",
                            HttpClient.newBuilder()
                                    .connectTimeout(Duration.ofSeconds(2))
                                    .build(),
                            URI.create("http://127.0.0.1:" + port + "/token"),
                            URI.create("http://127.0.0.1:" + port + "/user"),
                            URI.create("http://127.0.0.1:" + port + "/user/emails"));

            VerifiedGitHubIdentity identity = verifier.verify(
                    new GitHubAuthorizationRequest(
                            "one-time-code",
                            "http://127.0.0.1:49152/oauth2/callback",
                            "v".repeat(43),
                            CLIENT_ID));

            assertEquals("8123", identity.subject());
            assertEquals("pathfinder-user", identity.login());
            assertEquals("Pathfinder User", identity.name());
            assertEquals("verified@example.test", identity.email());
            assertEquals(
                    "https://avatars.githubusercontent.com/u/8123?v=4",
                    identity.avatarUrl());
            assertEquals("one-time-code", tokenForm.get("code"));
            assertEquals("github-server-secret", tokenForm.get("client_secret"));
            assertEquals("v".repeat(43), tokenForm.get("code_verifier"));
            assertEquals(
                    "http://127.0.0.1:49152/oauth2/callback",
                    tokenForm.get("redirect_uri"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsBackendAndDesktopClientIdMismatchBeforeExchange() {
        GitHubAuthorizationCodeVerifier verifier =
                new GitHubAuthorizationCodeVerifier(
                        CLIENT_ID,
                        "github-server-secret",
                        HttpClient.newHttpClient(),
                        URI.create("http://127.0.0.1:1/token"),
                        URI.create("http://127.0.0.1:1/user"),
                        URI.create("http://127.0.0.1:1/user/emails"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> verifier.verify(new GitHubAuthorizationRequest(
                        "one-time-code",
                        "http://127.0.0.1:49152/oauth2/callback",
                        "v".repeat(43),
                        "Iv1.differentclient")));

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void explainsWhenNoVerifiedPrimaryEmailIsAvailable() throws Exception {
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/token", exchange ->
                respond(exchange, 200, "{\"access_token\":\"server-token\"}"));
        server.createContext("/user", exchange -> respond(
                exchange,
                200,
                "{\"id\":8123,\"login\":\"pathfinder-user\"}"));
        server.createContext("/user/emails", exchange ->
                respond(exchange, 200, """
                        [{"email":"unverified@example.test",
                          "primary":true,"verified":false}]
                        """));
        server.start();
        try {
            int port = server.getAddress().getPort();
            GitHubAuthorizationCodeVerifier verifier =
                    new GitHubAuthorizationCodeVerifier(
                            CLIENT_ID,
                            "github-server-secret",
                            HttpClient.newHttpClient(),
                            URI.create("http://127.0.0.1:" + port + "/token"),
                            URI.create("http://127.0.0.1:" + port + "/user"),
                            URI.create("http://127.0.0.1:" + port + "/user/emails"));

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> verifier.verify(new GitHubAuthorizationRequest(
                            "one-time-code",
                            "http://127.0.0.1:49152/oauth2/callback",
                            "v".repeat(43),
                            CLIENT_ID)));

            assertEquals(409, exception.getStatusCode().value());
            assertTrue(exception.getReason().contains(
                    "verified primary email"));
        } finally {
            server.stop(0);
        }
    }

    private static void respond(
            com.sun.net.httpserver.HttpExchange exchange,
            int status,
            String body) throws java.io.IOException {
        byte[] response = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, response.length);
        exchange.getResponseBody().write(response);
        exchange.close();
    }
}
