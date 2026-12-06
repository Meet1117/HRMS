package com.meetech.hrms.common.exception;

import org.springframework.http.HttpStatus;

/** 409 – a record with the same unique value already exists. */
public class DuplicateResourceException extends HrmsException {

    public DuplicateResourceException(String message) {
        super(ErrorCode.DUPLICATE_RESOURCE, message);
    }

    public DuplicateResourceException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    @Override
    public HttpStatus getHttpStatus() {
        return HttpStatus.CONFLICT;
    }
}
