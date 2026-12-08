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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@org.springframework.context.annotation.Profile("!roadmap")
public class AuthService {

    private static final String INVALID_CREDENTIALS =
            "Email or password is incorrect.";
    private static final int MAX_BCRYPT_PASSWORD_BYTES = 72;

    private final UserAccountDAO userAccountDAO;
    private final GoogleIdentityDAO googleIdentityDAO;
    private final GitHubIdentityDAO gitHubIdentityDAO;
    private final OAuthTokenEncryptionService tokenEncryptionService;
    private final GitHubTokenRevoker gitHubTokenRevoker;
    private final PasswordEncoder passwordEncoder;
    private final SessionTokenService sessionTokenService;
    private final String dummyPasswordHash;

    public AuthService(
            UserAccountDAO userAccountDAO,
            GoogleIdentityDAO googleIdentityDAO,
            GitHubIdentityDAO gitHubIdentityDAO,
            OAuthTokenEncryptionService tokenEncryptionService,
            GitHubTokenRevoker gitHubTokenRevoker,
            PasswordEncoder passwordEncoder,
            SessionTokenService sessionTokenService) {
        this.userAccountDAO = userAccountDAO;
        this.googleIdentityDAO = googleIdentityDAO;
        this.gitHubIdentityDAO = gitHubIdentityDAO;
        this.tokenEncryptionService = tokenEncryptionService;
        this.gitHubTokenRevoker = gitHubTokenRevoker;
        this.passwordEncoder = passwordEncoder;
        this.sessionTokenService = sessionTokenService;
        this.dummyPasswordHash = passwordEncoder.encode(
                "invalid-account-timing-protection"
        );
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        UserAccount account = userAccountDAO.findByEmail(normalizedEmail)
                .orElse(null);

        String encodedPassword = account == null || account.passwordHash() == null
                ? dummyPasswordHash
                : account.passwordHash();
        boolean passwordMatches =
                request.password().getBytes(StandardCharsets.UTF_8).length
                        <= MAX_BCRYPT_PASSWORD_BYTES
                        && passwordEncoder.matches(
                                request.password(),
                                encodedPassword);
        if (account == null) {
            throw invalidCredentials();
        }
        if (account.passwordHash() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This account was created with Google or GitHub. Please use that button");
        }
        if (!passwordMatches) {
            throw invalidCredentials();
        }
        return issueSession(account);
    }

    @Transactional
    public AuthResponse loginWithGoogle(VerifiedGoogleIdentity identity) {
        if (identity == null || !identity.emailVerified()
                || identity.subject() == null || identity.subject().isBlank()
                || identity.subject().length() > 255
                || !isValidGoogleEmail(identity.email())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Google sign-in could not be verified."
            );
        }
        String email = normalizeEmail(identity.email());
        UserAccount account = googleIdentityDAO
                .findAccountBySubject(identity.subject())
                .orElse(null);

