package com.smartengineering.backend.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.core.env.Environment;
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
import java.util.logging.Level;
import java.util.logging.Logger;

@Component
@org.springframework.context.annotation.Profile("!roadmap")
public class GitHubAuthorizationCodeVerifier implements GitHubIdentityVerifier {
    private static final URI TOKEN_ENDPOINT =
            URI.create("https://github.com/login/oauth/access_token");
    private static final URI USER_ENDPOINT =
            URI.create("https://api.github.com/user");
    private static final URI EMAILS_ENDPOINT =
            URI.create("https://api.github.com/user/emails");
    private static final Logger LOGGER =
            Logger.getLogger(GitHubAuthorizationCodeVerifier.class.getName());

    private final String clientId;
    private final String clientSecret;
    private final String clientIdSource;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final URI tokenEndpoint;
    private final URI userEndpoint;
    private final URI emailsEndpoint;

    @Autowired
    public GitHubAuthorizationCodeVerifier(
            @Value("${github.oauth.client-id:${GITHUB_OAUTH_CLIENT_ID:}}")
            String clientId,
            @Value("${github.oauth.client-secret:${GITHUB_OAUTH_CLIENT_SECRET:}}")
            String clientSecret,
            Environment environment) {
        this(
                clientId,
                clientSecret,
                clientIdSource(environment),
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .build(),
                TOKEN_ENDPOINT,
                USER_ENDPOINT,
                EMAILS_ENDPOINT);
    }

    GitHubAuthorizationCodeVerifier(
            String clientId,
            String clientSecret,
            HttpClient httpClient,
            URI tokenEndpoint,
            URI userEndpoint,
            URI emailsEndpoint) {
        this(
                clientId,
                clientSecret,
                "explicit configuration",
                httpClient,
                tokenEndpoint,
                userEndpoint,
                emailsEndpoint);
    }

