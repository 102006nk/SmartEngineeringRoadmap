package com.smartengineering.desktop.service;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Locale;

final class BackendApiConfiguration {
    private static final String API_URL_ENVIRONMENT_VARIABLE = "ROADMAP_API_URL";
    private static final URI DEFAULT_BACKEND_URI =
            URI.create("http://localhost:8080/");

    private BackendApiConfiguration() {
    }

    static URI backendBaseUri() {
        return backendBaseUri(System.getenv(API_URL_ENVIRONMENT_VARIABLE));
    }

    static URI backendBaseUri(String configuredUrl) {
        if (configuredUrl == null || configuredUrl.isBlank()) {
            return DEFAULT_BACKEND_URI;
        }

        String normalized = configuredUrl.trim();
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }

        try {
            URI uri = new URI(normalized);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            boolean http = "http".equalsIgnoreCase(scheme);
            boolean https = "https".equalsIgnoreCase(scheme);
            if ((!http && !https)
                    || host == null
                    || uri.getRawUserInfo() != null
                    || uri.getRawQuery() != null
                    || uri.getRawFragment() != null
                    || uri.getPort() == 0
                    || uri.getPort() > 65535) {
                throw new IllegalArgumentException(
                        "ROADMAP_API_URL must be a valid HTTP(S) backend URL."
                );
            }
            if (http && !isLoopbackHost(host)) {
                throw new IllegalArgumentException(
                        "ROADMAP_API_URL must use HTTPS for non-loopback backends."
                );
            }
            return URI.create(normalized + "/");
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException(
                    "ROADMAP_API_URL must be a valid HTTP(S) backend URL.",
                    exception
            );
        }
    }

    static URI apiRootUri() {
        return apiRootUri(backendBaseUri());
    }

    static URI apiRootUri(String configuredUrl) {
        return apiRootUri(backendBaseUri(configuredUrl));
    }

    static URI apiEndpointUri(String endpoint) {
        return apiEndpointUri(backendBaseUri(), endpoint);
    }

    static URI apiEndpointUri(String configuredUrl, String endpoint) {
        return apiEndpointUri(backendBaseUri(configuredUrl), endpoint);
    }

    private static URI apiRootUri(URI backendBaseUri) {
        return backendBaseUri.resolve("api");
    }

    private static URI apiEndpointUri(URI backendBaseUri, String endpoint) {
        if (endpoint == null || endpoint.isBlank()) {
            return apiRootUri(backendBaseUri);
        }

        String normalizedEndpoint = endpoint.trim();
        while (normalizedEndpoint.startsWith("/")) {
            normalizedEndpoint = normalizedEndpoint.substring(1);
        }
        return backendBaseUri.resolve("api/" + normalizedEndpoint);
    }

    private static boolean isLoopbackHost(String host) {
        String normalizedHost = host;
        if (normalizedHost.startsWith("[") && normalizedHost.endsWith("]")) {
            normalizedHost = normalizedHost.substring(
                    1,
                    normalizedHost.length() - 1
            );
        }
        String lowerCaseHost = normalizedHost.toLowerCase(Locale.ROOT);
        if (lowerCaseHost.equals("localhost")
                || lowerCaseHost.endsWith(".localhost")) {
            return true;
        }

        if (!normalizedHost.contains(":")
                && !normalizedHost.matches("[0-9.]+")) {
            return false;
        }
        try {
            return InetAddress.getByName(normalizedHost).isLoopbackAddress();
        } catch (UnknownHostException exception) {
            return false;
        }
    }
}
