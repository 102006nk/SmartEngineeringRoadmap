package com.smartengineering.backend.integration;

import com.smartengineering.backend.auth.GoogleAuthorizationRequest;
import com.smartengineering.backend.auth.GoogleIdentityVerifier;
import com.smartengineering.backend.auth.VerifiedGoogleIdentity;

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
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(GoogleAuthenticationIntegrationTests.VerifierConfiguration.class)
class GoogleAuthenticationIntegrationTests extends ApiIntegrationTestSupport {

    private static final ConcurrentMap<String, VerifiedGoogleIdentity> IDENTITIES =
            new ConcurrentHashMap<>();

    @Autowired
    private JdbcTemplate database;

    @AfterEach
    void cleanUpGoogleAccounts() {
        database.update(
                "DELETE FROM users WHERE email LIKE 'google-oauth-%'");
        IDENTITIES.clear();
    }

    @Test
    void createsPasswordlessStudentAndIssuesAnIsolatedExistingSession()
            throws Exception {
        TestGoogleIdentity profile = identity(
                "google-oauth-new",
                "google-oauth-new-" + UUID.randomUUID() + "@example.test",
                "Google Student",
                null);

        HttpResponse<String> response = googleLogin(profile);
        assertEquals(200, response.statusCode());
        long userId = readJson(response.body()).path("user").path("userId").asLong();
        String token = readJson(response.body()).path("accessToken").asText();
        assertTrue(userId > 0);
        assertFalse(token.isBlank());
        assertEquals(
                "STUDENT",
                readJson(response.body()).path("user").path("role").asText());
        assertEquals(
                profile.identity().picture(),
                readJson(response.body()).path("user")
                        .path("avatarUrl").asText());
        assertEquals(
                1,
                database.queryForObject(
                        "SELECT COUNT(*) FROM google_identities WHERE google_sub = ?",
                        Integer.class,
                        profile.identity().subject()));
        assertNull(
                database.queryForObject(
                        "SELECT password_hash FROM users WHERE user_id = ?",
                        String.class,
                        userId));

        HttpResponse<String> session = send(token, "GET", "/api/auth/session", null);
        assertEquals(200, session.statusCode());
        assertEquals(userId, readJson(session.body()).path("userId").asLong());
        assertEquals(
                profile.identity().picture(),
                readJson(session.body()).path("avatarUrl").asText());
        assertEquals(
                200,
                send(token, "GET", "/api/dashboard/" + userId, null).statusCode());
        HttpResponse<String> passwordLogin = send(
                null,
                "POST",
                "/api/auth/login",
                """
                        {"email":"%s","password":"some-local-password"}
                        """.formatted(profile.identity().email()));
        assertEquals(409, passwordLogin.statusCode());
        assertTrue(readJson(passwordLogin.body()).path("detail").asText()
                .contains("created with Google or GitHub"));
    }

    @Test
    void existingGoogleSubjectReusesItsStudentAccount() throws Exception {
        TestGoogleIdentity profile = identity(
                "google-oauth-repeat",
                "google-oauth-repeat-" + UUID.randomUUID() + "@example.test",
                "Google Student",
                null);

        HttpResponse<String> first = googleLogin(profile);
        HttpResponse<String> second = googleLogin(profile);

        assertEquals(200, first.statusCode());
        assertEquals(200, second.statusCode());
        assertEquals(
                readJson(first.body()).path("user").path("userId").asLong(),
                readJson(second.body()).path("user").path("userId").asLong());
        assertNotEquals(
                readJson(first.body()).path("accessToken").asText(),
                readJson(second.body()).path("accessToken").asText());
        assertEquals(
                1,
                database.queryForObject(
                        "SELECT COUNT(*) FROM google_identities WHERE google_sub = ?",
                        Integer.class,
                        profile.identity().subject()));
    }

    @Test
    void linksAuthoritativeGoogleEmailToExistingStudentWithoutBreakingPasswordLogin()
            throws Exception {
        String email = "google-oauth-link-" + UUID.randomUUID() + "@gmail.com";
        HttpResponse<String> registration = send(null, "POST", "/api/auth/register", """
                        {"name":"Existing Google Student","email":"%s","password":"%s"}
                        """.formatted(email, TEST_PASSWORD));
        assertEquals(201, registration.statusCode());
        long existingUserId = readJson(registration.body())
                        .path("user").path("userId").asLong();

        TestGoogleIdentity profile = identity(
                        "google-oauth-link",
                        email,
                        "Existing Google Student",
                        null);
        HttpResponse<String> googleResponse = googleLogin(profile);
        HttpResponse<String> passwordLogin = send(null, "POST", "/api/auth/login", """
                        {"email":"%s","password":"%s"}
                        """.formatted(email, TEST_PASSWORD));

        assertEquals(200, googleResponse.statusCode());
        assertEquals(
                        existingUserId,
                        readJson(googleResponse.body()).path("user").path("userId").asLong());
        assertEquals(200, passwordLogin.statusCode());
        assertEquals(
                        existingUserId,
                        readJson(passwordLogin.body()).path("user").path("userId").asLong());
        assertEquals(
                        1,
                        database.queryForObject(
                                "SELECT COUNT(*) FROM google_identities WHERE user_id = ?",
                                Integer.class,
                                existingUserId));
    }

