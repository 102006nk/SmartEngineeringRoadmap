package com.smartengineering.desktop.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.model.DashboardSummaryResponse;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class DashboardApiClient {

    private static final URI BASE_URI =
            BackendApiConfiguration.apiEndpointUri("dashboard");

    static URI baseUriFor(String apiUrl) {
        return BackendApiConfiguration.apiEndpointUri(apiUrl, "dashboard");
    }

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final AuthSession session;

    public DashboardApiClient(AuthSession session) {
        this.session = java.util.Objects.requireNonNull(session);

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        this.objectMapper = new ObjectMapper();
    }

    // Retrieve dashboard information for a student
    public DashboardSummaryResponse getDashboardSummary()
            throws IOException, InterruptedException {

        String url = BASE_URI + "/" + session.userId();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .header(
                        "Authorization",
                        "Bearer " + session.accessToken()
                )
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new IOException(
                    "Dashboard API failed. HTTP status: "
                            + response.statusCode()
            );
        }

        return objectMapper.readValue(
                response.body(),
                DashboardSummaryResponse.class
        );
    }
}