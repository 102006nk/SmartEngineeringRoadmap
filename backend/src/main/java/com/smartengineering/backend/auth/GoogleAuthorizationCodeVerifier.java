package com.smartengineering.backend.auth;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.JsonParser;
import com.google.api.client.json.gson.GsonFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

@Component
public class GoogleAuthorizationCodeVerifier implements
        GoogleIdentityVerifier, GmailIdentityVerifier {
    private static final URI TOKEN_ENDPOINT =
            URI.create("https://oauth2.googleapis.com/token");
    private static final Set<String> ISSUERS =
            Set.of("accounts.google.com", "https://accounts.google.com");
    private static final Logger LOGGER =
            Logger.getLogger(GoogleAuthorizationCodeVerifier.class.getName());
    private static final java.util.regex.Pattern GOOGLE_CLIENT_ID_PATTERN =
            java.util.regex.Pattern.compile(
                    "[0-9]+-[A-Za-z0-9_-]+\\.apps\\.googleusercontent\\.com");

    private final String clientId;
    private final String clientSecret;
    private final HttpClient httpClient;
    private final URI tokenEndpoint;
    private final String clientIdSource;
    private volatile GoogleIdTokenVerifier idTokenVerifier;

    @Autowired
    public GoogleAuthorizationCodeVerifier(
            @Value("${google.oauth.client-id:${GOOGLE_OAUTH_CLIENT_ID:}}")
            String clientId,
            @Value("${google.oauth.client-secret:${GOOGLE_OAUTH_CLIENT_SECRET:}}")
            String clientSecret,
            Environment environment) {
        this(
                clientId,
                clientSecret,
                clientIdSource(environment),
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .build(),
                TOKEN_ENDPOINT);
    }

    GoogleAuthorizationCodeVerifier(String clientId, String clientSecret) {
        this(
                clientId,
                clientSecret,
                "explicit configuration",
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .build(),
                TOKEN_ENDPOINT);
    }

    GoogleAuthorizationCodeVerifier(
            String clientId,
            String clientSecret,
            HttpClient httpClient,
            URI tokenEndpoint) {
        this(clientId, clientSecret, "explicit configuration",
                httpClient, tokenEndpoint);
    }

    private GoogleAuthorizationCodeVerifier(
            String clientId,
            String clientSecret,
            String clientIdSource,
            HttpClient httpClient,
            URI tokenEndpoint) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.clientIdSource = clientIdSource;
        this.httpClient = httpClient;
        this.tokenEndpoint = tokenEndpoint;
        boolean validClientId = isValidClientId(clientId);
        boolean configuredSecret = isValidClientSecret(clientSecret);
        LOGGER.info(() -> "Google OAuth backend configuration source="
                + clientIdSource
                + " clientId=" + redactClientId(clientId)
                + " formatValid=" + validClientId
                + " backendSecretConfigured=" + configuredSecret);
    }

    @Override
    public VerifiedGoogleIdentity verify(GoogleAuthorizationRequest request) {
        validateRequest(request);
        TokenExchangeResponse tokenResponse = exchangeCode(request);
        GoogleIdToken.Payload payload = verifyIdToken(tokenResponse.idToken());
        return verifiedIdentity(payload, request.nonce());
    }

    @Override
    public VerifiedGmailIdentity verifyGmail(
            GoogleAuthorizationRequest request) {
        validateRequest(request);
        TokenExchangeResponse tokenResponse = exchangeCode(request);
        if (tokenResponse.accessToken() == null
                || tokenResponse.accessToken().isBlank()
                || tokenResponse.scope() == null
                || !java.util.Arrays.asList(tokenResponse.scope().split(" "))
                        .contains("https://www.googleapis.com/auth/gmail.metadata")
                || tokenResponse.expiresInSeconds() == null
                || tokenResponse.expiresInSeconds() <= 60) {
            throw invalidGoogleResponse();
        }
        VerifiedGoogleIdentity identity = verifiedIdentity(
                verifyIdToken(tokenResponse.idToken()),
                request.nonce());
        return new VerifiedGmailIdentity(
                identity.subject(),
                identity.email(),
                tokenResponse.accessToken(),
                tokenResponse.refreshToken(),
                tokenResponse.expiresInSeconds());
    }

    private void validateRequest(GoogleAuthorizationRequest request) {
        if (!isValidClientId(clientId)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Google OAuth client ID is missing or malformed on the backend.");
        }
        if (!isValidClientSecret(clientSecret)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Google OAuth client secret is missing or malformed on the backend.");
        }
        if (!clientId.equals(request.clientId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Google sign-in client ID does not match backend configuration.");
        }

        validateRedirectUri(request.redirectUri());
    }

    static VerifiedGoogleIdentity verifiedIdentity(
            GoogleIdToken.Payload payload,
            String expectedNonce) {
        Object nonceClaim = payload.get("nonce");
        if (!(nonceClaim instanceof String actualNonce)
                || !constantTimeEquals(actualNonce, expectedNonce)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Google ID token nonce did not match the authorization request.");
        }

        String subject = payload.getSubject();
        String email = payload.getEmail();
        Boolean emailVerified = payload.getEmailVerified();
        if (subject == null || subject.isBlank() || email == null || email.isBlank()
                || !Boolean.TRUE.equals(emailVerified)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Google account must provide a verified email and subject.");
        }

        Object hostedDomainClaim = payload.get("hd");
        Object nameClaim = payload.get("name");
        Object pictureClaim = payload.get("picture");
        return new VerifiedGoogleIdentity(
                subject,
                email,
                nameClaim instanceof String name ? name : null,
                true,
                hostedDomainClaim instanceof String hostedDomain
                        ? hostedDomain
                        : null,
                trustedGooglePicture(pictureClaim));
    }

    private static String trustedGooglePicture(Object claim) {
        if (!(claim instanceof String picture)) {
            return null;
        }
        try {
            URI uri = URI.create(picture);
            String host = uri.getHost();
            return "https".equalsIgnoreCase(uri.getScheme())
                    && host != null
                    && (host.equals("googleusercontent.com")
                    || host.endsWith(".googleusercontent.com"))
                    && uri.getRawUserInfo() == null
                    && uri.getRawFragment() == null
                    ? picture
                    : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private TokenExchangeResponse exchangeCode(
            GoogleAuthorizationRequest request) {
        URI redirectUri = validateRedirectUri(request.redirectUri());
        String form = form(Map.of(
                "grant_type", "authorization_code",
                "code", request.code(),
                "client_id", clientId,
                "client_secret", clientSecret,
                "redirect_uri", redirectUri.toString(),
                "code_verifier", request.codeVerifier()));
        HttpRequest httpRequest = HttpRequest.newBuilder(tokenEndpoint)
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        try {
            HttpResponse<String> response = httpClient.send(httpRequest,
                    HttpResponse.BodyHandlers.ofString(
                            StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                String providerError = providerErrorCode(response.body());
                LOGGER.warning("Google OAuth authorization-code exchange was "
                        + "rejected; HTTP status=" + response.statusCode()
                        + " providerError=" + providerError);
                throw new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Google authorization-code exchange was rejected by Google "
                                + "(HTTP " + response.statusCode()
                                + ", error=" + providerError
                                + "). Check the client ID, backend client secret, "
                                + "callback URI, and PKCE verifier.");
            }
            Object tokenResponse;
            try (JsonParser parser = GsonFactory.getDefaultInstance()
                    .createJsonParser(response.body())) {
                tokenResponse = parser.parseAndClose(Object.class);
            } catch (IOException | RuntimeException exception) {
                throw invalidGoogleResponse();
            }
            if (!(tokenResponse instanceof Map<?, ?> tokenMap)
                    || !(tokenMap.get("id_token") instanceof String idToken)
                    || idToken.isBlank()) {
                throw invalidGoogleResponse();
            }
            Object expiresIn = tokenMap.get("expires_in");
            Long expiresInSeconds = expiresIn instanceof Number number
                    ? number.longValue()
                    : null;
            return new TokenExchangeResponse(
                    idToken,
                    stringValue(tokenMap.get("access_token")),
                    stringValue(tokenMap.get("refresh_token")),
                    stringValue(tokenMap.get("scope")),
                    expiresInSeconds);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Google sign-in was interrupted. Please try again.");
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Google sign-in is temporarily unavailable.");
        }
    }

    private static String stringValue(Object value) {
        return value instanceof String string ? string : null;
    }

    private static String providerErrorCode(String responseBody) {
        try (JsonParser parser = GsonFactory.getDefaultInstance()
                .createJsonParser(responseBody)) {
            Object response = parser.parseAndClose(Object.class);
            if (response instanceof Map<?, ?> values
                    && values.get("error") instanceof String error
                    && error.matches("[A-Za-z0-9_-]{1,40}")) {
                return error;
            }
        } catch (IOException | RuntimeException ignored) {
            // Never expose or log the full provider response body.
        }
        return "unknown";
    }

    private GoogleIdToken.Payload verifyIdToken(String idToken) {
        GoogleIdToken verified;
        try {
            verified = idTokenVerifier().verify(idToken);
        } catch (GeneralSecurityException
                 | IOException
                 | IllegalArgumentException exception) {
            LOGGER.warning("Google ID-token signature or claim verification failed; "
                    + "exceptionType=" + exception.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Google ID token failed signature, audience, issuer, or "
                            + "expiry verification.");
        }
        if (verified == null
                || verified.getPayload().getIssuer() == null
                || !ISSUERS.contains(verified.getPayload().getIssuer())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Google ID token has an invalid issuer.");
        }
        return verified.getPayload();
    }

    private GoogleIdTokenVerifier idTokenVerifier()
            throws GeneralSecurityException, IOException {
        GoogleIdTokenVerifier current = idTokenVerifier;
        if (current == null) {
            synchronized (this) {
                current = idTokenVerifier;
                if (current == null) {
                    current = new GoogleIdTokenVerifier.Builder(
                            GoogleNetHttpTransport.newTrustedTransport(),
                            GsonFactory.getDefaultInstance())
                            .setAudience(List.of(clientId))
                            .build();
                    idTokenVerifier = current;
                }
            }
        }
        return current;
    }

    static boolean isValidClientId(String value) {
        return value != null
                && value.equals(value.trim())
                && GOOGLE_CLIENT_ID_PATTERN.matcher(value).matches()
                && !value.toLowerCase(java.util.Locale.ROOT).contains("placeholder");
    }

    static boolean isValidClientSecret(String value) {
        if (value == null || value.isBlank() || !value.equals(value.trim())) {
            return false;
        }
        return value.chars().noneMatch(Character::isWhitespace)
                && !value.toLowerCase(java.util.Locale.ROOT).contains("placeholder")
                && !value.startsWith("<");
    }

    private static String clientIdSource(Environment environment) {
        if (environment.getProperty("GOOGLE_OAUTH_CLIENT_ID") != null
                && !environment.getProperty("GOOGLE_OAUTH_CLIENT_ID").isBlank()) {
            return "environment GOOGLE_OAUTH_CLIENT_ID";
        }
        if (environment.getProperty("google.oauth.client-id") != null
                && !environment.getProperty("google.oauth.client-id").isBlank()) {
            return "Spring property google.oauth.client-id";
        }
        return "unset";
    }

    private static String redactClientId(String value) {
        if (!isValidClientId(value)) {
            return value == null || value.isBlank() ? "<unset>" : "<malformed>";
        }
        return value.substring(0, 4) + "..."
                + value.substring(value.length() - 11);
    }

    private static URI validateRedirectUri(String redirectUri) {
        try {
            URI uri = URI.create(redirectUri);
            String host = uri.getHost();
            boolean loopbackHost = "127.0.0.1".equals(host)
                    || "localhost".equalsIgnoreCase(host)
                    || "::1".equals(host);
            if (!"http".equalsIgnoreCase(uri.getScheme()) || !loopbackHost
                    || uri.getPort() < 1 || uri.getPort() > 65535
                    || uri.getRawUserInfo() != null
                    || uri.getRawQuery() != null
                    || uri.getRawFragment() != null
                    || !"/oauth2/callback".equals(uri.getPath())) {
                throw invalidCallbackUri();
            }
            return uri;
        } catch (IllegalArgumentException exception) {
            throw invalidCallbackUri();
        }
    }

    private static ResponseStatusException invalidCallbackUri() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Google sign-in callback is invalid.");
    }

    private static String form(Map<String, String> values) {
        return values.entrySet().stream()
                .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(java.util.stream.Collectors.joining("&"));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static boolean constantTimeEquals(String left, String right) {
        return MessageDigest.isEqual(
                left.getBytes(StandardCharsets.UTF_8),
                right.getBytes(StandardCharsets.UTF_8));
    }

    private static ResponseStatusException invalidGoogleResponse() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "Google sign-in could not be verified.");
    }

    record TokenExchangeResponse(
            String idToken,
            String accessToken,
            String refreshToken,
            String scope,
            Long expiresInSeconds) {
    }
}
