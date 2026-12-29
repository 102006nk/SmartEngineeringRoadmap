package com.smartengineering.desktop.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.AuthSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class StudentProfileApiService {

    private static final URI BASE_URI = BackendApiConfiguration.apiRootUri();
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    static URI baseUriFor(String apiUrl) {
        return BackendApiConfiguration.apiRootUri(apiUrl);
    }

    private final AuthSession session;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final URI baseUri;
    private final Duration requestTimeout;

    public StudentProfileApiService(AuthSession session) {
        this(
                session,
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .build(),
                BASE_URI,
                REQUEST_TIMEOUT
        );
    }

    StudentProfileApiService(
            AuthSession session,
            HttpClient httpClient,
            URI baseUri,
            Duration requestTimeout) {
        this.session = Objects.requireNonNull(session, "session");
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
        this.baseUri = Objects.requireNonNull(baseUri, "baseUri");
        this.requestTimeout = Objects.requireNonNull(
                requestTimeout,
                "requestTimeout"
        );
        objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    public CompletableFuture<List<StudentSkill>> getStudentSkills() {
        return getList("/student-skills", new TypeReference<>() {
        });
    }

    public CompletableFuture<StudentProfile> getProfile() {
        return httpClient.sendAsync(
                        request("/profile").GET().build(),
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    requireSuccess(response);
                    if (response.body() == null
                            || response.body().isBlank()
                            || "null".equals(response.body().trim())) {
                        return null;
                    }
                    try {
                        return objectMapper.readValue(
                                response.body(),
                                StudentProfile.class
                        );
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    public CompletableFuture<StudentProfile> saveProfile(ProfileRequest profile) {
        Objects.requireNonNull(profile, "profile");
        return send("/profile", "PUT", profile, StudentProfile.class);
    }

    public CompletableFuture<List<ReferenceOption>> getBranches() {
        return getList("/reference/branches", new TypeReference<>() {
        });
    }

    public CompletableFuture<List<ReferenceOption>> getSemesters() {
        return getList("/reference/semesters", new TypeReference<>() {
        });
    }

    public CompletableFuture<List<SubjectOption>> getSubjects(
            int branchId,
            int semesterId) {
        if (branchId <= 0 || semesterId <= 0) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException(
                            "A branch and semester must be selected."
                    )
            );
        }
        return getList(
                "/reference/subjects?branchId=" + branchId +
                        "&semesterId=" + semesterId,
                new TypeReference<>() {
                }
        );
    }

    private <T> CompletableFuture<T> send(
            String path,
            String method,
            Object body,
            Class<T> responseType) {
        HttpRequest.Builder request = request(path).method(
                method,
                body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : body(body)
        );
        return httpClient.sendAsync(
                        request.build(),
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

    private <T> CompletableFuture<List<T>> getList(
            String path,
            TypeReference<List<T>> responseType) {
        return httpClient.sendAsync(
                        request(path).GET().build(),
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    requireSuccess(response);
                    try {
                        List<T> values = objectMapper.readValue(
                                response.body(),
                                responseType
                        );
                        if (values == null) {
                            throw new IOException(
                                    "The profile API returned an invalid list."
                            );
                        }
                        return List.copyOf(values);
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    private HttpRequest.Builder request(String path) {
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

    private HttpRequest.BodyPublisher body(Object value) {
        try {
            return HttpRequest.BodyPublishers.ofString(
                    objectMapper.writeValueAsString(value)
            );
        } catch (IOException exception) {
            throw new CompletionException(exception);
        }
    }

    private void requireSuccess(HttpResponse<String> response) {
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new CompletionException(new IOException(
                    "Student profile request failed (HTTP " +
                            response.statusCode() + ")."
            ));
        }
    }

    public record ReferenceOption(int id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    public record SubjectOption(
            int subjectId,
            int branchId,
            int semesterId,
            String subjectCode,
            String subjectName,
            BigDecimal credits,
            String description) {
        @Override
        public String toString() {
            return subjectCode + " — " + subjectName;
        }
    }

    public record StudentProfile(
            int profileId,
            int userId,
            int branchId,
            int semesterId,
            String interests,
            String existingSkills,
            String careerGoal,
            BigDecimal dailyStudyHours) {
    }

    public record StudentSkill(
            int skillId,
            String skillName,
            String skillCategory,
            String proficiency,
            String learningStatus) {
    }

    public record ProfileRequest(
            int branchId,
            int semesterId,
            String interests,
            String existingSkills,
            String careerGoal,
            BigDecimal dailyStudyHours) {
    }
}
