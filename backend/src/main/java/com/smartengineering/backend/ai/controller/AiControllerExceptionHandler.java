package com.smartengineering.backend.ai.controller;

import com.smartengineering.backend.ai.client.GeminiExceptions.AiInvalidResponseException;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiRateLimitException;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiUnavailableException;
import com.smartengineering.backend.ai.client.GeminiExceptions.AiUpstreamException;

import jakarta.validation.ConstraintViolationException;

import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.logging.Level;
import java.util.logging.Logger;

@RestControllerAdvice(assignableTypes = AiController.class)
@Profile("!roadmap")
public class AiControllerExceptionHandler {

    private static final Logger LOGGER =
            Logger.getLogger(AiControllerExceptionHandler.class.getName());

    @ExceptionHandler(AiUnavailableException.class)
    public ResponseEntity<ProblemDetail> handleUnavailable(AiUnavailableException exception) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
    }

    @ExceptionHandler(AiRateLimitException.class)
    public ResponseEntity<ProblemDetail> handleRateLimit(AiRateLimitException exception) {
        return problem(HttpStatus.TOO_MANY_REQUESTS, exception.getMessage());
    }

    @ExceptionHandler({AiUpstreamException.class, AiInvalidResponseException.class})
    public ResponseEntity<ProblemDetail> handleUpstream(RuntimeException exception) {
        return problem(HttpStatus.BAD_GATEWAY, exception.getMessage());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemDetail> handleStatus(ResponseStatusException exception) {
        String detail = exception.getReason();
        if (detail == null || detail.isBlank()) {
            detail = "The AI request could not be completed.";
        }
        ProblemDetail body = ProblemDetail.forStatusAndDetail(exception.getStatusCode(), detail);
        return ResponseEntity.status(exception.getStatusCode()).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException exception) {
        String detail = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse("AI request validation failed.");
        return problem(HttpStatus.BAD_REQUEST, detail);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraint(ConstraintViolationException exception) {
        return problem(HttpStatus.BAD_REQUEST, "AI request parameter validation failed.");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleUnreadable(HttpMessageNotReadableException exception) {
        return problem(HttpStatus.BAD_REQUEST, "AI request body is invalid.");
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ProblemDetail> handleDatabase(DataAccessException exception) {
        LOGGER.log(Level.SEVERE, "AI database access failure.", exception);
        return problem(
                HttpStatus.SERVICE_UNAVAILABLE,
                "AI database storage is unavailable. Verify database connectivity and migration V13."
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception exception) {
        LOGGER.log(Level.SEVERE, "Unexpected AI endpoint failure.", exception);
        return problem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "AI request could not be completed due to a server error."
        );
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String detail) {
        return ResponseEntity.status(status).body(ProblemDetail.forStatusAndDetail(status, detail));
    }
}
