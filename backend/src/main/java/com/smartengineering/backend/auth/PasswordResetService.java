package com.smartengineering.backend.auth;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.smartengineering.backend.auth.PasswordResetTokenDAO.ResetAccount;
import com.smartengineering.backend.auth.PasswordResetTokenDAO.ResetToken;
import com.smartengineering.backend.auth.dto.ForgotPasswordRequest;
import com.smartengineering.backend.auth.dto.PasswordResetResponse;
import com.smartengineering.backend.auth.dto.ResetPasswordRequest;

import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@org.springframework.context.annotation.Profile("!roadmap")
public class PasswordResetService {

    private static final Logger LOGGER =
            Logger.getLogger(PasswordResetService.class.getName());
    private static final String REQUEST_MESSAGE =
            "If that email is registered, a reset code was sent";
    private static final Duration CODE_LIFETIME = Duration.ofMinutes(15);
    private static final Duration REQUEST_WINDOW = Duration.ofHours(1);
    private static final int MAX_REQUESTS_PER_HOUR = 3;
    private static final int MAX_CODE_ATTEMPTS = 5;
    private static final int MAX_BCRYPT_PASSWORD_BYTES = 72;

    private final PasswordResetTokenDAO passwordResetTokenDAO;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetEmailSender emailSender;
    private final SecureRandom secureRandom = new SecureRandom();

    public PasswordResetService(
            PasswordResetTokenDAO passwordResetTokenDAO,
            PasswordEncoder passwordEncoder,
            PasswordResetEmailSender emailSender) {
        this.passwordResetTokenDAO = passwordResetTokenDAO;
        this.passwordEncoder = passwordEncoder;
        this.emailSender = emailSender;
    }

    @Transactional
    public PasswordResetResponse requestPasswordReset(
            ForgotPasswordRequest request) {
        String configurationProblem = emailSender.configurationProblem();
        if (configurationProblem != null) {
            LOGGER.log(
                    Level.SEVERE,
                    "Password reset email service is not configured: {0}",
                    configurationProblem);
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Email service is not configured");
        }

        String email = normalizeEmail(request.email());
        ResetAccount account = passwordResetTokenDAO
                .findAccountForUpdate(email)
                .orElse(null);
        if (account == null || account.passwordHash() == null) {
            return new PasswordResetResponse(REQUEST_MESSAGE);
        }

        Instant now = Instant.now();
        if (passwordResetTokenDAO.countRequestsSince(
                account.userId(),
                now.minus(REQUEST_WINDOW)) >= MAX_REQUESTS_PER_HOUR) {
            return new PasswordResetResponse(REQUEST_MESSAGE);
        }

        String code = String.format(
                Locale.ROOT,
                "%06d",
                secureRandom.nextInt(1_000_000));
        passwordResetTokenDAO.invalidateUnused(account.userId());
        ResetToken token = passwordResetTokenDAO.insert(
                account.userId(),
                passwordEncoder.encode(code),
                now.plus(CODE_LIFETIME));
        try {
            emailSender.sendPasswordResetCode(email, code);
        } catch (MailException exception) {
            passwordResetTokenDAO.markUsed(token.tokenId());
            LOGGER.log(
                    Level.SEVERE,
                    "Password reset email delivery failed; mail error type: {0}",
                    exception.getClass().getSimpleName());
        }
        return new PasswordResetResponse(REQUEST_MESSAGE);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public PasswordResetResponse resetPassword(ResetPasswordRequest request) {
        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length
                > MAX_BCRYPT_PASSWORD_BYTES) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must not exceed 72 UTF-8 bytes.");
        }

        String email = normalizeEmail(request.email());
        ResetAccount account = passwordResetTokenDAO
                .findAccountForUpdate(email)
                .orElse(null);
        if (account == null || account.passwordHash() == null) {
            throw invalidCode();
        }

        ResetToken token = passwordResetTokenDAO
                .findLatestForUpdate(account.userId())
                .orElseThrow(this::invalidCode);
        if (token.attempts() >= MAX_CODE_ATTEMPTS) {
            throw tooManyAttempts();
        }
        if (token.usedAt() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This password reset code has already been used.");
        }
        if (!token.expiresAt().isAfter(Instant.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This password reset code has expired. Request a new one.");
        }
        if (!passwordEncoder.matches(request.code(), token.codeHash())) {
            passwordResetTokenDAO.incrementAttempts(token.tokenId());
            if (token.attempts() + 1 >= MAX_CODE_ATTEMPTS) {
                throw tooManyAttempts();
            }
            throw invalidCode();
        }

        if (!passwordResetTokenDAO.updatePassword(
                account.userId(),
                passwordEncoder.encode(request.newPassword()))) {
            throw invalidCode();
        }
        passwordResetTokenDAO.markUsed(token.tokenId());
        passwordResetTokenDAO.deleteSessions(account.userId());
        return new PasswordResetResponse(
                "Password updated. Please log in.");
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private ResponseStatusException invalidCode() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "The password reset code is invalid.");
    }

    private ResponseStatusException tooManyAttempts() {
        return new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Too many incorrect attempts. Request a new reset code.");
    }
}
