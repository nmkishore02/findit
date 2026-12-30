package com.kishore.findit.dto;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * The single error format used by every endpoint.
 * fieldErrors is only filled in for validation failures (HTTP 400).
 */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
}