        if (account == null) {
            account = userAccountDAO.findByEmail(email).orElse(null);
            if (account != null) {
                if (!"STUDENT".equals(account.role())) {
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "Google sign-in is only available for student accounts."
                    );
                }
                if (!hasAuthoritativeEmail(identity)) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "This Google account matches an existing account. Sign in with your email and password."
                    );
                }
                String linkedSubject = googleIdentityDAO
                        .findSubjectByUserId(account.userId())
                        .orElse(null);
                if (linkedSubject != null
                        && !linkedSubject.equals(identity.subject())) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "A different Google account is already linked."
                    );
                }
            } else {
                account = userAccountDAO.insert(
                        displayName(identity, email),
                        email,
                        null
                );
            }

            if (googleIdentityDAO.findSubjectByUserId(account.userId()).isEmpty()) {
                googleIdentityDAO.link(
                        account.userId(),
                        identity.subject(),
                        identity.picture());
            }
        }

        googleIdentityDAO.updateAvatar(account.userId(), identity.picture());

        if (!"STUDENT".equals(account.role())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Google sign-in is only available for student accounts."
            );
        }
        return issueSession(account);
    }

    @Transactional
    public AuthResponse loginWithGitHub(VerifiedGitHubIdentity identity) {
        if (identity == null
                || identity.subject() == null
                || identity.subject().isBlank()
                || identity.subject().length() > 128
                || identity.login() == null
                || identity.login().isBlank()
                || identity.accessToken() == null
                || identity.accessToken().isBlank()
                || !isValidGoogleEmail(identity.email())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "GitHub sign-in could not be verified."
            );
        }
        String email = normalizeEmail(identity.email());
        UserAccount account = gitHubIdentityDAO
                .findAccountBySubject(identity.subject())
                .orElse(null);

        if (account == null) {
            account = userAccountDAO.findByEmail(email).orElse(null);
            if (account != null && !"STUDENT".equals(account.role())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "GitHub sign-in is only available for student accounts."
                );
            }
            if (account == null) {
                account = userAccountDAO.insert(
                        externalDisplayName(identity.name(), identity.login()),
                        email,
                        null);
            }

            String linkedSubject = gitHubIdentityDAO
                    .findSubjectByUserId(account.userId())
                    .orElse(null);
            if (linkedSubject != null
                    && !linkedSubject.equals(identity.subject())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A different GitHub account is already linked.");
            }
        }

        String encryptedToken =
                tokenEncryptionService.encrypt(identity.accessToken());
        String linkedSubject = gitHubIdentityDAO
                .findSubjectByUserId(account.userId())
                .orElse(null);
        if (linkedSubject == null) {
            gitHubIdentityDAO.link(
                    account.userId(),
                    identity.subject(),
                    identity.login(),
                    email,
                    identity.avatarUrl(),
                    encryptedToken);
        } else {
            gitHubIdentityDAO.updateConnectionDetails(
                    account.userId(),
                    identity.login(),
                    email,
                    identity.avatarUrl(),
                    encryptedToken);
        }

        if (!"STUDENT".equals(account.role())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "GitHub sign-in is only available for student accounts.");
        }
        return issueSession(account);
    }

    @Transactional
    public GitHubConnectionResponse connectGitHub(
            long userId,
            VerifiedGitHubIdentity identity) {
        validateGitHubIdentity(identity);
        UserAccount account = userAccountDAO.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "The Pathfinder account could not be found."));
        if (!"STUDENT".equals(account.role())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "GitHub can only be connected to student accounts.");
        }

        UserAccount identityOwner = gitHubIdentityDAO
                .findAccountBySubject(identity.subject())
                .orElse(null);
        if (identityOwner != null && identityOwner.userId() != userId) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This GitHub account is already linked to another Pathfinder account.");
        }
        String linkedSubject = gitHubIdentityDAO
                .findSubjectByUserId(userId)
                .orElse(null);
        if (linkedSubject != null
                && !linkedSubject.equals(identity.subject())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A different GitHub account is already linked.");
        }
        String encryptedToken =
                tokenEncryptionService.encrypt(identity.accessToken());
        if (linkedSubject == null) {
            gitHubIdentityDAO.link(
                    userId,
                    identity.subject(),
                    identity.login(),
                    normalizeEmail(identity.email()),
                    identity.avatarUrl(),
                    encryptedToken);
        } else {
            gitHubIdentityDAO.updateConnectionDetails(
                    userId,
                    identity.login(),
                    normalizeEmail(identity.email()),
                    identity.avatarUrl(),
                    encryptedToken);
        }
        return new GitHubConnectionResponse(
                true,
                identity.login(),
                normalizeEmail(identity.email()));
    }

    public GitHubConnectionResponse gitHubConnectionStatus(long userId) {
        return gitHubIdentityDAO.findConnectionByUserId(userId)
                .orElseGet(GitHubConnectionResponse::disconnected);
    }

    public String avatarUrlForUser(long userId) {
        return googleIdentityDAO.findAvatarByUserId(userId)
                .orElseGet(() -> gitHubIdentityDAO
                        .findAvatarByUserId(userId)
                        .orElse(null));
    }

    @Transactional
    public void disconnectGitHub(long userId) {
        UserAccount account = userAccountDAO.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "The Pathfinder account could not be found."));
        if (account.passwordHash() == null
                && googleIdentityDAO.findSubjectByUserId(userId).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Add another sign-in method before disconnecting GitHub.");
        }
        gitHubIdentityDAO.findEncryptedAccessToken(userId)
                .ifPresent(encryptedToken -> gitHubTokenRevoker.revoke(
                        tokenEncryptionService.decrypt(encryptedToken)));
        gitHubIdentityDAO.unlink(userId);
    }

    private void validateGitHubIdentity(VerifiedGitHubIdentity identity) {
        if (identity == null
                || identity.subject() == null
                || identity.subject().isBlank()
                || identity.subject().length() > 128
                || identity.login() == null
                || identity.login().isBlank()
                || identity.accessToken() == null
                || identity.accessToken().isBlank()
                || !isValidGoogleEmail(identity.email())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "GitHub sign-in could not be verified.");
        }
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
                        user.role(),
                        avatarUrlForUser(user.userId())
                )
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private boolean hasAuthoritativeEmail(VerifiedGoogleIdentity identity) {
        if (!identity.emailVerified()) {
            return false;
        }
        String email = normalizeEmail(identity.email());
        if (email.endsWith("@gmail.com")) {
            return true;
        }
        if (identity.hostedDomain() == null || identity.hostedDomain().isBlank()) {
            return false;
        }
        String emailDomain = email.substring(email.lastIndexOf('@') + 1);
        return emailDomain.equalsIgnoreCase(identity.hostedDomain().trim());
    }

    private boolean isValidGoogleEmail(String email) {
        if (email == null || email.isBlank() || email.length() > 150) {
            return false;
        }
        int atIndex = email.indexOf('@');
        return atIndex > 0
                && atIndex == email.lastIndexOf('@')
                && atIndex < email.length() - 1
                && email.chars().noneMatch(Character::isWhitespace);
    }

    private String displayName(VerifiedGoogleIdentity identity, String email) {
        String name = identity.name();
        if (name == null || name.isBlank()) {
            name = email.substring(0, email.indexOf('@'));
        }
        String normalized = name.trim();
        return normalized.length() > 100 ? normalized.substring(0, 100) : normalized;
    }

    private String externalDisplayName(String name, String fallback) {
        String selected = name == null || name.isBlank() ? fallback : name;
        String normalized = selected.trim();
        return normalized.length() > 100
                ? normalized.substring(0, 100)
                : normalized;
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
                INVALID_CREDENTIALS);
    }

}
