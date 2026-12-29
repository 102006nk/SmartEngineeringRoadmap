package com.smartengineering.desktop.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.model.StudySchedule;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class StudyScheduleApiService {

    private static final URI BASE_URI =
            BackendApiConfiguration.apiEndpointUri("study-schedules");
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    static URI baseUriFor(String apiUrl) {
        return BackendApiConfiguration.apiEndpointUri(apiUrl, "study-schedules");
    }

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final AuthSession session;

    public StudyScheduleApiService(AuthSession session) {
        this.session = Objects.requireNonNull(session);
        httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    public CompletableFuture<List<StudySchedule>> getSchedules() {
        HttpRequest request = request("/user/" + session.userId())
                .GET()
                .build();
        return send(request, new TypeReference<>() {
        });
    }

    public CompletableFuture<List<StudySchedule>> getSchedulesForDate(
            LocalDate date) {
        Objects.requireNonNull(date, "date");
        HttpRequest request = request(
                "/user/" + session.userId() + "/date/" + date
        ).GET().build();
        return send(request, new TypeReference<>() {
        });
    }

    public CompletableFuture<StudySchedule> create(
            ScheduleRequest scheduleRequest) {
        Objects.requireNonNull(scheduleRequest, "scheduleRequest");
        return sendJson(
                request("/user/" + session.userId())
                        .POST(body(scheduleRequest))
                        .build(),
                StudySchedule.class
        );
    }

    public CompletableFuture<StudySchedule> update(
            long scheduleId,
            ScheduleRequest scheduleRequest) {
        requirePositiveId(scheduleId, "scheduleId");
        Objects.requireNonNull(scheduleRequest, "scheduleRequest");
        return sendJson(
                request("/user/" + session.userId() + "/" + scheduleId)
                        .PUT(body(scheduleRequest))
                        .build(),
                StudySchedule.class
        );
    }

    public CompletableFuture<StudySchedule> updateStatus(
            long scheduleId,
            String status) {
        requirePositiveId(scheduleId, "scheduleId");
        Objects.requireNonNull(status, "status");
        return sendJson(
                request(
                        "/user/" + session.userId() + "/" + scheduleId +
                                "/status"
                )
                        .method(
                                "PATCH",
                                body(new StatusRequest(status))
                        )
                        .build(),
                StudySchedule.class
        );
    }

    public CompletableFuture<Void> delete(long scheduleId) {
        requirePositiveId(scheduleId, "scheduleId");
        HttpRequest request = request(
                "/user/" + session.userId() + "/" + scheduleId
        ).DELETE().build();
        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    requireSuccess(response);
                    return null;
                });
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder()
                .uri(URI.create(BASE_URI + path))
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .header(
                        "Authorization",
                        "Bearer " + session.accessToken()
                );
    }

    private void requirePositiveId(long id, String name) {
        if (id <= 0) {
            throw new IllegalArgumentException(
                    name + " must be a positive number."
            );
        }
    }

    private HttpRequest.BodyPublisher body(Object value) {
        try {
            return HttpRequest.BodyPublishers.ofString(
                    objectMapper.writeValueAsString(value)
            );
        } catch (IOException exception) {
            throw new CompletionException(exception);
        }
    }

    private <T> CompletableFuture<T> sendJson(
            HttpRequest request,
            Class<T> responseType) {
        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    requireSuccess(response);
                    try {
                        return objectMapper.readValue(
                                response.body(),
                                responseType
                        );
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    private <T> CompletableFuture<T> send(
            HttpRequest request,
            TypeReference<T> responseType) {
        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    requireSuccess(response);
                    try {
                        return objectMapper.readValue(
                                response.body(),
                                responseType
                        );
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    private void requireSuccess(HttpResponse<String> response) {
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            String message = "Study schedule request failed (HTTP " +
                    response.statusCode() + ").";
            try {
                JsonNode error = objectMapper.readTree(response.body());
                if (error.hasNonNull("detail")) {
                    message = error.path("detail").asText();
                } else if (error.hasNonNull("message")) {
                    message = error.path("message").asText();
                }
            } catch (IOException ignored) {
                // Keep the readable status message when the server sends no JSON.
            }
            throw new CompletionException(new IOException(message));
        }
    }

    public record ScheduleRequest(
            String title,
            String description,
            LocalDate studyDate,
            LocalTime startTime,
            LocalTime endTime
    ) {
    }

    private record StatusRequest(String status) {
    }
}
