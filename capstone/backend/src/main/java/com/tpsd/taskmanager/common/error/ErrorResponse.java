package com.tpsd.taskmanager.common.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatus;

/**
 * The single error shape used by every endpoint (spec NFR-2):
 * {@code { "status", "error", "message", "path", "timestamp", "fieldErrors"? }}.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        int status,
        String error,
        String message,
        String path,
        Instant timestamp,
        Map<String, String> fieldErrors) {

    public static ErrorResponse of(HttpStatus status, String message, String path, Instant timestamp) {
        return new ErrorResponse(status.value(), status.getReasonPhrase(), message, path, timestamp, null);
    }

    public static ErrorResponse withFieldErrors(HttpStatus status, String message, String path, Instant timestamp,
                                                Map<String, String> fieldErrors) {
        return new ErrorResponse(status.value(), status.getReasonPhrase(), message, path, timestamp, fieldErrors);
    }
}
