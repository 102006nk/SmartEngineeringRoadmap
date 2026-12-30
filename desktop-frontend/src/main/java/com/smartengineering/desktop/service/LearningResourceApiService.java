package com.smartengineering.desktop.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.model.LearningResource;
import com.smartengineering.desktop.model.ResourceProgress;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class LearningResourceApiService {

    private static final URI BASE_URI =
            BackendApiConfiguration.apiEndpointUri("resources");
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    static URI baseUriFor(String apiUrl) {
        return BackendApiConfiguration.apiEndpointUri(apiUrl, "resources");
    }

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final AuthSession session;
    private final URI baseUri;
    private final Duration requestTimeout;

    public LearningResourceApiService(AuthSession session) {
        this(
                session,
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .build(),
                BASE_URI,
                REQUEST_TIMEOUT
        );
    }

    LearningResourceApiService(
            AuthSession session,
            HttpClient httpClient,
            URI baseUri,
            Duration requestTimeout) {
        this.session = java.util.Objects.requireNonNull(session);
        this.httpClient = java.util.Objects.requireNonNull(httpClient);
        this.baseUri = java.util.Objects.requireNonNull(baseUri);
        this.requestTimeout = java.util.Objects.requireNonNull(requestTimeout);
        objectMapper = new ObjectMapper();
    }

    public CompletableFuture<List<LearningResource>> getResources() {
        HttpRequest request = requestBuilder(
                "/user/" + session.userId()
        )
                .GET()
                .build();

        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    requireSuccess(response);
                    try {
                        List<LearningResource> resources = objectMapper.readValue(
                                response.body(),
                                new TypeReference<List<LearningResource>>() {
                                }
                        );
                        if (resources == null) {
                            throw new IOException(
                                    "Learning resource API returned an invalid response."
                            );
                        }
                        return List.copyOf(resources);
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    public CompletableFuture<ResourceProgress> updateProgress(
            int resourceId,
            boolean isBookmarked,
            String completionStatus) {

        String requestBody;
        try {
            requestBody = objectMapper.writeValueAsString(
                    new ResourceProgressUpdate(isBookmarked, completionStatus)
            );
        } catch (IOException exception) {
            return CompletableFuture.failedFuture(exception);
        }

        HttpRequest request = requestBuilder(
                "/user/" + session.userId() + "/" + resourceId + "/progress"
        )
                .PUT(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    requireSuccess(response);
                    try {
                        return objectMapper.readValue(
                                response.body(),
                                ResourceProgress.class
                        );
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    private HttpRequest.Builder requestBuilder(String path) {
        return HttpRequest.newBuilder()
                .uri(URI.create(baseUri + path))
                .timeout(requestTimeout)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .header(
                        "Authorization",
                        "Bearer " + session.accessToken()
                );
    }

    private void requireSuccess(HttpResponse<String> response) {
        if (response.statusCode() == 401) {
            throw new CompletionException(
                    new AuthenticationApiService.InvalidSessionException()
            );
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new CompletionException(new IOException(
                    "Learning resource API request failed. HTTP status: "
                            + response.statusCode()
            ));
        }
    }

    private record ResourceProgressUpdate(
            boolean isBookmarked,
            String completionStatus
    ) {
    }
}
