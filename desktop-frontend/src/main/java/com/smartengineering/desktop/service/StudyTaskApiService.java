package com.smartengineering.desktop.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.AuthSession;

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

public class StudyTaskApiService {

    private static final URI BASE_URI = BackendApiConfiguration.apiRootUri();
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    static URI baseUriFor(String apiUrl) {
        return BackendApiConfiguration.apiRootUri(apiUrl);
    }

    private final AuthSession session;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public StudyTaskApiService(AuthSession session) {
        this.session = Objects.requireNonNull(session, "session");
        httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    public CompletableFuture<List<StudyTask>> getTasks() {
        return httpClient.sendAsync(
                        request("/tasks").GET().build(),
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    requireSuccess(response);
                    try {
                        List<StudyTask> tasks = objectMapper.readValue(
                                response.body(),
                                new TypeReference<>() {
                                }
                        );
                        if (tasks == null) {
                            throw new IOException(
                                    "The study task API returned an invalid response."
                            );
                        }
                        return List.copyOf(tasks);
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    public CompletableFuture<Integer> generateTasks() {
        return httpClient.sendAsync(
                        request("/study-schedule/generate")
                                .POST(HttpRequest.BodyPublishers.noBody())
                                .build(),
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    requireSuccess(response);
                    try {
                        return objectMapper.readValue(
                                response.body(),
                                Integer.class
                        );
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    public CompletableFuture<Void> updateStatus(int taskId, String status) {
        requirePositiveId(taskId);
        Objects.requireNonNull(status, "status");
        String path = "/tasks/" + taskId + "/status?status=" + status;
        return httpClient.sendAsync(
                        request(path)
                                .PUT(HttpRequest.BodyPublishers.noBody())
                                .build(),
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    requireSuccess(response);
                    return null;
                });
    }

    public CompletableFuture<Void> reschedule(
            int taskId,
            LocalDate scheduledDate,
            LocalTime startTime) {
        requirePositiveId(taskId);
        Objects.requireNonNull(scheduledDate, "scheduledDate");
        Objects.requireNonNull(startTime, "startTime");
        return httpClient.sendAsync(
                        request("/tasks/" + taskId + "/schedule")
                                .PUT(body(new RescheduleRequest(
                                        scheduledDate,
                                        startTime
                                )))
                                .build(),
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

    private HttpRequest.BodyPublisher body(Object value) {
        try {
            return HttpRequest.BodyPublishers.ofString(
                    objectMapper.writeValueAsString(value)
            );
        } catch (IOException exception) {
            throw new CompletionException(exception);
        }
    }

    private void requirePositiveId(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException(
                    "The task ID must be a positive number."
            );
        }
    }

    private void requireSuccess(HttpResponse<String> response) {
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            String message = "Study task request failed (HTTP " +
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

    public record StudyTask(
            int taskId,
            int userId,
            Integer roadmapId,
            Integer roadmapItemId,
            Integer subjectId,
            String taskTitle,
            String description,
            LocalDate scheduledDate,
            LocalTime startTime,
            LocalTime endTime,
            Integer estimatedMinutes,
            String priority,
            String status) {
    }

    private record RescheduleRequest(
            LocalDate scheduledDate,
            LocalTime startTime) {
    }
}