    @Test
    void refusesToLinkNonAuthoritativeEmailToExistingAccount()
            throws Exception {
        String email = "google-oauth-existing-" + UUID.randomUUID()
                + "@example.test";
        HttpResponse<String> registration = send(null, "POST", "/api/auth/register", """
                {"name":"Existing Student","email":"%s","password":"%s"}
                """.formatted(email, TEST_PASSWORD));
        assertEquals(201, registration.statusCode());

        TestGoogleIdentity profile = identity(
                "google-oauth-existing",
                email,
                "Existing Student",
                null);
        HttpResponse<String> response = googleLogin(profile);

        assertEquals(409, response.statusCode());
        assertEquals(
                0,
                database.queryForObject(
                        "SELECT COUNT(*) FROM google_identities WHERE google_sub = ?",
                        Integer.class,
                        profile.identity().subject()));
        assertEquals(
                1,
                database.queryForObject(
                        "SELECT COUNT(*) FROM users WHERE email = ? AND password_hash IS NOT NULL",
                        Integer.class,
                        email));
    }

    @Test
    void doesNotAllowGoogleIdentityToAuthenticateAnAdminAccount()
            throws Exception {
        String email = "google-oauth-admin-" + UUID.randomUUID() + "@gmail.com";
        database.update(
                "INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, 'ADMIN')",
                "Google Admin",
                email,
                "existing-password-hash");
        TestGoogleIdentity profile = identity(
                "google-oauth-admin",
                email,
                "Google Admin",
                null);

        HttpResponse<String> response = googleLogin(profile);

        assertEquals(403, response.statusCode());
        assertEquals(
                0,
                database.queryForObject(
                        "SELECT COUNT(*) FROM google_identities WHERE google_sub = ?",
                        Integer.class,
                        profile.identity().subject()));
    }

    @Test
    void rejectsUnverifiedGoogleEmailBeforeCreatingAnAccount() throws Exception {
        TestGoogleIdentity profile = identity(
                "google-oauth-unverified",
                "google-oauth-unverified-" + UUID.randomUUID() + "@example.test",
                "Unverified Student",
                null,
                false);

        HttpResponse<String> response = googleLogin(profile);

        assertEquals(401, response.statusCode());
        assertEquals(
                "Google sign-in could not be verified.",
                readJson(response.body()).path("detail").asText());
        assertEquals(
                0,
                database.queryForObject(
                        "SELECT COUNT(*) FROM users WHERE email = ?",
                        Integer.class,
                        profile.identity().email()));
    }

    private TestGoogleIdentity identity(
            String codePrefix,
            String email,
            String name,
            String hostedDomain) {
        return identity(codePrefix, email, name, hostedDomain, true);
    }

    private TestGoogleIdentity identity(
            String codePrefix,
            String email,
            String name,
            String hostedDomain,
            boolean emailVerified) {
        String code = codePrefix + "-" + UUID.randomUUID();
        VerifiedGoogleIdentity identity = new VerifiedGoogleIdentity(
                codePrefix + "-sub-" + UUID.randomUUID(),
                email,
                name,
                emailVerified,
                hostedDomain,
                "https://lh3.googleusercontent.com/" + codePrefix);
        IDENTITIES.put(code, identity);
        return new TestGoogleIdentity(code, identity);
    }

    private HttpResponse<String> googleLogin(TestGoogleIdentity testIdentity)
            throws Exception {
        String verifier = "v".repeat(43);
        return send(null, "POST", "/api/auth/google", """
                {
                  "clientId": "123456789-testclient.apps.googleusercontent.com",
                  "code": "%s",
                  "redirectUri": "http://127.0.0.1:49152/oauth2/callback",
                  "codeVerifier": "%s",
                  "nonce": "integration-test-nonce"
                }
                """.formatted(testIdentity.code(), verifier));
    }

    private record TestGoogleIdentity(
            String code,
            VerifiedGoogleIdentity identity) {
    }

    @TestConfiguration
    static class VerifierConfiguration {

        @Bean
        @Primary
        GoogleIdentityVerifier testGoogleIdentityVerifier() {
            return (GoogleAuthorizationRequest request) -> {
                VerifiedGoogleIdentity identity = IDENTITIES.get(request.code());
                if (identity == null) {
                    throw new IllegalArgumentException("Unknown test authorization code.");
                }
                return identity;
            };
        }
    }
}
