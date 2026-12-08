package com.smartengineering.backend.auth;

import com.smartengineering.backend.auth.dto.AuthResponse;
import com.smartengineering.backend.auth.dto.ForgotPasswordRequest;
import com.smartengineering.backend.auth.dto.LoginRequest;
import com.smartengineering.backend.auth.dto.PasswordResetResponse;
import com.smartengineering.backend.auth.dto.RegisterRequest;
import com.smartengineering.backend.auth.dto.ResetPasswordRequest;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@org.springframework.context.annotation.Profile("!roadmap")
public class AuthController {

    private final AuthService authService;
    private final GoogleIdentityVerifier googleIdentityVerifier;
    private final GitHubIdentityVerifier gitHubIdentityVerifier;
    private final GmailIdentityVerifier gmailIdentityVerifier;
    private final GmailConnectionService gmailConnectionService;
    private final PasswordResetService passwordResetService;

    public AuthController(
            AuthService authService,
            GoogleIdentityVerifier googleIdentityVerifier,
            GitHubIdentityVerifier gitHubIdentityVerifier,
            GmailIdentityVerifier gmailIdentityVerifier,
            GmailConnectionService gmailConnectionService,
            PasswordResetService passwordResetService) {
        this.authService = authService;
        this.googleIdentityVerifier = googleIdentityVerifier;
        this.gitHubIdentityVerifier = gitHubIdentityVerifier;
        this.gmailIdentityVerifier = gmailIdentityVerifier;
        this.gmailConnectionService = gmailConnectionService;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.register(request));
    }

    @PostMapping("/forgot-password")
    public PasswordResetResponse forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {
        return passwordResetService.requestPasswordReset(request);
    }

    @PostMapping("/reset-password")
    public PasswordResetResponse resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {
        return passwordResetService.resetPassword(request);
    }

    @PostMapping("/google")
    public AuthResponse googleLogin(
            @Valid @RequestBody GoogleAuthorizationRequest request) {
        return authService.loginWithGoogle(googleIdentityVerifier.verify(request));
    }

    @PostMapping("/github")
    public AuthResponse githubLogin(
            @Valid @RequestBody GitHubAuthorizationRequest request) {
        return authService.loginWithGitHub(
                gitHubIdentityVerifier.verify(request));
    }

    @PostMapping("/github/connect")
    public GitHubConnectionResponse connectGitHub(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody GitHubAuthorizationRequest request) {
        return authService.connectGitHub(
                user.userId(),
                gitHubIdentityVerifier.verify(request));
    }

    @GetMapping("/github")
    public GitHubConnectionResponse githubStatus(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return authService.gitHubConnectionStatus(user.userId());
    }

    @DeleteMapping("/github")
    public ResponseEntity<Void> disconnectGitHub(
            @AuthenticationPrincipal AuthenticatedUser user) {
        authService.disconnectGitHub(user.userId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/gmail")
    public GmailConnectionResponse connectGmail(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody GoogleAuthorizationRequest request) {
        requireStudent(user);
        return gmailConnectionService.connect(
                user.userId(),
                gmailIdentityVerifier.verifyGmail(request));
    }

    @GetMapping("/gmail")
    public GmailConnectionResponse gmailStatus(
            @AuthenticationPrincipal AuthenticatedUser user) {
        requireStudent(user);
        return gmailConnectionService.status(user.userId());
    }

    @DeleteMapping("/gmail")
    public ResponseEntity<Void> disconnectGmail(
            @AuthenticationPrincipal AuthenticatedUser user) {
        requireStudent(user);
        gmailConnectionService.disconnect(user.userId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/session")
    public AuthResponse.UserProfile currentSession(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return new AuthResponse.UserProfile(
                user.userId(),
                user.name(),
                user.email(),
                user.role(),
                authService.avatarUrlForUser(user.userId())
        );
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        authService.logout(authorization);
        return ResponseEntity.noContent().build();
    }

    private static void requireStudent(AuthenticatedUser user) {
        if (user == null || !"STUDENT".equals(user.role())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Gmail can only be connected to student accounts.");
        }
    }
}
