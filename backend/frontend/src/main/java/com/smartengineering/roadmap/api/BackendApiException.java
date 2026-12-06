package com.smartengineering.roadmap.api;

public final class BackendApiException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final int statusCode;

    public BackendApiException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public BackendApiException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = 0;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