    private GitHubAuthorizationCodeVerifier(
            String clientId,
            String clientSecret,
            String clientIdSource,
            HttpClient httpClient,
            URI tokenEndpoint,
            URI userEndpoint,
            URI emailsEndpoint) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.clientIdSource = clientIdSource;
        this.httpClient = httpClient;
        this.objectMapper = new ObjectMapper();
        this.tokenEndpoint = tokenEndpoint;
        this.userEndpoint = userEndpoint;
        this.emailsEndpoint = emailsEndpoint;
        LOGGER.info(() -> "GitHub OAuth backend configuration source="
                + clientIdSource
                + " clientId=" + redactClientId(clientId)
                + " formatValid=" + validCredential(clientId)
                + " backendSecretConfigured="
                + validCredential(clientSecret));
    }

    @Override
    public VerifiedGitHubIdentity verify(GitHubAuthorizationRequest request) {
        if (!validCredential(clientId) || !validCredential(clientSecret)) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "GitHub OAuth is not configured on the backend.");
        }
        if (!clientId.equals(request.clientId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "GitHub client ID does not match backend configuration.");
        }

        URI redirectUri = validateRedirectUri(request.redirectUri());
        String accessToken = exchangeCode(request, redirectUri);
        JsonNode profile = fetchJson(userEndpoint, accessToken);
        JsonNode emails = fetchJson(emailsEndpoint, accessToken);
        String email = verifiedPrimaryEmail(emails);
        String subject = profile.path("id").asText();
        String login = profile.path("login").asText();
        if (subject.isBlank() || login.isBlank()) {
            throw invalidIdentity();
        }
        if (email == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "GitHub did not provide a verified primary email. Add and verify a primary email address in GitHub settings, then try again.");
        }
        String name = profile.path("name").asText();
        if (name.isBlank()) {
            name = login;
        }
        String avatarUrl = trustedAvatarUrl(
                profile.path("avatar_url").asText(null));
        return new VerifiedGitHubIdentity(
                subject,
                login,
                name,
                email,
                avatarUrl,
                accessToken);
    }

    private String exchangeCode(
            GitHubAuthorizationRequest request,
            URI redirectUri) {
        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put("client_id", clientId);
        parameters.put("client_secret", clientSecret);
        parameters.put("code", request.code());
        parameters.put("redirect_uri", redirectUri.toString());
        parameters.put("code_verifier", request.codeVerifier());
        HttpRequest tokenRequest = HttpRequest.newBuilder(tokenEndpoint)
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form(parameters)))
                .build();
        JsonNode response = sendJson(tokenRequest);
        String accessToken = response.path("access_token").asText();
        if (accessToken.isBlank()) {
            throw invalidIdentity();
        }
        return accessToken;
    }

    private JsonNode fetchJson(URI endpoint, String accessToken) {
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/vnd.github+json")
                .header("Authorization", "Bearer " + accessToken)
                .header("X-GitHub-Api-Version", "2022-11-28")
                .GET()
                .build();
        return sendJson(request);
    }

    private JsonNode sendJson(HttpRequest request) {
        try {
            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                LOGGER.warning("GitHub OAuth request failed; endpoint="
                        + request.uri().getPath()
                        + " HTTP status=" + response.statusCode());
                if (response.statusCode() == 401 || response.statusCode() == 403) {
                    throw invalidIdentity();
                }
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "GitHub authentication service is temporarily unavailable.");
            }
            return objectMapper.readTree(response.body());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.WARNING,
                    "GitHub OAuth request was interrupted; endpoint="
                            + request.uri().getPath(),
                    exception);
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "GitHub sign-in was interrupted.");
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING,
                    "GitHub OAuth request failed; endpoint="
                            + request.uri().getPath(),
                    exception);
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "GitHub authentication service is temporarily unavailable.");
        }
    }

    private String verifiedPrimaryEmail(JsonNode emails) {
        if (!emails.isArray()) {
            throw invalidIdentity();
        }
        for (JsonNode email : emails) {
            if (email.path("verified").asBoolean()
                    && email.path("primary").asBoolean()) {
                String value = email.path("email").asText();
                if (!value.isBlank()) {
                    return value;
                }
            }
        }
        return null;
    }

    private static String trustedAvatarUrl(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            URI uri = URI.create(value);
            return "https".equalsIgnoreCase(uri.getScheme())
                    && "avatars.githubusercontent.com".equalsIgnoreCase(
                            uri.getHost())
                    && uri.getRawUserInfo() == null
                    && uri.getRawFragment() == null
                    ? value
                    : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static URI validateRedirectUri(String redirectUri) {
        try {
            URI uri = URI.create(redirectUri);
            String host = uri.getHost();
            boolean loopback = "127.0.0.1".equals(host)
                    || "localhost".equalsIgnoreCase(host);
            if (!"http".equalsIgnoreCase(uri.getScheme())
                    || !loopback
                        || uri.getPort() < 1
                        || uri.getPort() > 65535
                    || uri.getRawUserInfo() != null
                    || uri.getRawQuery() != null
                    || uri.getRawFragment() != null
                    || !"/oauth2/callback".equals(uri.getPath())) {
                throw invalidCallback();
            }
            return uri;
        } catch (IllegalArgumentException exception) {
            throw invalidCallback();
        }
    }

    private static String form(Map<String, String> parameters) {
        return parameters.entrySet().stream()
                .map(entry -> encode(entry.getKey()) + "="
                        + encode(entry.getValue()))
                .collect(java.util.stream.Collectors.joining("&"));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static boolean validCredential(String value) {
        return value != null
                && value.matches("[A-Za-z0-9._-]{8,128}")
                && !value.toLowerCase(java.util.Locale.ROOT)
                        .contains("placeholder");
    }

    private static String clientIdSource(Environment environment) {
        if (environment.getProperty("GITHUB_OAUTH_CLIENT_ID") != null
                && !environment.getProperty("GITHUB_OAUTH_CLIENT_ID").isBlank()) {
            return "environment GITHUB_OAUTH_CLIENT_ID";
        }
        if (environment.getProperty("github.oauth.client-id") != null
                && !environment.getProperty("github.oauth.client-id").isBlank()) {
            return "Spring property github.oauth.client-id";
        }
        return "unset";
    }

    private static String redactClientId(String value) {
        if (!validCredential(value)) {
            return value == null || value.isBlank()
                    ? "<unset>"
                    : "<malformed>";
        }
        return value.substring(0, 3) + "..."
                + value.substring(value.length() - 3);
    }

    private static ResponseStatusException invalidIdentity() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "GitHub identity could not be verified.");
    }

    private static ResponseStatusException invalidCallback() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "GitHub callback URI is invalid.");
    }
}
