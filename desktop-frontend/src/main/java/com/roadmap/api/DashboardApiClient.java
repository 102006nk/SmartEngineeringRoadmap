package com.roadmap.api;

public class DashboardApiClient {
    private final BackendHttpClient httpClient;

    public DashboardApiClient() {
        this(new BackendHttpClient());
    }

    public DashboardApiClient(BackendHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public DashboardSummaryDto getSummary() {
        return httpClient.get("/api/dashboard", DashboardSummaryDto.class);
    }
}
