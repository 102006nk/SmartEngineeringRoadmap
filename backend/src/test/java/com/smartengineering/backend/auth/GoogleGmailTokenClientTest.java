package com.smartengineering.backend.auth;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GoogleGmailTokenClientTest {
    @Test
    void refreshesTokensAndPreservesAProviderRotatedRefreshToken()
            throws Exception {
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<String> responseBody = new AtomicReference<>("""
                {"access_token":"new-access","refresh_token":"new-refresh",
                 "expires_in":3600}
                """);
        server.createContext("/token", exchange -> {
            exchange.getRequestBody().readAllBytes();
            byte[] body = responseBody.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json");
            exchange.sendResponseHeaders(
                    responseBody.get().contains("error") ? 400 : 200,
                    body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            URI tokenEndpoint = URI.create(
                    "http://127.0.0.1:" + server.getAddress().getPort()
                            + "/token");
            GoogleGmailTokenClient client = new GoogleGmailTokenClient(
                    "123456789-testclient.apps.googleusercontent.com",
                    "backend-secret-value",
                    HttpClient.newHttpClient(),
                    tokenEndpoint,
                    tokenEndpoint);

            GmailRefreshedToken refreshed = client.refresh("old-refresh");

            assertEquals("new-access", refreshed.accessToken());
            assertEquals("new-refresh", refreshed.refreshToken());
            assertEquals(3600, refreshed.expiresInSeconds());

            responseBody.set("{\"error\":\"invalid_grant\"}");
            ResponseStatusException revoked = assertThrows(
                    ResponseStatusException.class,
                    () -> client.refresh("old-refresh"));
            assertEquals(401, revoked.getStatusCode().value());

            responseBody.set("{\"error\":\"invalid_client\"}");
            ResponseStatusException configuration = assertThrows(
                    ResponseStatusException.class,
                    () -> client.refresh("old-refresh"));
            assertEquals(503, configuration.getStatusCode().value());
        } finally {
            server.stop(0);
        }
    }
}
