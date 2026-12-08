package com.smartengineering.backend.auth;

import com.google.api.client.json.JsonParser;
import com.google.api.client.json.gson.GsonFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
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
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@org.springframework.context.annotation.Profile("!roadmap")
public class GoogleGmailTokenClient implements GmailTokenClient {
    private static final URI TOKEN_ENDPOINT =
            URI.create("https://oauth2.googleapis.com/token");
    private static final URI REVOCATION_ENDPOINT =
            URI.create("https://oauth2.googleapis.com/revoke");

    private final String clientId;
    private final String clientSecret;
    private final HttpClient httpClient;
    private final URI tokenEndpoint;
    private final URI revocationEndpoint;

    @Autowired
    public GoogleGmailTokenClient(
            @Value("${google.oauth.client-id:${GOOGLE_OAUTH_CLIENT_ID:}}")
            String clientId,
            @Value("${google.oauth.client-secret:${GOOGLE_OAUTH_CLIENT_SECRET:}}")
            String clientSecret) {
        this(
                clientId,
                clientSecret,
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .build(),
                TOKEN_ENDPOINT,
                REVOCATION_ENDPOINT);
    }

    GoogleGmailTokenClient(
            String clientId,
            String clientSecret,
            HttpClient httpClient,
            URI tokenEndpoint,
            URI revocationEndpoint) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.httpClient = httpClient;
        this.tokenEndpoint = tokenEndpoint;
        this.revocationEndpoint = revocationEndpoint;
    }

    @Override
    public GmailRefreshedToken refresh(String refreshToken) {
        validateConfiguration();
        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put("grant_type", "refresh_token");
        parameters.put("refresh_token", refreshToken);
        parameters.put("client_id", clientId);
        parameters.put("client_secret", clientSecret);
        Map<?, ?> response = sendForm(tokenEndpoint, parameters, false);
        Object accessToken = response.get("access_token");
        Object rotatedRefreshToken = response.get("refresh_token");
        Object expiresIn = response.get("expires_in");
        if (!(accessToken instanceof String token)
                || token.isBlank()
                || !(expiresIn instanceof Number expiration)) {
            throw unavailable();
        }
        return new GmailRefreshedToken(
                token,
                rotatedRefreshToken instanceof String rotatedToken
                        ? rotatedToken
                        : null,
                expiration.longValue());
    }

    @Override
    public void revoke(String token) {
        Map<String, String> parameters = Map.of("token", token);
        sendForm(revocationEndpoint, parameters, true);
    }

    private Map<?, ?> sendForm(
            URI endpoint,
            Map<String, String> parameters,
            boolean tolerateInvalidToken) {
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form(parameters)))
                .build();
        try {
            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                if (tolerateInvalidToken
                        && (response.statusCode() == 400
                        || response.statusCode() == 401)) {
                    return Map.of();
                }
                if (!tolerateInvalidToken
                        && isInvalidGrant(response.body())) {
                    throw new ResponseStatusException(
                            HttpStatus.UNAUTHORIZED,
                            "Google Gmail authorization was revoked or expired.");
                }
                throw unavailable();
            }
            if (response.body().isBlank()) {
                return Map.of();
            }
            try (JsonParser parser = GsonFactory.getDefaultInstance()
                    .createJsonParser(response.body())) {
                Object value = parser.parseAndClose(Object.class);
                if (value instanceof Map<?, ?> map) {
                    return map;
                }
                throw unavailable();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Google Gmail authorization was interrupted.");
        } catch (IOException exception) {
            throw unavailable();
        }
    }

    private void validateConfiguration() {
        if (!GoogleAuthorizationCodeVerifier.isValidClientId(clientId)
                || !GoogleAuthorizationCodeVerifier.isValidClientSecret(
                        clientSecret)) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Google OAuth is not configured on the backend.");
        }
    }

    private static boolean isInvalidGrant(String body) {
        try (JsonParser parser = GsonFactory.getDefaultInstance()
                .createJsonParser(body)) {
            Object value = parser.parseAndClose(Object.class);
            return value instanceof Map<?, ?> map
                    && "invalid_grant".equals(map.get("error"));
        } catch (IOException | RuntimeException exception) {
            return false;
        }
    }

    private static String form(Map<String, String> values) {
        return values.entrySet().stream()
                .map(entry -> encode(entry.getKey()) + "="
                        + encode(entry.getValue()))
                .collect(java.util.stream.Collectors.joining("&"));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Google Gmail authorization service is temporarily unavailable.");
    }
}
