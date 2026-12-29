package com.smartengineering.backend.ai.client;

public final class GeminiExceptions {

    private GeminiExceptions() {
    }

    public static final class AiUnavailableException extends RuntimeException {
        public AiUnavailableException(String message) {
            super(message);
        }
    }

    public static final class AiRateLimitException extends RuntimeException {
        public AiRateLimitException(String message) {
            super(message);
        }
    }

    public static final class AiUpstreamException extends RuntimeException {
        public AiUpstreamException(String message) {
            super(message);
        }

        public AiUpstreamException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    public static final class AiInvalidResponseException extends RuntimeException {
        public AiInvalidResponseException(String message) {
            super(message);
        }

        public AiInvalidResponseException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
