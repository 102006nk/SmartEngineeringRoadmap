package com.smartengineering.backend.integration;

import com.smartengineering.backend.auth.PasswordResetEmailSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "oauth.token-encryption-key="
                + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@Import(PasswordResetIntegrationTests.ResetEmailConfiguration.class)
class PasswordResetIntegrationTests extends ApiIntegrationTestSupport {

    private static final String REQUEST_MESSAGE =
            "If that email is registered, a reset code was sent";

    @Autowired
    private CapturingPasswordResetEmailSender emailSender;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate database;

    @AfterEach
    void clearCapturedMessages() {
        emailSender.clear();
    }

    @Test
    void missingMailConfigurationIsClearAndDoesNotBreakLogin()
            throws Exception {
        emailSender.setConfigurationProblem(
                "Missing required environment variables: MAIL_HOST, MAIL_PORT, "
                        + "MAIL_USERNAME, MAIL_PASSWORD, MAIL_FROM");

        HttpResponse<String> unavailable = requestReset(
                "student@example.invalid");

        assertEquals(503, unavailable.statusCode());
        assertEquals(
                "Email service is not configured",
                readJson(unavailable.body()).path("detail").asText());
        assertEquals(0, emailSender.sendCount());

        Account account = registerAccount();
        assertFalse(login(account).token().isBlank());
    }

    @Test
    void unknownEmailReceivesTheSameGenericResponseWithoutAnEmail()
            throws Exception {
        String unknownEmail =
                "unknown-" + UUID.randomUUID() + "@example.invalid";

        HttpResponse<String> unknown = requestReset(unknownEmail);

        assertEquals(200, unknown.statusCode());
        assertEquals(
                REQUEST_MESSAGE,
                readJson(unknown.body()).path("message").asText());
        assertEquals(0, emailSender.sendCount());

        Account account = registerAccount();
        HttpResponse<String> registered = requestReset(account.email());
        assertEquals(200, registered.statusCode());
        assertEquals(
                readJson(unknown.body()).path("message").asText(),
                readJson(registered.body()).path("message").asText());
        assertEquals(1, emailSender.sendCount());
        assertEquals(6, emailSender.lastCode().length());
    }

    @Test
    void validCodeChangesPasswordAndRevokesExistingSessions()
            throws Exception {
        Account account = registerAccount();
        requestReset(account.email());
        String code = emailSender.lastCode();
        String newPassword = "Changed!Password2026";

        HttpResponse<String> reset = resetPassword(
                account.email(),
                code,
                newPassword);

        assertEquals(200, reset.statusCode());
        assertEquals(
                "Password updated. Please log in.",
                readJson(reset.body()).path("message").asText());
        String passwordHash = database.queryForObject(
                "SELECT password_hash FROM users WHERE user_id = ?",
                String.class,
                account.userId());
        assertTrue(passwordEncoder.matches(newPassword, passwordHash));
        assertFalse(passwordEncoder.matches(account.password(), passwordHash));
        assertEquals(
                0,
                database.queryForObject(
                        "SELECT COUNT(*) FROM auth_sessions WHERE user_id = ?",
                        Integer.class,
                        account.userId()));
        assertEquals(
                401,
                send(account.token(), "GET", "/api/auth/session", null)
                        .statusCode());
        HttpResponse<String> relogin = send(
                null,
                "POST",
                "/api/auth/login",
                """
                        {"email":"%s","password":"%s"}
                        """.formatted(account.email(), newPassword));
        assertEquals(200, relogin.statusCode());
    }

    @Test
    void wrongCodeIsRejectedAndCountsAnAttempt() throws Exception {
        Account account = registerAccount();
        requestReset(account.email());
        String wrongCode = differentCode(emailSender.lastCode());

        HttpResponse<String> response = resetPassword(
                account.email(),
                wrongCode,
                "Changed!Password2026");

        assertEquals(400, response.statusCode());
        assertEquals(
                "The password reset code is invalid.",
                readJson(response.body()).path("detail").asText());
        assertEquals(
                1,
                database.queryForObject(
                        "SELECT attempts FROM password_reset_tokens "
                                + "WHERE user_id = ?",
                        Integer.class,
                        account.userId()));
    }

