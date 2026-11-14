package com.example.omega.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.Map;

/**
 * Standardized error response format as per TZ requirements.
 * Contains code, message, optional field errors, and traceId for debugging.
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    /**
     * Error code for categorizing the error.
     */
    private String code;

    /**
     * Human-readable error message.
     */
    private String message;

    /**
     * Field-level validation errors (if applicable).
     */
    private Map<String, String> fieldErrors;

    /**
     * Trace ID for tracking the error in logs.
     */
    private String traceId;

    /**
     * Timestamp when the error occurred.
     */
    private Instant timestamp;
}
