package com.meetech.hrms.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 404 – record does not exist, <b>or</b> the user is not allowed to see it (we never reveal that
 * an out-of-scope record exists).
 */
public class ResourceNotFoundException extends HrmsException {

    public ResourceNotFoundException(String resourceName, Object id) {
        super(ErrorCode.RESOURCE_NOT_FOUND, resourceName + " not found: " + id);
    }

    public ResourceNotFoundException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    @Override
    public HttpStatus getHttpStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
