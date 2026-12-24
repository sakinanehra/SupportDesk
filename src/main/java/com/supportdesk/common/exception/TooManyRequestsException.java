package com.supportdesk.common.exception;

import org.springframework.http.HttpStatus;

/** 429: rate limit or sign-in lockout reached. */
public class TooManyRequestsException extends ApiException {

    public TooManyRequestsException(String message) {
        super(HttpStatus.TOO_MANY_REQUESTS, message);
    }
}
