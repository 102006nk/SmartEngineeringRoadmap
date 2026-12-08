package com.smartengineering.backend.integration;

import com.smartengineering.backend.auth.GmailIdentityVerifier;
import com.smartengineering.backend.auth.GmailRefreshedToken;
import com.smartengineering.backend.auth.GmailTokenClient;
import com.smartengineering.backend.auth.GoogleAuthorizationRequest;
import com.smartengineering.backend.auth.VerifiedGmailIdentity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpResponse;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "oauth.token-encryption-key="
                + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@Import(GmailAuthenticationIntegrationTests.GmailConfiguration.class)
class GmailAuthenticationIntegrationTests extends ApiIntegrationTestSupport {
    private static final ConcurrentMap<String, VerifiedGmailIdentity> IDENTITIES =
            new ConcurrentHashMap<>();
    private static final AtomicInteger REFRESH_COUNT = new AtomicInteger();
    private static final AtomicInteger REVOKE_COUNT = new AtomicInteger();
    private static volatile boolean refreshRejected;
    private static volatile String lastRevokedToken;

    @Autowired
    private JdbcTemplate database;

    @AfterEach
    void clearGmailTestState() {
        IDENTITIES.clear();
        REFRESH_COUNT.set(0);
        REVOKE_COUNT.set(0);
        refreshRejected = false;
        lastRevokedToken = null;
    }

    @Test
    void connectsGmailAndReturnsOnlyAccountStatus() throws Exception {
        Account account = registerAccount();
        VerifiedGmailIdentity identity = identity(
                "gmail-code",
                "student.mail@example.test",
                3600L);

        HttpResponse<String> connected = connect(account, "gmail-code");

        assertEquals(200, connected.statusCode());
        assertTrue(connected.body().contains(identity.email()));
        assertFalse(connected.body().contains(identity.accessToken()));
        assertFalse(connected.body().contains(identity.refreshToken()));
        assertEquals(
                1,
                database.queryForObject(
                        "SELECT COUNT(*) FROM gmail_connections WHERE user_id = ?",
                        Integer.class,
                        account.userId()));
        assertEquals(
                0,
                database.queryForObject(
                        """
                                SELECT COUNT(*) FROM gmail_connections
                                WHERE user_id = ? AND encrypted_access_token = ?
                                """,
                        Integer.class,
                        account.userId(),
                        identity.accessToken()));

        HttpResponse<String> status = send(
                account.token(), "GET", "/api/auth/gmail", null);
        assertEquals(200, status.statusCode());
        assertTrue(readJson(status.body()).path("connected").asBoolean());
        assertEquals(identity.email(),
                readJson(status.body()).path("email").asText());
    }

    @Test
    void refreshesExpiredGmailTokenAndHandlesRevokedPermission()
            throws Exception {
        Account account = registerAccount();
        identity("gmail-refresh", "refresh@example.test", 3600L);
        assertEquals(200, connect(account, "gmail-refresh").statusCode());
        database.update(
                "UPDATE gmail_connections SET expires_at = CURRENT_TIMESTAMP "
                        + "WHERE user_id = ?",
                account.userId());

        HttpResponse<String> refreshed = send(
                account.token(), "GET", "/api/auth/gmail", null);

        assertEquals(200, refreshed.statusCode());
        assertTrue(readJson(refreshed.body()).path("connected").asBoolean());
        assertEquals(1, REFRESH_COUNT.get());

        database.update(
                "UPDATE gmail_connections SET expires_at = CURRENT_TIMESTAMP "
                        + "WHERE user_id = ?",
                account.userId());
        refreshRejected = true;
        HttpResponse<String> revoked = send(
                account.token(), "GET", "/api/auth/gmail", null);

        assertEquals(200, revoked.statusCode());
        assertFalse(readJson(revoked.body()).path("connected").asBoolean());
        assertEquals(
                0,
                database.queryForObject(
                        "SELECT COUNT(*) FROM gmail_connections WHERE user_id = ?",
                        Integer.class,
                        account.userId()));
    }

    @Test
    void disconnectRevokesAndRemovesGmailConnection() throws Exception {
        Account account = registerAccount();
        VerifiedGmailIdentity identity =
                identity("gmail-disconnect", "disconnect@example.test", 3600L);
        assertEquals(200, connect(account, "gmail-disconnect").statusCode());

        HttpResponse<String> disconnected = send(
                account.token(), "DELETE", "/api/auth/gmail", null);

        assertEquals(204, disconnected.statusCode());
        assertEquals(1, REVOKE_COUNT.get());
        assertEquals(identity.refreshToken(), lastRevokedToken);
        assertEquals(
                0,
                database.queryForObject(
                        "SELECT COUNT(*) FROM gmail_connections WHERE user_id = ?",
                        Integer.class,
                        account.userId()));
    }

    private HttpResponse<String> connect(Account account, String code)
            throws Exception {
        return send(account.token(), "POST", "/api/auth/gmail", """
                {
                  "code": "%s",
                  "redirectUri": "http://127.0.0.1:49152/oauth2/callback",
                  "codeVerifier": "%s",
                  "nonce": "verified-nonce",
                  "clientId": "123456789-testclient.apps.googleusercontent.com"
                }
                """.formatted(code, "v".repeat(43)));
    }

    private VerifiedGmailIdentity identity(
            String code,
            String email,
            long expiresInSeconds) {
        VerifiedGmailIdentity identity = new VerifiedGmailIdentity(
                "google-sub-" + code,
                email,
                "gmail-access-" + code,
                "gmail-refresh-" + code,
                expiresInSeconds);
        IDENTITIES.put(code, identity);
        return identity;
    }

    @TestConfiguration
    static class GmailConfiguration {
        @Bean
        @Primary
        GmailIdentityVerifier testGmailIdentityVerifier() {
            return (GoogleAuthorizationRequest request) -> {
                VerifiedGmailIdentity identity = IDENTITIES.get(request.code());
                if (identity == null) {
                    throw new IllegalArgumentException(
                            "Unknown test Gmail authorization code.");
                }
                return identity;
            };
        }

        @Bean
        @Primary
        GmailTokenClient testGmailTokenClient() {
            return new GmailTokenClient() {
                @Override
                public GmailRefreshedToken refresh(String refreshToken) {
                    REFRESH_COUNT.incrementAndGet();
                    if (refreshRejected) {
                        throw new ResponseStatusException(
                                org.springframework.http.HttpStatus.UNAUTHORIZED,
                                "Permission revoked.");
                    }
                    return new GmailRefreshedToken(
                            "refreshed-access-token", 3600L);
                }

                @Override
                public void revoke(String token) {
                    REVOKE_COUNT.incrementAndGet();
                    lastRevokedToken = token;
                }
            };
        }
    }
}
