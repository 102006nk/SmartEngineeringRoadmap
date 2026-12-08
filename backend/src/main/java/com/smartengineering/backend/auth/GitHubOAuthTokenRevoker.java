package com.smartengineering.backend.auth;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

@Component
@org.springframework.context.annotation.Profile("!roadmap")
public class GitHubOAuthTokenRevoker implements GitHubTokenRevoker {
    private final String clientId;
    private final String clientSecret;
    private final HttpClient httpClient;
    private final URI apiBase;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public GitHubOAuthTokenRevoker(
            @Value("${github.oauth.client-id:${GITHUB_OAUTH_CLIENT_ID:}}")
            String clientId,
            @Value("${github.oauth.client-secret:${GITHUB_OAUTH_CLIENT_SECRET:}}")
            String clientSecret) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.apiBase = URI.create("https://api.github.com");
    }

    GitHubOAuthTokenRevoker(
            String clientId,
            String clientSecret,
            HttpClient httpClient,
            URI apiBase) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.httpClient = httpClient;
        this.apiBase = apiBase;
    }

    @Override
    public void revoke(String accessToken) {
        if (!validCredential(clientId) || !validCredential(clientSecret)) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "GitHub OAuth is not configured on the backend.");
        }
        String basic = Base64.getEncoder().encodeToString(
                (clientId + ":" + clientSecret)
                        .getBytes(StandardCharsets.UTF_8));
        URI endpoint = URI.create(
                apiBase.toString().replaceAll("/+$", "")
                        + "/applications/"
                        + URLEncoder.encode(clientId, StandardCharsets.UTF_8)
                        + "/grant");
        String body;
        try {
            body = objectMapper.writeValueAsString(
                    java.util.Map.of("access_token", accessToken));
        } catch (JsonProcessingException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "GitHub authorization could not be revoked.");
        }
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("Authorization", "Basic " + basic)
                .header("Content-Type", "application/json")
                .method(
                        "DELETE",
                        HttpRequest.BodyPublishers.ofString(body))
                .build();
        try {
            HttpResponse<Void> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() != 204
                    && response.statusCode() != 404) {
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "GitHub authorization could not be revoked.");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "GitHub authorization revocation was interrupted.");
        } catch (java.io.IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "GitHub authorization service is temporarily unavailable.");
        }
    }

    private static boolean validCredential(String value) {
        return value != null
                && value.matches("[A-Za-z0-9._-]{8,128}")
                && !value.toLowerCase(java.util.Locale.ROOT)
                        .contains("placeholder");
    }
}
