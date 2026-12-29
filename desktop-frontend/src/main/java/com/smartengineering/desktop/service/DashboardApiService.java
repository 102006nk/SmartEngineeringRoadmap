package com.smartengineering.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.AuthSession;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

public class DashboardApiService {

    private static final URI BASE_URI =
            BackendApiConfiguration.apiEndpointUri("dashboard");
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);
    private static final List<String> DASHBOARD_FIELDS = List.of(
            "totalRoadmaps",
            "completedRoadmaps",
            "totalTasks",
            "completedTasks",
            "pendingTasks",
            "totalResources",
            "completedResources",
            "todayScheduleCount",
            "upcomingScheduleCount",
            "completedScheduleCount",
            "overallProgress"
    );
    private static final List<String> PROGRESS_FIELDS = List.of(
            "completedItems",
            "completionPercentage",
            "pendingItems",
            "totalItems"
    );

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final AuthSession session;
    private final URI baseUri;
    private final Duration requestTimeout;

    static URI baseUriFor(String apiUrl) {
        return BackendApiConfiguration.apiEndpointUri(apiUrl, "dashboard");
    }

    public DashboardApiService(AuthSession session) {
        this(
                session,
                HttpClient.newBuilder()
                        .connectTimeout(CONNECT_TIMEOUT)
                        .build(),
                BASE_URI,
                REQUEST_TIMEOUT
        );
    }

    DashboardApiService(
            AuthSession session,
            HttpClient httpClient,
            URI baseUri,
            Duration requestTimeout) {
        this.session = Objects.requireNonNull(session, "session");
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
        this.objectMapper = new ObjectMapper();
        this.baseUri = Objects.requireNonNull(baseUri, "baseUri");
        this.requestTimeout = Objects.requireNonNull(
                requestTimeout,
                "requestTimeout"
        );
    }

    public CompletableFuture<JsonNode> getDashboardSummary() {
        return get("", DashboardSummary.class)
                .thenApply(summary -> objectMapper.<JsonNode>valueToTree(summary));
    }

    public CompletableFuture<StreakResponse> getStreak() {
        return get("/streak", StreakResponse.class);
    }

    public CompletableFuture<ProgressSummary> getRoadmapProgress() {
        return get("/roadmap", ProgressSummary.class);
    }

    public CompletableFuture<ProgressSummary> getTaskProgress() {
        return get("/tasks", ProgressSummary.class);
    }

    public CompletableFuture<ProgressSummary> getResourceProgress() {
        return get("/resources", ProgressSummary.class);
    }

    private <T> CompletableFuture<T> get(String endpoint, Class<T> responseType) {
        URI requestUri = URI.create(
                baseUri.toString() + "/" + session.userId() + endpoint
        );
        HttpRequest request = HttpRequest.newBuilder()
                .uri(requestUri)
                .timeout(requestTimeout)
                .header("Accept", "application/json")
                .header(
                        "Authorization",
                        "Bearer " + session.accessToken()
                )
                .GET()
                .build();

        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    if (response.statusCode() < 200 || response.statusCode() >= 300) {
                        throw new CompletionException(
                                new ApiResponseException(response.statusCode())
                        );
                    }

                    try {
                        JsonNode body = objectMapper.readTree(response.body());
                        validateResponse(body, responseType);
                        return objectMapper.treeToValue(body, responseType);
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    private void validateResponse(JsonNode body, Class<?> responseType)
            throws IOException {
        if (body == null || !body.isObject()) {
            throw new IOException("The dashboard response was not an object.");
        }

        List<String> requiredFields = responseType == DashboardSummary.class
                ? DASHBOARD_FIELDS
                : PROGRESS_FIELDS;
        for (String field : requiredFields) {
            JsonNode value = body.get(field);
            if (value == null || value.isNull() || !value.isNumber()) {
                throw new IOException(
                        "The dashboard response is missing required data."
                );
            }
        }
    }

    public static String userMessage(Throwable error) {
        Throwable cause = error;
        while ((cause instanceof CompletionException
                || cause instanceof ExecutionException)
                && cause.getCause() != null
                && cause.getCause() != cause) {
            cause = cause.getCause();
        }

        if (cause instanceof ApiResponseException responseException) {
            return switch (responseException.statusCode()) {
                case 400 -> "The dashboard request was invalid. Please try again.";
                case 401 -> "Your session has expired. Please sign in again.";
                case 403 -> "You do not have permission to view this dashboard.";
                case 404 -> "The requested dashboard data was not found.";
                case 500 -> "The server encountered an error. Please try again later.";
                default -> "The dashboard request failed. Please try again.";
            };
        }
        if (cause instanceof java.net.http.HttpTimeoutException) {
            return "The server is taking too long to respond. Please try again.";
        }
        if (hasCause(error, ConnectException.class)
                || hasCause(error, UnknownHostException.class)) {
            return "Cannot connect to the server. Please check whether the backend is running.";
        }
        if (cause instanceof IOException) {
            return "The server returned an invalid response. Please try again.";
        }
        return "Dashboard data could not be loaded. Please try again.";
    }

    private static boolean hasCause(
            Throwable error,
            Class<? extends Throwable> type) {
        Throwable cause = error;
        while (cause != null) {
            if (type.isInstance(cause)) {
                return true;
            }
            if (cause.getCause() == cause) {
                break;
            }
            cause = cause.getCause();
        }
        return false;
    }

    public static final class ApiResponseException extends IOException {
        private final int statusCode;

        private ApiResponseException(int statusCode) {
            super("Dashboard API returned HTTP " + statusCode + ".");
            this.statusCode = statusCode;
        }

        public int statusCode() {
            return statusCode;
        }
    }

    public record DashboardSummary(
            int totalRoadmaps,
            int completedRoadmaps,
            int totalTasks,
            int completedTasks,
            int pendingTasks,
            int totalResources,
            int completedResources,
            int todayScheduleCount,
            int upcomingScheduleCount,
            int completedScheduleCount,
            double overallProgress
    ) {
    }

    public record ProgressSummary(
            int completedItems,
            double completionPercentage,
            int pendingItems,
            int totalItems
    ) {
    }

    public record StreakResponse(
            int currentStreak,
            int longestStreak,
            String lastStudyDate) {
    }
}
