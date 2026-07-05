package com.miniarm.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * Standard error envelope returned by {@code GlobalExceptionHandler}.
 *
 * @param timestamp     server-side time the error was produced
 * @param status        HTTP status code
 * @param error         short reason phrase (e.g. {@code "Not Found"})
 * @param message       human-readable explanation, safe for clients
 * @param path          request URI that produced the error
 * @param fieldErrors   per-field validation messages (only set for 400 from {@code @Valid})
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> fieldErrors
) {
    /** Single field validation failure. */
    public record FieldError(String field, Object rejectedValue, String message) {}
}
