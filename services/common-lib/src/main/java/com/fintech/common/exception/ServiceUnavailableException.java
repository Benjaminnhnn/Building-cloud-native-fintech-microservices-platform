package com.fintech.common.exception;

import org.springframework.http.HttpStatus;

public class ServiceUnavailableException extends BaseException {
    public ServiceUnavailableException(String message) {
        super(message, HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE");
    }

    public ServiceUnavailableException(String message, String errorCode) {
        super(message, HttpStatus.SERVICE_UNAVAILABLE, errorCode);
    }
}
