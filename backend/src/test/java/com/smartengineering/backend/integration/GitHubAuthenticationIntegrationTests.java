package com.smartengineering.backend.integration;

import com.smartengineering.backend.auth.GitHubAuthorizationRequest;
import com.smartengineering.backend.auth.GitHubIdentityVerifier;
import com.smartengineering.backend.auth.GitHubTokenRevoker;
import com.smartengineering.backend.auth.OAuthTokenEncryptionService;
import com.smartengineering.backend.auth.VerifiedGitHubIdentity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

import java.net.http.HttpResponse;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "oauth.token-encryption-key="
                + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@Import(GitHubAuthenticationIntegrationTests.VerifierConfiguration.class)
class GitHubAuthenticationIntegrationTests extends ApiIntegrationTestSupport {
    private static final ConcurrentMap<String, VerifiedGitHubIdentity> IDENTITIES =
            new ConcurrentHashMap<>();

    @Autowired
    private JdbcTemplate database;

    @Autowired
    private OAuthTokenEncryptionService tokenEncryptionService;

    @AfterEach
    void cleanUpGitHubAccounts() {
        database.update(
                "DELETE FROM users WHERE email LIKE 'github-oauth-%'");
        IDENTITIES.clear();
    }

    @Test
    void registersNewGitHubStudentAndReusesTheAccount() throws Exception {
        TestIdentity identity = identity(
                "github-oauth-new",
                "github-oauth-new-" + UUID.randomUUID() + "@example.test");

        HttpResponse<String> first = githubLogin(identity);
        HttpResponse<String> second = githubLogin(identity);

        assertEquals(200, first.statusCode());
        assertEquals(200, second.statusCode());
        assertEquals(
                readJson(first.body()).path("user").path("userId").asLong(),
                readJson(second.body()).path("user").path("userId").asLong());
        String accessToken = readJson(first.body())
                .path("accessToken").asText();
        long userId = readJson(first.body()).path("user").path("userId")
                .asLong();
        assertFalse(accessToken.isBlank());
        assertEquals(
                identity.profile().avatarUrl(),
                readJson(first.body()).path("user")
                        .path("avatarUrl").asText());
        assertEquals(
                1,
                database.queryForObject(
                        "SELECT COUNT(*) FROM github_identities WHERE github_user_id = ?",
                        Integer.class,
                        identity.profile().subject()));
        assertEquals(
                1,
                database.queryForObject(
                        "SELECT COUNT(*) FROM users "
                                + "WHERE user_id = ? AND password_hash IS NULL "
                                + "AND role = 'STUDENT'",
                        Integer.class,
                        userId));
        HttpResponse<String> session = send(
                accessToken,
                "GET",
                "/api/auth/session",
                null);
        assertEquals(200, session.statusCode());
        assertEquals(userId, readJson(session.body()).path("userId").asLong());
        HttpResponse<String> status = send(
                accessToken,
                "GET",
                "/api/auth/github",
                null);
        assertEquals(200, status.statusCode());
        assertTrue(readJson(status.body()).path("connected").asBoolean());
        assertTrue(status.body().contains(identity.profile().login()));
        String encryptedToken = database.queryForObject(
                """
                        SELECT encrypted_access_token
                        FROM github_identities
                        WHERE github_user_id = ?
                        """,
                String.class,
                identity.profile().subject());
        assertFalse(encryptedToken.contains(identity.profile().accessToken()));
        assertEquals(
                identity.profile().accessToken(),
                tokenEncryptionService.decrypt(encryptedToken));
    }

    @Test
    void linksVerifiedGitHubEmailToExistingStudent() throws Exception {
        String email = "github-oauth-link-" + UUID.randomUUID()
                + "@example.test";
        HttpResponse<String> registration = send(null, "POST", "/api/auth/register", """
                {"name":"Existing Student","email":"%s","password":"%s"}
                """.formatted(email, TEST_PASSWORD));
        long existingUserId = readJson(registration.body())
                .path("user").path("userId").asLong();
        TestIdentity identity = identity("github-oauth-link", email);

        HttpResponse<String> response = githubLogin(identity);

        assertEquals(200, response.statusCode());
        assertEquals(
                existingUserId,
                readJson(response.body()).path("user").path("userId").asLong());
        assertEquals(
                1,
                database.queryForObject(
                        "SELECT COUNT(*) FROM github_identities WHERE user_id = ?",
                        Integer.class,
                        existingUserId));
    }

