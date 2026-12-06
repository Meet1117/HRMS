package com.meetech.hrms.common.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;

/**
 * 400 – input failed a check that Bean Validation cannot express (e.g. cross-field rules done in
 * the service). Field errors are shown next to the fields in the UI.
 */
public class ValidationException extends HrmsException {

    private final Map<String, String> fieldErrors;

    public ValidationException(String message, Map<String, String> fieldErrors) {
        super(ErrorCode.VALIDATION_FAILED, message);
        this.fieldErrors = Map.copyOf(fieldErrors);
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }

    @Override
    public HttpStatus getHttpStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}
