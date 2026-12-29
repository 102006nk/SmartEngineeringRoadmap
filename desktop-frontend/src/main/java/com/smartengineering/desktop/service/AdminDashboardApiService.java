package com.smartengineering.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.AdminOverview;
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

public class AdminDashboardApiService {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);
    private static final List<String> OVERVIEW_FIELDS = List.of(
            "totalUsers",
            "totalBranches",
            "totalSemesters",
            "totalSubjects",
            "totalCareerPaths",
            "totalSkills",
            "totalLearningResources"
    );

    private final AuthSession session;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final URI overviewUri;
    private final Duration requestTimeout;

    public AdminDashboardApiService(AuthSession session) {
        this(
                session,
                HttpClient.newBuilder()
                        .connectTimeout(CONNECT_TIMEOUT)
                        .build(),
                BackendApiConfiguration.apiEndpointUri(
                        "admin/dashboard/overview"
                ),
                REQUEST_TIMEOUT
        );
    }

    AdminDashboardApiService(
            AuthSession session,
            HttpClient httpClient,
            URI overviewUri,
            Duration requestTimeout) {
        this.session = Objects.requireNonNull(session, "session");
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
        this.objectMapper = new ObjectMapper();
        this.overviewUri = Objects.requireNonNull(
                overviewUri,
                "overviewUri"
        );
        this.requestTimeout = Objects.requireNonNull(
                requestTimeout,
                "requestTimeout"
        );
    }

    static URI overviewUriFor(String apiUrl) {
        return BackendApiConfiguration.apiEndpointUri(
                apiUrl,
                "admin/dashboard/overview"
        );
    }

    public CompletableFuture<AdminOverview> getOverview() {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(overviewUri)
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
                    if (response.statusCode() != 200) {
                        throw new CompletionException(
                                new ApiResponseException(response.statusCode())
                        );
                    }

                    try {
                        JsonNode body = objectMapper.readTree(response.body());
                        validateResponse(body);
                        return objectMapper.treeToValue(
                                body,
                                AdminOverview.class
                        );
                    } catch (IOException | RuntimeException exception) {
                        throw new CompletionException(new IOException(
                                "The Admin Dashboard response was invalid.",
                                exception
                        ));
                    }
                });
    }

    private void validateResponse(JsonNode body) throws IOException {
        if (body == null || !body.isObject()) {
            throw new IOException(
                    "The Admin Dashboard response was invalid."
            );
        }
        for (String field : OVERVIEW_FIELDS) {
            JsonNode value = body.get(field);
            if (value == null
                    || !value.isIntegralNumber()
                    || !value.canConvertToLong()
                    || value.longValue() < 0) {
                throw new IOException(
                        "The Admin Dashboard response was invalid."
                );
            }
        }
    }

    public static String userMessage(Throwable error) {
        Throwable cause = unwrap(error);
        if (cause instanceof ApiResponseException responseException) {
            return switch (responseException.statusCode()) {
                case 401 ->
                        "Your admin session has expired. Please sign in again.";
                case 403 ->
                        "Your account does not have permission to access the Admin Dashboard.";
                case 404 ->
                        "The Admin Dashboard endpoint was not found.";
                default ->
                        "The Admin Dashboard request failed. Please try again.";
            };
        }
        if (cause instanceof java.net.http.HttpTimeoutException) {
            return "The Admin Dashboard request timed out. Please try again.";
        }
        if (hasCause(error, ConnectException.class)
                || hasCause(error, UnknownHostException.class)) {
            return "Cannot connect to the server. Please check whether the backend is running.";
        }
        if (cause instanceof IOException) {
            return "The server returned an invalid Admin Dashboard response.";
        }
        return "The Admin Dashboard could not be loaded. Please try again.";
    }

    private static Throwable unwrap(Throwable error) {
        Throwable cause = error;
        while ((cause instanceof CompletionException
                || cause instanceof ExecutionException)
                && cause.getCause() != null
                && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause;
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
            super("Admin Dashboard API returned HTTP " + statusCode + ".");
            this.statusCode = statusCode;
        }

        public int statusCode() {
            return statusCode;
        }
    }
}