    @Test
    void expiredCodeIsRejectedWithAnActionableMessage() throws Exception {
        Account account = registerAccount();
        requestReset(account.email());
        database.update(
                """
                        UPDATE password_reset_tokens
                        SET expires_at = CURRENT_TIMESTAMP - INTERVAL '1' SECOND
                        WHERE user_id = ?
                        """,
                account.userId());

        HttpResponse<String> response = resetPassword(
                account.email(),
                emailSender.lastCode(),
                "Changed!Password2026");

        assertEquals(400, response.statusCode());
        assertEquals(
                "This password reset code has expired. Request a new one.",
                readJson(response.body()).path("detail").asText());
    }

    @Test
    void usedCodeCannotBeReused() throws Exception {
        Account account = registerAccount();
        requestReset(account.email());
        String code = emailSender.lastCode();
        assertEquals(
                200,
                resetPassword(
                        account.email(),
                        code,
                        "Changed!Password2026").statusCode());

        HttpResponse<String> reused = resetPassword(
                account.email(),
                code,
                "Another!Password2026");

        assertEquals(400, reused.statusCode());
        assertEquals(
                "This password reset code has already been used.",
                readJson(reused.body()).path("detail").asText());
    }

    @Test
    void resetCodeStopsAcceptingAttemptsAfterFiveFailures()
            throws Exception {
        Account account = registerAccount();
        requestReset(account.email());
        String wrongCode = differentCode(emailSender.lastCode());

        for (int attempt = 1; attempt <= 5; attempt++) {
            HttpResponse<String> response = resetPassword(
                    account.email(),
                    wrongCode,
                    "Changed!Password2026");
            assertEquals(attempt == 5 ? 429 : 400, response.statusCode());
        }

        HttpResponse<String> correctCodeAfterLimit = resetPassword(
                account.email(),
                emailSender.lastCode(),
                "Changed!Password2026");
        assertEquals(429, correctCodeAfterLimit.statusCode());
        assertEquals(
                5,
                database.queryForObject(
                        "SELECT attempts FROM password_reset_tokens "
                                + "WHERE user_id = ?",
                        Integer.class,
                        account.userId()));
    }

    @Test
    void limitsResetEmailRequestsToThreePerHour() throws Exception {
        Account account = registerAccount();

        HttpResponse<String> first = requestReset(account.email());
        HttpResponse<String> second = requestReset(account.email());
        HttpResponse<String> third = requestReset(account.email());
        HttpResponse<String> fourth = requestReset(account.email());

        assertEquals(200, first.statusCode());
        assertEquals(200, second.statusCode());
        assertEquals(200, third.statusCode());
        assertEquals(200, fourth.statusCode());
        assertEquals(
                REQUEST_MESSAGE,
                readJson(fourth.body()).path("message").asText());
        assertEquals(3, emailSender.sendCount());
        assertEquals(
                3,
                database.queryForObject(
                        "SELECT COUNT(*) FROM password_reset_tokens "
                                + "WHERE user_id = ?",
                        Integer.class,
                        account.userId()));
    }

    private HttpResponse<String> requestReset(String email) throws Exception {
        return send(null, "POST", "/api/auth/forgot-password", """
                {"email":"%s"}
                """.formatted(email));
    }

    private HttpResponse<String> resetPassword(
            String email,
            String code,
            String newPassword) throws Exception {
        return send(null, "POST", "/api/auth/reset-password", """
                {"email":"%s","code":"%s","newPassword":"%s"}
                """.formatted(email, code, newPassword));
    }

    private String differentCode(String code) {
        return "000000".equals(code) ? "000001" : "000000";
    }

    @TestConfiguration
    static class ResetEmailConfiguration {

        @Bean
        @Primary
        CapturingPasswordResetEmailSender testPasswordResetEmailSender() {
            return new CapturingPasswordResetEmailSender();
        }
    }

    static class CapturingPasswordResetEmailSender
            implements PasswordResetEmailSender {

        private final AtomicReference<String> lastCode =
                new AtomicReference<>();
        private final AtomicReference<String> configurationProblem =
                new AtomicReference<>();
        private final AtomicInteger sendCount = new AtomicInteger();

        @Override
        public String configurationProblem() {
            return configurationProblem.get();
        }

        @Override
        public void sendPasswordResetCode(String email, String code) {
            lastCode.set(code);
            sendCount.incrementAndGet();
        }

        String lastCode() {
            return lastCode.get();
        }

        int sendCount() {
            return sendCount.get();
        }

        void setConfigurationProblem(String problem) {
            configurationProblem.set(problem);
        }

        void clear() {
            lastCode.set(null);
            configurationProblem.set(null);
            sendCount.set(0);
        }
    }
}
