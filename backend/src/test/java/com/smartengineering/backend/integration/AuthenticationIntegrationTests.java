package com.smartengineering.backend.integration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.http.HttpResponse;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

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
}
