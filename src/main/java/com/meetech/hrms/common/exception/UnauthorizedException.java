package com.meetech.hrms.common.exception;

import org.springframework.http.HttpStatus;

/** 401 – sign-in failed (wrong credentials, locked account) or the session is no longer valid. */
public class UnauthorizedException extends HrmsException {

    public UnauthorizedException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    @Override
    public HttpStatus getHttpStatus() {
        return HttpStatus.UNAUTHORIZED;
    }
}
