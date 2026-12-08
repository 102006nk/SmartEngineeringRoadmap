package com.smartengineering.backend.auth;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
@org.springframework.context.annotation.Profile("!roadmap")
public class GmailConnectionService {
    private static final long EXPIRY_SKEW_SECONDS = 60;

    private final GmailConnectionDAO connectionDAO;
    private final OAuthTokenEncryptionService encryptionService;
    private final GmailTokenClient tokenClient;

    public GmailConnectionService(
            GmailConnectionDAO connectionDAO,
            OAuthTokenEncryptionService encryptionService,
            GmailTokenClient tokenClient) {
        this.connectionDAO = connectionDAO;
        this.encryptionService = encryptionService;
        this.tokenClient = tokenClient;
    }

    @Transactional
    public GmailConnectionResponse connect(
            long userId,
            VerifiedGmailIdentity identity) {
        if (identity == null
                || identity.subject() == null
                || identity.subject().isBlank()
                || identity.email() == null
                || identity.email().isBlank()
                || identity.accessToken() == null
                || identity.accessToken().isBlank()
                || identity.expiresInSeconds() == null
                || identity.expiresInSeconds() <= EXPIRY_SKEW_SECONDS) {
            throw invalidIdentity();
        }

        Long linkedUserId = connectionDAO
                .findUserIdByGoogleSubject(identity.subject())
                .orElse(null);
        if (linkedUserId != null && linkedUserId != userId) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This Google account is already connected to another Pathfinder account.");
        }

        GmailConnectionDAO.Connection existing = connectionDAO
                .findByUserId(userId)
                .orElse(null);
        String refreshToken = identity.refreshToken();
        if (refreshToken == null || refreshToken.isBlank()) {
            if (existing == null
                    || !existing.subject().equals(identity.subject())) {
                throw invalidIdentity();
            }
            refreshToken = encryptionService.decrypt(
                    existing.encryptedRefreshToken());
        }

        Instant expiresAt = Instant.now()
                .plusSeconds(identity.expiresInSeconds());
        String encryptedAccessToken =
                encryptionService.encrypt(identity.accessToken());
        String encryptedRefreshToken =
                encryptionService.encrypt(refreshToken);
        if (existing == null) {
            connectionDAO.insert(
                    userId,
                    identity.subject(),
                    identity.email(),
                    encryptedAccessToken,
                    encryptedRefreshToken,
                    expiresAt);
        } else {
            connectionDAO.update(
                    userId,
                    identity.subject(),
                    identity.email(),
                    encryptedAccessToken,
                    encryptedRefreshToken,
                    expiresAt);
        }
        return new GmailConnectionResponse(true, identity.email());
    }

    @Transactional
    public GmailConnectionResponse status(long userId) {
        GmailConnectionDAO.Connection connection = connectionDAO
                .findByUserId(userId)
                .orElse(null);
        if (connection == null) {
            return new GmailConnectionResponse(false, null);
        }
        if (!connection.expiresAt().isAfter(
                Instant.now().plusSeconds(EXPIRY_SKEW_SECONDS))) {
            try {
                String refreshToken = encryptionService.decrypt(
                        connection.encryptedRefreshToken());
                GmailRefreshedToken refreshed =
                        tokenClient.refresh(refreshToken);
                if (refreshed.accessToken() == null
                        || refreshed.accessToken().isBlank()
                        || refreshed.expiresInSeconds() <= EXPIRY_SKEW_SECONDS) {
                    throw new ResponseStatusException(
                            HttpStatus.SERVICE_UNAVAILABLE,
                            "Google did not return a usable Gmail access token.");
                }
                String encryptedRefreshToken =
                        refreshed.refreshToken() == null
                                || refreshed.refreshToken().isBlank()
                                ? connection.encryptedRefreshToken()
                                : encryptionService.encrypt(
                                        refreshed.refreshToken());
                connectionDAO.updateRefreshedTokens(
                        userId,
                        encryptionService.encrypt(refreshed.accessToken()),
                        encryptedRefreshToken,
                        Instant.now().plusSeconds(
                                refreshed.expiresInSeconds()));
            } catch (ResponseStatusException exception) {
                if (exception.getStatusCode() == HttpStatus.UNAUTHORIZED
                        || exception.getStatusCode() == HttpStatus.BAD_REQUEST) {
                    connectionDAO.delete(userId);
                    return new GmailConnectionResponse(false, null);
                }
                throw exception;
            }
        }
        return new GmailConnectionResponse(true, connection.email());
    }

    @Transactional
    public void disconnect(long userId) {
        GmailConnectionDAO.Connection connection = connectionDAO
                .findByUserId(userId)
                .orElse(null);
        if (connection == null) {
            return;
        }
        tokenClient.revoke(encryptionService.decrypt(
                connection.encryptedRefreshToken()));
        connectionDAO.delete(userId);
    }

    private static ResponseStatusException invalidIdentity() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Google Gmail authorization could not be verified.");
    }
}
