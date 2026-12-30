package com.smartengineering.backend.integration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.http.HttpResponse;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthenticationIntegrationTests extends ApiIntegrationTestSupport {

    @Test
    void healthEndpointIsPublicAndReturnsOnlyMinimalStatus()
            throws Exception {
        HttpResponse<String> response = send(
                null,
                "GET",
                "/actuator/health",
                null
        );
        assertEquals(200, response.statusCode());
        assertEquals("UP", readJson(response.body()).path("status").asText());
        assertFalse(response.body().contains("details"));
    }

    @Test
    void expiredBearerTokensAreRejectedAndRemoved() throws Exception {
        Account account = registerAccount();
        jdbcTemplate.update(
                """
                        UPDATE auth_sessions
                        SET expires_at = CURRENT_TIMESTAMP - INTERVAL '1' SECOND
                        WHERE user_id = ?
                        """,
                account.userId()
        );

        assertEquals(
                401,
                send(
                        account.token(),
                        "GET",
                        "/api/auth/session",
                        null
                ).statusCode()
        );
        assertEquals(
                0,
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM auth_sessions WHERE user_id = ?",
                        Integer.class,
                        account.userId()
                )
        );
    }

    @Test
    void duplicateRegistrationInvalidLoginLogoutAndReloginAreHandled()
            throws Exception {
        Account registered = registerAccount();
        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM users WHERE user_id = ?",
                String.class,
                registered.userId());
        assertTrue(passwordHash.startsWith("$2a$"));
        assertNotEquals(registered.password(), passwordHash);
        String duplicateRegistration = """
                {
                  "name": "Duplicate Account",
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(
                registered.email().toUpperCase(Locale.ROOT),
                registered.password()
        );

        HttpResponse<String> duplicateResponse = send(
                null,
                "POST",
                "/api/auth/register",
                duplicateRegistration
        );
        assertEquals(409, duplicateResponse.statusCode());
        assertTrue(duplicateResponse.body().contains(
                "account with this email"));
        assertFalse(duplicateResponse.body().contains(registered.password()));
        assertFalse(duplicateResponse.body().contains("accessToken"));
        assertEquals(
                1,
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM users WHERE email = ?",
                        Integer.class,
                        registered.email()
                )
        );

        HttpResponse<String> invalidLogin = send(
                null,
                "POST",
                "/api/auth/login",
                """
                {"email":"%s","password":"Invalid!WrongPassword2026"}
                """.formatted(registered.email())
        );
        assertEquals(401, invalidLogin.statusCode());
        assertEquals(
                "Email or password is incorrect.",
                readJson(invalidLogin.body()).path("detail").asText());
        assertFalse(invalidLogin.body().contains("accessToken"));
        assertFalse(invalidLogin.body().contains(registered.password()));

        Account loggedIn = login(registered);
        String dashboardPath = "/api/dashboard/" + loggedIn.userId();
        HttpResponse<String> currentSession = send(
                loggedIn.token(),
                "GET",
                "/api/auth/session",
                null
        );
        assertEquals(200, currentSession.statusCode());
        assertEquals(
                loggedIn.userId(),
                readJson(currentSession.body()).path("userId").asLong()
        );
        assertEquals(
                401,
                send(null, "GET", "/api/auth/session", null).statusCode()
        );
        assertEquals(
                200,
                send(loggedIn.token(), "GET", dashboardPath, null).statusCode()
        );
        assertEquals(
                200,
                send(
                        loggedIn.token(),
                        "GET",
                        "/api/roadmaps/user/" + loggedIn.userId(),
                        null
                ).statusCode()
        );
        assertEquals(
                200,
                send(
                        loggedIn.token(),
                        "GET",
                        "/api/resources/user/" + loggedIn.userId(),
                        null
                ).statusCode()
        );
        assertEquals(
                404,
                send(
                        loggedIn.token(),
                        "GET",
                        "/api/roadmaps/user/" + (loggedIn.userId() + 1),
                        null
                ).statusCode()
        );
        assertEquals(
                204,
                send(
                        loggedIn.token(),
                        "POST",
                        "/api/auth/logout",
                        null
                ).statusCode()
        );
        assertEquals(
                401,
                send(loggedIn.token(), "GET", dashboardPath, null).statusCode()
        );

        Account reloggedIn = login(registered);
        assertNotEquals(loggedIn.token(), reloggedIn.token());
        assertEquals(
                401,
                send(loggedIn.token(), "GET", dashboardPath, null).statusCode()
        );
        assertEquals(
                200,
                send(reloggedIn.token(), "GET", dashboardPath, null)
                        .statusCode()
        );
    }

    @Test
    void emailLoginDoesNotRevealInvalidCredentialsAndExplainsOAuthAccounts()
            throws Exception {
        String missingEmail =
                "missing-" + UUID.randomUUID() + "@example.invalid";
        HttpResponse<String> missingAccount = send(
                null,
                "POST",
                "/api/auth/login",
                """
                        {"email":"%s","password":"AnyPassword!2026"}
                        """.formatted(missingEmail));
        assertEquals(401, missingAccount.statusCode());
        assertEquals(
                "Email or password is incorrect.",
                readJson(missingAccount.body()).path("detail").asText());

        Account registered = registerAccount();
        HttpResponse<String> wrongPassword = send(
                null,
                "POST",
                "/api/auth/login",
                """
                        {"email":"%s","password":"Invalid!WrongPassword2026"}
                        """.formatted(registered.email()));
        assertEquals(401, wrongPassword.statusCode());
        assertEquals(
                "Email or password is incorrect.",
                readJson(wrongPassword.body()).path("detail").asText());
        assertEquals(
                readJson(missingAccount.body()).path("detail").asText(),
                readJson(wrongPassword.body()).path("detail").asText());

        String googleEmail =
                "google-no-password-" + UUID.randomUUID() + "@example.invalid";
        String githubEmail =
                "github-no-password-" + UUID.randomUUID() + "@example.invalid";
        try {
            long googleUserId = createOAuthOnlyUser(googleEmail);
            jdbcTemplate.update(
                    "INSERT INTO google_identities (google_sub, user_id) VALUES (?, ?)",
                    "google-sub-" + UUID.randomUUID(),
                    googleUserId);
            long githubUserId = createOAuthOnlyUser(githubEmail);
            jdbcTemplate.update(
                    """
                            INSERT INTO github_identities
                                (github_user_id, user_id, github_login, email)
                            VALUES (?, ?, ?, ?)
                            """,
                    "github-user-" + UUID.randomUUID(),
                    githubUserId,
                    "pathfinder-student",
                    githubEmail);

            for (String email : new String[]{googleEmail, githubEmail}) {
                HttpResponse<String> passwordlessAccount = send(
                        null,
                        "POST",
                        "/api/auth/login",
                        """
                                {"email":"%s","password":"AnyPassword!2026"}
                                """.formatted(email));
                assertEquals(409, passwordlessAccount.statusCode());
                assertEquals(
                        "This account was created with Google or GitHub. Please use that button",
                        readJson(passwordlessAccount.body())
                                .path("detail").asText());
            }
        } finally {
            jdbcTemplate.update(
                    "DELETE FROM users WHERE email IN (?, ?)",
                    googleEmail,
                    githubEmail);
        }
    }

    @Test
    void registrationValidatesEmailAndAcceptsEightCharacterPassword()
            throws Exception {
        HttpResponse<String> invalidEmail = send(
                null,
                "POST",
                "/api/auth/register",
                """
                        {"name":"Student","email":"not-an-email",
                         "password":"Journey!TestPassword2026"}
                        """);
        HttpResponse<String> shortPassword = send(
                null,
                "POST",
                "/api/auth/register",
                """
                        {"name":"Student","email":"valid@example.test",
                         "password":"short7!"}
                        """);

        assertEquals(400, invalidEmail.statusCode());
        assertEquals(400, shortPassword.statusCode());

        String minimumLengthEmail =
                "minimum-length-" + UUID.randomUUID() + "@example.test";
        try {
            HttpResponse<String> minimumLengthPassword = send(
                    null,
                    "POST",
                    "/api/auth/register",
                    """
                            {"name":"Student","email":"%s",
                             "password":"Eight88!"}
                            """.formatted(minimumLengthEmail));
            assertEquals(201, minimumLengthPassword.statusCode());
            assertFalse(readJson(minimumLengthPassword.body())
                    .path("accessToken").asText().isBlank());
            assertEquals(
                    "STUDENT",
                    readJson(minimumLengthPassword.body())
                            .path("user").path("role").asText());
            assertTrue(jdbcTemplate.queryForObject(
                    "SELECT password_hash FROM users WHERE email = ?",
                    String.class,
                    minimumLengthEmail).startsWith("$2a$"));
        } finally {
            jdbcTemplate.update(
                    "DELETE FROM users WHERE email = ?",
                    minimumLengthEmail);
        }
    }

    private long createOAuthOnlyUser(String email) {
        jdbcTemplate.update(
                "INSERT INTO users (name, email, password_hash) VALUES (?, ?, NULL)",
                "OAuth Student",
                email);
        return jdbcTemplate.queryForObject(
                "SELECT user_id FROM users WHERE email = ?",
                Integer.class,
                email);
    }
}
