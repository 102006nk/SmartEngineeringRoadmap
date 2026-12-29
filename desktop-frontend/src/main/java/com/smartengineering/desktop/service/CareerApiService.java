package com.smartengineering.desktop.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.Career;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class CareerApiService {

    private static final URI CAREERS_URI =
            BackendApiConfiguration.apiEndpointUri("careers");
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    static URI careersUriFor(String apiUrl) {
        return BackendApiConfiguration.apiEndpointUri(apiUrl, "careers");
    }

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public CareerApiService() {
        httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        objectMapper = new ObjectMapper();
    }

    public CompletableFuture<List<Career>> getCareers() {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(CAREERS_URI)
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();

        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    if (response.statusCode() < 200
                            || response.statusCode() >= 300) {
                        throw new CompletionException(new IOException(
                                "Career API request failed. HTTP status: "
                                        + response.statusCode()
                        ));
                    }

                    try {
                        List<Career> careers = objectMapper.readValue(
                                response.body(),
                                new TypeReference<List<Career>>() {
                                }
                        );
                        if (careers == null) {
                            throw new IOException(
                                    "Career API returned an invalid response."
                            );
                        }
                        return List.copyOf(careers);
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    public CompletableFuture<List<RequiredSkill>> getRequiredSkills(
            int careerId) {
        if (careerId <= 0) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException(
                            "The career ID must be a positive number."
                    )
            );
        }
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                        CAREERS_URI + "/" + careerId + "/skills"
                ))
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();
        return httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
                .thenApply(response -> {
                    if (response.statusCode() < 200
                            || response.statusCode() >= 300) {
                        throw new CompletionException(new IOException(
                                "Career skills request failed. HTTP status: "
                                        + response.statusCode()
                        ));
                    }
                    try {
                        List<RequiredSkill> skills = objectMapper.readValue(
                                response.body(),
                                new TypeReference<>() {
                                }
                        );
                        if (skills == null) {
                            throw new IOException(
                                    "Career skills API returned an invalid response."
                            );
                        }
                        return List.copyOf(skills);
                    } catch (IOException exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    public record RequiredSkill(
            int skillId,
            String skillName,
            String skillCategory,
            String description) {
    }
}