    @Test
    void connectsGitHubToTheAuthenticatedStudentAccount() throws Exception {
        String email = "github-oauth-connected-" + UUID.randomUUID()
                + "@example.test";
        HttpResponse<String> registration = send(null, "POST", "/api/auth/register", """
                {"name":"Existing Student","email":"%s","password":"%s"}
                """.formatted(email, TEST_PASSWORD));
        long userId = readJson(registration.body())
                .path("user").path("userId").asLong();
        String sessionToken = readJson(registration.body())
                .path("accessToken").asText();
        TestIdentity identity = identity(
                "github-oauth-connected",
                "github-connected-" + UUID.randomUUID() + "@example.test");

        HttpResponse<String> response = send(
                sessionToken,
                "POST",
                "/api/auth/github/connect",
                githubRequestBody(identity));

        assertEquals(200, response.statusCode());
        assertTrue(readJson(response.body()).path("connected").asBoolean());
        assertEquals(
                1,
                database.queryForObject(
                        "SELECT COUNT(*) FROM github_identities WHERE user_id = ?",
                        Integer.class,
                        userId));
        assertFalse(response.body().contains(identity.profile().accessToken()));
    }

    @Test
    void disconnectRemovesGitHubLinkWithoutRemovingOtherLoginMethods()
            throws Exception {
        String email = "github-oauth-disconnect-" + UUID.randomUUID()
                + "@example.test";
        HttpResponse<String> registration = send(null, "POST", "/api/auth/register", """
                {"name":"Existing Student","email":"%s","password":"%s"}
                """.formatted(email, TEST_PASSWORD));
        String token = readJson(registration.body()).path("accessToken").asText();
        TestIdentity identity = identity("github-oauth-disconnect", email);
        HttpResponse<String> signIn = githubLogin(identity);
        assertEquals(200, signIn.statusCode());
        String sessionToken = readJson(signIn.body())
                .path("accessToken").asText();

        HttpResponse<String> disconnected =
                send(sessionToken, "DELETE", "/api/auth/github", null);

        assertEquals(204, disconnected.statusCode());
        assertEquals(
                0,
                database.queryForObject(
                        "SELECT COUNT(*) FROM github_identities WHERE user_id = ?",
                        Integer.class,
                        readJson(registration.body())
                                .path("user").path("userId").asLong()));
        assertEquals(204, send(token, "POST", "/api/auth/logout", null).statusCode());
    }

    private TestIdentity identity(String prefix, String email) {
        String code = prefix + "-" + UUID.randomUUID();
        VerifiedGitHubIdentity profile = new VerifiedGitHubIdentity(
                prefix + "-user-" + UUID.randomUUID(),
                "pathfinder-" + prefix,
                "Pathfinder Student",
                email,
                "https://avatars.githubusercontent.com/u/123?v=4",
                "test-access-token-" + UUID.randomUUID());
        IDENTITIES.put(code, profile);
        return new TestIdentity(code, profile);
    }

    private HttpResponse<String> githubLogin(TestIdentity identity)
            throws Exception {
        return send(null, "POST", "/api/auth/github",
                githubRequestBody(identity));
    }

    private String githubRequestBody(TestIdentity identity) {
        return """
                {
                  "code": "%s",
                  "redirectUri": "http://127.0.0.1:49152/oauth2/callback",
                  "codeVerifier": "%s",
                  "clientId": "Iv1.validclientid"
                }
                """.formatted(identity.code(), "v".repeat(43));
    }

    private record TestIdentity(String code, VerifiedGitHubIdentity profile) {
    }

    @TestConfiguration
    static class VerifierConfiguration {
        @Bean
        @Primary
        GitHubIdentityVerifier testGitHubIdentityVerifier() {
            return (GitHubAuthorizationRequest request) -> {
                VerifiedGitHubIdentity identity = IDENTITIES.get(request.code());
                if (identity == null) {
                    throw new IllegalArgumentException(
                            "Unknown test GitHub authorization code.");
                }
                return identity;
            };
        }

        @Bean
        @Primary
        GitHubTokenRevoker testGitHubTokenRevoker() {
            return accessToken -> {
                if (accessToken == null || accessToken.isBlank()) {
                    throw new IllegalArgumentException(
                            "Test GitHub token must not be empty.");
                }
            };
        }
    }
}
