package com.supportdesk.common.exception;

import org.springframework.http.HttpStatus;

/** 403: the caller is authenticated but not allowed (e.g. deactivated account, suspended company). */
public class ForbiddenException extends ApiException {

    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
