package com.smartengineering.desktop.service;

import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BackendApiConfigurationTest {
    private static final String CUSTOM_BACKEND =
            "https://api.example.test/gateway/";

    @Test
    void defaultsToLocalhostBackend() {
        assertEquals(
                URI.create("http://localhost:8080/api"),
                BackendApiConfiguration.apiRootUri(null)
        );
        assertEquals(
                URI.create("http://localhost:8080/api/auth"),
                BackendApiConfiguration.apiEndpointUri(null, "auth")
        );
    }

    @Test
    void acceptsCustomHttpsBackendUrl() {
        assertEquals(
                URI.create("https://api.example.test/gateway/api/dashboard"),
                BackendApiConfiguration.apiEndpointUri(
                        CUSTOM_BACKEND,
                        "dashboard"
                )
        );
    }

    @Test
    void allowsHttpForLocalhostAndLoopbackAddresses() {
        assertEquals(
                URI.create("http://localhost:8080/api"),
                BackendApiConfiguration.apiRootUri("http://localhost:8080")
        );
        assertEquals(
                URI.create("http://127.0.0.1:8081/api"),
                BackendApiConfiguration.apiRootUri("http://127.0.0.1:8081")
        );
        assertEquals(
                URI.create("http://[::1]:8082/api"),
                BackendApiConfiguration.apiRootUri("http://[::1]:8082")
        );
    }

    @Test
    void rejectsHttpForRemoteHosts() {
        assertThrows(
                IllegalArgumentException.class,
                () -> BackendApiConfiguration.apiRootUri(
                        "http://api.example.test"
                )
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> BackendApiConfiguration.apiRootUri(
                        "http://192.168.1.25:8080"
                )
        );
    }

    @Test
    void allApiServicesResolveFromTheSharedBackendConfiguration() {
        assertEquals(
                URI.create(CUSTOM_BACKEND + "api/auth"),
                AuthenticationApiService.baseUriFor(CUSTOM_BACKEND)
        );
        assertEquals(
                URI.create(CUSTOM_BACKEND + "api/ai"),
                AiApiService.baseUriFor(CUSTOM_BACKEND)
        );
        assertEquals(
                URI.create(CUSTOM_BACKEND + "api/admin/"),
                AdminModuleApiService.baseUriFor(CUSTOM_BACKEND)
        );
        assertEquals(
                URI.create(CUSTOM_BACKEND + "api/admin/dashboard/overview"),
                AdminDashboardApiService.overviewUriFor(CUSTOM_BACKEND)
        );
        assertEquals(
                URI.create(CUSTOM_BACKEND + "api/careers"),
                CareerApiService.careersUriFor(CUSTOM_BACKEND)
        );
        assertEquals(
                URI.create(CUSTOM_BACKEND + "api/dashboard"),
                DashboardApiService.baseUriFor(CUSTOM_BACKEND)
        );
        assertEquals(
                URI.create(CUSTOM_BACKEND + "api/dashboard"),
                DashboardApiClient.baseUriFor(CUSTOM_BACKEND)
        );
        assertEquals(
                URI.create(CUSTOM_BACKEND + "api/resources"),
                LearningResourceApiService.baseUriFor(CUSTOM_BACKEND)
        );
        assertEquals(
                URI.create(CUSTOM_BACKEND + "api/roadmaps/user/"),
                RoadmapApiService.baseUriFor(CUSTOM_BACKEND)
        );
        assertEquals(
                URI.create(CUSTOM_BACKEND + "api/roadmaps"),
                RoadmapApiService.generateRoadmapUriFor(CUSTOM_BACKEND)
        );
        assertEquals(
                URI.create(CUSTOM_BACKEND + "api"),
                StudentProfileApiService.baseUriFor(CUSTOM_BACKEND)
        );
        assertEquals(
                URI.create(CUSTOM_BACKEND + "api/study-schedules"),
                StudyScheduleApiService.baseUriFor(CUSTOM_BACKEND)
        );
        assertEquals(
                URI.create(CUSTOM_BACKEND + "api"),
                StudyTaskApiService.baseUriFor(CUSTOM_BACKEND)
        );
    }
}
