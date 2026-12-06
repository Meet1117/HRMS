package com.meetech.hrms.common.exception;

import org.springframework.http.HttpStatus;

/** 422 – the request is valid but breaks a business rule (e.g. insufficient leave balance). */
public class BusinessException extends HrmsException {

    public BusinessException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    @Override
    public HttpStatus getHttpStatus() {
        return HttpStatus.UNPROCESSABLE_CONTENT;
    }
}
