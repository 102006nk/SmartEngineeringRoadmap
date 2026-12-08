package com.smartengineering.backend.auth;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GitHubOAuthTokenRevokerTest {
    @Test
    void revokesProviderTokenServerSideWithConfiguredAppCredentials()
            throws Exception {
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<String> requestMethod = new AtomicReference<>();
        AtomicReference<String> requestPath = new AtomicReference<>();
        AtomicReference<String> authorization = new AtomicReference<>();
        AtomicReference<String> requestBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            requestMethod.set(exchange.getRequestMethod());
            requestPath.set(exchange.getRequestURI().getPath());
            authorization.set(
                    exchange.getRequestHeaders().getFirst("Authorization"));
            requestBody.set(new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.start();
        try {
            GitHubOAuthTokenRevoker revoker =
                    new GitHubOAuthTokenRevoker(
                            "Iv1.validclientid",
                            "backend-secret-value",
                            HttpClient.newHttpClient(),
                            URI.create("http://127.0.0.1:"
                                    + server.getAddress().getPort()));
            String token = "gho_token-value";

            revoker.revoke(token);

            assertEquals("DELETE", requestMethod.get());
            assertEquals(
                    "/applications/Iv1.validclientid/grant",
                    requestPath.get());
            assertEquals(
                    "Basic " + Base64.getEncoder().encodeToString(
                            "Iv1.validclientid:backend-secret-value"
                                    .getBytes(StandardCharsets.UTF_8)),
                    authorization.get());
            assertEquals("{\"access_token\":\"" + token + "\"}",
                    requestBody.get());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsMalformedBackendCredentialsBeforeMakingARequest() {
        GitHubOAuthTokenRevoker revoker =
                new GitHubOAuthTokenRevoker(
                        " placeholder ",
                        "backend-secret-value",
                        HttpClient.newHttpClient(),
                        URI.create("http://127.0.0.1:1"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> revoker.revoke("gho_token-value"));

        assertEquals(503, exception.getStatusCode().value());
    }
}
