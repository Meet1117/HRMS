package com.meetech.hrms.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base of all application exceptions. Each subclass decides the HTTP status; the
 * {@link ErrorCode} tells the client exactly what went wrong.
 */
public abstract class HrmsException extends RuntimeException {

    private final ErrorCode errorCode;

    protected HrmsException(ErrorCode errorCode, String message) {
        super(message != null ? message : errorCode.defaultMessage());
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public abstract HttpStatus getHttpStatus();
}
