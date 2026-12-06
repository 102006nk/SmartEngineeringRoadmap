package com.smartengineering.backend.auth;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import com.smartengineering.backend.auth.UserAccountDAO.UserAccount;
import com.smartengineering.backend.auth.dto.AuthResponse;
import com.smartengineering.backend.auth.dto.LoginRequest;
import com.smartengineering.backend.auth.dto.RegisterRequest;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@org.springframework.context.annotation.Profile("!roadmap")
public class AuthService {

    private static final String INVALID_CREDENTIALS =
            "Email or password is incorrect.";
    private static final int MAX_BCRYPT_PASSWORD_BYTES = 72;

    private final UserAccountDAO userAccountDAO;
    private final PasswordEncoder passwordEncoder;
    private final SessionTokenService sessionTokenService;
    private final String dummyPasswordHash;

    public AuthService(
            UserAccountDAO userAccountDAO,
            PasswordEncoder passwordEncoder,
            SessionTokenService sessionTokenService) {
        this.userAccountDAO = userAccountDAO;
        this.passwordEncoder = passwordEncoder;
        this.sessionTokenService = sessionTokenService;
        this.dummyPasswordHash = passwordEncoder.encode(
                "invalid-account-timing-protection"
        );
    }

    public AuthResponse login(LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length
                > MAX_BCRYPT_PASSWORD_BYTES) {
            throw invalidCredentials();
        }
        String normalizedEmail = normalizeEmail(request.email());
        UserAccount account = userAccountDAO.findByEmail(normalizedEmail)
                .orElse(null);

        String encodedPassword = account == null
                ? dummyPasswordHash
                : account.passwordHash();
        if (!passwordEncoder.matches(request.password(), encodedPassword)
                || account == null) {
            throw invalidCredentials();
        }
        return issueSession(account);
    }

    public AuthResponse register(RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length
                > MAX_BCRYPT_PASSWORD_BYTES) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must not exceed 72 UTF-8 bytes."
            );
        }

        UserAccount account;
        try {
            account = userAccountDAO.insert(
                    request.name().trim(),
                    normalizeEmail(request.email()),
                    passwordEncoder.encode(request.password())
            );
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists."
            );
        }
        return issueSession(account);
    }

    public void logout(String authorizationHeader) {
        String token = bearerToken(authorizationHeader);
        if (token == null || !sessionTokenService.revoke(token)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "The session is no longer valid."
            );
        }
    }

    private AuthResponse issueSession(UserAccount account) {
        AuthenticatedUser user = new AuthenticatedUser(
                account.userId(),
                account.name(),
                account.email(),
                account.role()
        );
        SessionTokenService.IssuedToken token =
                sessionTokenService.issue(user);
        return new AuthResponse(
                token.value(),
                "Bearer",
                token.expiresAt(),
                new AuthResponse.UserProfile(
                        user.userId(),
                        user.name(),
                        user.email(),
                        user.role()
                )
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String bearerToken(String authorizationHeader) {
        if (authorizationHeader == null
                || !authorizationHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authorizationHeader.substring("Bearer ".length());
        return token.isBlank() ? null : token;
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                INVALID_CREDENTIALS
        );
    }
}
