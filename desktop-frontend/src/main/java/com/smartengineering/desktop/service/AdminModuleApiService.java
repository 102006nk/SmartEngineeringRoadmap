package com.smartengineering.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartengineering.desktop.model.AuthSession;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AdminModuleApiService {
    private static final Logger LOGGER =
            Logger.getLogger(AdminModuleApiService.class.getName());
    private final AuthSession session;
    private final HttpClient httpClient;
    private final ObjectMapper mapper = new ObjectMapper();
    private final URI baseUri;

    public AdminModuleApiService(AuthSession session) {
        this(
                session,
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .build(),
                BackendApiConfiguration.apiEndpointUri("admin/")
        );
    }

    static URI baseUriFor(String apiUrl) {
        return BackendApiConfiguration.apiEndpointUri(apiUrl, "admin/");
    }

    AdminModuleApiService(
            AuthSession session,
            HttpClient httpClient,
            URI baseUri) {
        this.session = session;
        this.httpClient = httpClient;
        this.baseUri = baseUri;
    }

    public CompletableFuture<JsonNode> get(String path) {
        return send("GET", path, null);
    }

    public CompletableFuture<JsonNode> put(String path, String json) {
        return send("PUT", path, json);
    }

    public CompletableFuture<JsonNode> post(String path, String json) {
        return send("POST", path, json);
    }

    public CompletableFuture<JsonNode> delete(String path) {
        return send("DELETE", path, null);
    }

    public CompletableFuture<String> getCsv(String path) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(baseUri.resolve(path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "text/csv")
                .header("Authorization", "Bearer " + session.accessToken())
                .GET()
                .build();
        LOGGER.fine(() -> "Admin API request method=GET url=" + request.uri());
        CompletableFuture<HttpResponse<String>> responseFuture = httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );
        CompletableFuture<HttpResponse<String>> loggedResponse =
                responseFuture.whenComplete((response, error) -> {
            if (error != null) {
                LOGGER.log(Level.FINE, "Admin CSV request failed url="
                        + request.uri(), error);
            } else {
                LOGGER.fine(() -> "Admin API response method=GET url="
                        + request.uri() + " status=" + response.statusCode());
            }
        });
        return loggedResponse.thenApply(response -> {
                    if (response.statusCode() < 200
                            || response.statusCode() >= 300) {
                        throw new CompletionException(
                                new IOException(
                                        response.statusCode(),
                                        responseDetail(response.body())
                                ));
                    }
                    return response.body();
                });
    }

    private CompletableFuture<JsonNode> send(
            String method,
            String path,
            String json) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(baseUri.resolve(path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .header("Authorization", "Bearer " + session.accessToken());
        if (json == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(json))
                    .header("Content-Type", "application/json");
        }
        HttpRequest request = builder.build();
        LOGGER.fine(() -> "Admin API request method=" + method
                + " url=" + request.uri()
                + (json == null ? "" : " body=" + redactForLog(json)));
        CompletableFuture<HttpResponse<String>> responseFuture = httpClient.sendAsync(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
        CompletableFuture<HttpResponse<String>> loggedResponse =
                responseFuture.whenComplete((response, error) -> {
            if (error != null) {
                LOGGER.log(Level.FINE, "Admin API request failed method="
                        + method + " url=" + request.uri(), error);
            } else {
                LOGGER.fine(() -> "Admin API response method=" + method
                        + " url=" + request.uri()
                        + " status=" + response.statusCode()
                        + " body=" + redactForLog(response.body()));
            }
        });
        return loggedResponse.thenApply(response -> {
                    if (response.statusCode() < 200
                            || response.statusCode() >= 300) {
                        throw new CompletionException(
                                new IOException(
                                        response.statusCode(),
                                        responseDetail(response.body())
                                ));
                    }
                    if (response.body() == null
                            || response.body().isBlank()) {
                        return mapper.createObjectNode();
                    }
                    try {
                        return mapper.readTree(response.body());
                    } catch (Exception exception) {
                        throw new CompletionException(exception);
                    }
                });
    }

    private static final class IOException extends RuntimeException {
        private final int status;

        IOException(int status, String detail) {
            super(detail);
            this.status = status;
        }
    }

    public static String userMessage(Throwable error) {
        Throwable cause = unwrap(error);
        if (cause instanceof IOException message) {
            return switch (message.status) {
                case 401 -> "Your admin session has expired. Please sign in again.";
                case 403 -> "Your account does not have admin permission.";
                default -> message.getMessage() == null
                        || message.getMessage().isBlank()
                        ? switch (message.status) {
                            case 400 -> "The server rejected the admin request. Check the values and try again.";
                            case 404 -> "The requested admin record was not found.";
                            case 409 -> "The operation conflicts with related data.";
                            default -> "The server could not complete the admin request.";
                        }
                        : message.getMessage();
            };
        }
        if (cause instanceof java.net.http.HttpTimeoutException) {
            return "The admin request timed out. Please try again.";
        }
        return "Cannot reach the backend. Check the server and try again.";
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

    private String responseDetail(String body) {
        if (body == null || body.isBlank()) return null;
        try {
            JsonNode json = mapper.readTree(body);
            for (String field : new String[]{"detail", "message", "error"}) {
                String detail = json.path(field).asText();
                if (!detail.isBlank()) return detail;
            }
            return null;
        } catch (Exception exception) {
            return body.length() > 500 ? body.substring(0, 500) : body;
        }
    }

    private String redactForLog(String body) {
        if (body == null || body.isBlank()) return "";
        try {
            JsonNode json = mapper.readTree(body);
            redactSensitiveFields(json);
            return mapper.writeValueAsString(json);
        } catch (Exception exception) {
            return "[body omitted]";
        }
    }

    private void redactSensitiveFields(JsonNode node) {
        if (!node.isObject()) {
            if (node.isArray()) node.forEach(this::redactSensitiveFields);
            return;
        }
        Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            String name = field.getKey().toLowerCase(java.util.Locale.ROOT);
            if (name.contains("password")
                    || name.contains("token")
                    || name.contains("email")
                    || name.equals("name")
                    || name.equals("username")) {
                ((com.fasterxml.jackson.databind.node.ObjectNode) node)
                        .put(field.getKey(), "[redacted]");
            } else {
                redactSensitiveFields(field.getValue());
            }
        }
    }
}
