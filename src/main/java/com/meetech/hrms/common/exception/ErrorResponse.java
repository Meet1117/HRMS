package com.meetech.hrms.common.exception;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.meetech.hrms.common.web.TraceIdFilter;

/**
 * Standard error envelope: {@code { success:false, errorCode, message, fieldErrors, traceId }}.
 * {@code fieldErrors} is omitted when empty.
 */
public record ErrorResponse(
        boolean success,
        String errorCode,
        String message,
        @JsonInclude(JsonInclude.Include.NON_EMPTY) Map<String, String> fieldErrors,
        String traceId) {

    public static ErrorResponse of(ErrorCode errorCode, String message) {
        return of(errorCode, message, Map.of());
    }

    public static ErrorResponse of(ErrorCode errorCode, String message, Map<String, String> fieldErrors) {
        return new ErrorResponse(false, errorCode.name(), message, fieldErrors, TraceIdFilter.currentTraceId());
    }
}
